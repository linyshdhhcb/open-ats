package org.openats.infrastructure.handler;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.openats.common.enums.SystemErrorCodeEnum;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.infrastructure.security.handler.StaffSecurityErrors;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常拦截
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * json 格式错误 缺少请求体
     */
    @ResponseBody
    @ExceptionHandler({HttpMessageNotReadableException.class})
    public ApiResponse<?> jsonFormatExceptionHandler(Exception e) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, "参数JSON格式错误");
    }

    /**
     * 仅返回校验注解中的固定文案，不回显类型转换异常、动态消息或被拒绝的值。
     */
    @ResponseBody
    @ExceptionHandler({TypeMismatchException.class, BindException.class})
    public ApiResponse<?> paramExceptionHandler(Exception e) {
        if (e instanceof BindException binding) {
            String message = binding.getFieldErrors().stream()
                    .filter(field -> !field.isBindingFailure() && field.contains(ConstraintViolation.class))
                    .map(field -> field.unwrap(ConstraintViolation.class).getConstraintDescriptor().getMessageTemplate())
                    .filter(template -> !template.isBlank() && !template.contains("{"))
                    .distinct()
                    .collect(Collectors.joining(","));
            return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
        }
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR);
    }

    @ExceptionHandler({AuthenticationException.class, AccessDeniedException.class})
    public void securityException(RuntimeException failure, HttpServletResponse response) {
        StaffSecurityErrors.write(response, failure);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<Void> notFound() {
        return ResponseEntity.notFound().build();
    }

    @ResponseBody
    @ExceptionHandler(Throwable.class)
    public ApiResponse<?> errorHandler(Throwable e, HttpServletResponse response) {
        log.error("请求处理失败，异常类型：{}", e.getClass().getName());
        return response.isCommitted() ? null : ApiResponse.error(SystemErrorCodeEnum.SYSTEM_ERROR);
    }
}
