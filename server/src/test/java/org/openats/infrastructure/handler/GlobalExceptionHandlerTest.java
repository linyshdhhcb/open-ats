package org.openats.infrastructure.handler;

import jakarta.validation.constraints.NotBlank;
import java.io.StringWriter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.junit.jupiter.api.Test;
import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.exception.BusinessException;
import org.openats.common.response.ApiResponse;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.MethodParameter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {
    private static final String MARKER = "synthetic-private-input";
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void bindingAndConversionFailuresNeverEchoInput() {
        var binding = new BindException(new Object(), "input");
        binding.addError(new FieldError("input", "value", MARKER, true, null, null, MARKER));
        for (Exception failure : new Exception[] {binding, new TypeMismatchException(MARKER, Integer.class)}) {
            assertError(handler.paramExceptionHandler(failure), UserErrorCodeEnum.PARAM_ERROR.getCode(),
                    UserErrorCodeEnum.PARAM_ERROR.getMsg());
        }
    }

    record Input(@NotBlank(message = "名称不能为空") String name) {}

    @Test
    void onlyStaticValidationMessagesSurviveMixedErrors() throws Exception {
        var input = new Input("");
        var errors = new BeanPropertyBindingResult(input, "input");
        try (var validator = new LocalValidatorFactoryBean()) {
            validator.afterPropertiesSet();
            validator.validate(input, errors);
        }
        errors.addError(new FieldError("input", "value", MARKER, false, null, null, MARKER));
        var parameter = new MethodParameter(Input.class.getDeclaredConstructor(String.class), 0);
        var failure = new MethodArgumentNotValidException(parameter, errors);
        assertError(handler.paramExceptionHandler(failure), UserErrorCodeEnum.PARAM_ERROR.getCode(), "名称不能为空");
    }

    @Test
    void businessAndUnexpectedErrorsUseStableCodesAndMessages() {
        var response = new MockHttpServletResponse();
        assertError(handler.errorHandler(new BusinessException(MARKER), response),
                SystemErrorCodeEnum.SYSTEM_ERROR.getCode(), SystemErrorCodeEnum.SYSTEM_ERROR.getMsg());
        assertError(handler.errorHandler(new IllegalStateException(MARKER), response),
                SystemErrorCodeEnum.SYSTEM_ERROR.getCode(), SystemErrorCodeEnum.SYSTEM_ERROR.getMsg());
        assertError(handler.jsonFormatExceptionHandler(new IllegalArgumentException(MARKER)),
                UserErrorCodeEnum.PARAM_ERROR.getCode(), "参数JSON格式错误");
    }

    @Test
    void diagnosticsContainExceptionTypeWithoutRequestPathMessageOrCause() {
        var saved = RequestContextHolder.getRequestAttributes();
        var request = new MockHttpServletRequest("GET", "/synthetic-private-path");
        var output = new StringWriter();
        var logger = (Logger) LogManager.getLogger(GlobalExceptionHandler.class);
        var appender = WriterAppender.newBuilder().setName("error-test").setTarget(output).build();
        appender.start();
        logger.addAppender(appender);
        try {
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
            handler.jsonFormatExceptionHandler(new IllegalArgumentException(MARKER));
            var response = new MockHttpServletResponse();
            handler.errorHandler(new BusinessException(MARKER), response);
            handler.errorHandler(new IllegalStateException(MARKER, new RuntimeException("synthetic-private-cause")), response);
        } finally {
            RequestContextHolder.setRequestAttributes(saved);
            logger.removeAppender(appender);
            appender.stop();
        }
        assertTrue(output.toString().contains("IllegalStateException"));
        assertFalse(output.toString().contains("synthetic-private"));
    }

    private static void assertError(ApiResponse<?> result, int code, String message) {
        assertFalse(result.getOk());
        assertEquals(code, result.getCode());
        assertEquals(message, result.getMsg());
        assertNull(result.getData());
    }
}
