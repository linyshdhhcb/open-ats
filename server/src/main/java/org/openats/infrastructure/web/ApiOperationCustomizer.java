package org.openats.infrastructure.web;

import io.swagger.v3.oas.models.Operation;
import java.util.ArrayList;
import java.util.List;
import org.openats.common.annotation.AdministratorOnly;
import org.openats.common.annotation.NoNeedLogin;
import org.openats.common.util.TextUtils;
import org.openats.infrastructure.security.encryption.annotation.ApiDecrypt;
import org.openats.infrastructure.security.encryption.annotation.ApiEncrypt;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.util.HtmlUtils;

/**
 * 权限、接口加解密等
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

public class ApiOperationCustomizer implements OperationCustomizer {

    @Override
    public Operation customize(Operation operation, HandlerMethod handlerMethod) {

        List<String> noteList = new ArrayList<>();

        // 请求参数加密
        List<String> encryptBuilderList = new ArrayList<>();

        if (handlerMethod.getMethodAnnotation(ApiDecrypt.class) != null ||
                handlerMethod.getBeanType().getAnnotation(ApiDecrypt.class) != null) {
            encryptBuilderList.add("【请求参数加密】");
        }

        if (handlerMethod.getMethodAnnotation(ApiEncrypt.class) != null ||
                handlerMethod.getBeanType().getAnnotation(ApiEncrypt.class) != null) {
            encryptBuilderList.add("【返回结果加密】");
        }

        if (!encryptBuilderList.isEmpty()) {
            noteList.add("<br/><font style=\"color:red\" class=\"light-red\">接口安全：" + TextUtils.join(",", encryptBuilderList) + "</font>");
        }

        if (handlerMethod.hasMethodAnnotation(NoNeedLogin.class)) {
            operation.setSecurity(List.of());
        }
        if (handlerMethod.hasMethodAnnotation(AdministratorOnly.class)
                || AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), AdministratorOnly.class)) {
            noteList.add("仅管理员可访问");
        }
        PreAuthorize rule = handlerMethod.getMethodAnnotation(PreAuthorize.class);
        if (rule == null) {
            rule = AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), PreAuthorize.class);
        }
        if (rule != null) {
            noteList.add("访问条件 <code>" + HtmlUtils.htmlEscape(rule.value()) + "</code>");
        }
        if (!noteList.isEmpty()) {
            if (operation.getDescription() != null) noteList.add(0, operation.getDescription());
            operation.setDescription(TextUtils.join("<br/>", noteList));
        }
        return operation;
    }
}
