package org.openats.modules.notification.mail.service;

import cn.hutool.core.util.IdUtil;
import freemarker.cache.StringTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.Template;
import jakarta.annotation.Resource;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.File;
import java.io.StringWriter;
import java.io.Writer;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringSubstitutor;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.openats.common.model.SystemEnvironment;
import org.openats.common.response.ApiResponse;
import org.openats.modules.notification.api.LoginCodeSender;
import org.openats.modules.notification.mail.entity.MailTemplateEntity;
import org.openats.modules.notification.mail.enums.MailTemplateCodeEnum;
import org.openats.modules.notification.mail.enums.MailTemplateTypeEnum;
import org.openats.modules.notification.mail.mapper.MailTemplateMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 *
 * 发送邮件：<br/>
 * 1、支持直接发送 <br/>
 * 2、支持使用邮件模板发送
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Component
public class MailService implements LoginCodeSender, org.openats.modules.notification.api.PortalMail,
        org.openats.modules.notification.api.InterviewMail {
    @Value("${openats.portal.url:}")
    private String portalUrl;
    @Value("${openats.portal.mail-enabled:true}")
    private boolean portalMail = true;
    @Value("${openats.portal.enabled:true}")
    private boolean portalEnabled = true;

    @Override
    public Outcome sendInvitation(String address, int roundNo, long itemId, int attempt) {
        if (!portalEnabled || !portalMail || StringUtils.isBlank(clientMail) || StringUtils.isBlank(address)) return Outcome.FAILED;
        var message = new org.springframework.mail.SimpleMailMessage();
        message.setFrom(clientMail);
        message.setTo(address);
        message.setSubject("面试预约邀请 · 第 " + roundNo + " 轮");
        String entry = StringUtils.isBlank(portalUrl) ? "" : "\n" + portalUrl;
        message.setText("请登录招聘官网，在本人申请中选择面试时间。可选时段以登录后显示为准。" + entry
                + "\n如已办理，请忽略本邮件。\n通知编号 " + itemId + "-" + attempt);
        try {
            javaMailSender.send(message);
            return Outcome.ACCEPTED;
        } catch (org.springframework.mail.MailAuthenticationException | org.springframework.mail.MailParseException rejected) {
            return Outcome.FAILED;
        } catch (org.springframework.mail.MailException uncertain) {
            return Outcome.UNKNOWN;
        }
    }

    @Override
    public boolean deliver(String address, String action, String proof) {
        if (!portalEnabled || !portalMail || StringUtils.isBlank(clientMail)) return false;
        var message = new org.springframework.mail.SimpleMailMessage();
        message.setFrom(clientMail);
        message.setTo(address);
        message.setSubject("招聘自助核验 · " + action);
        String link = StringUtils.isBlank(portalUrl) || !"本人访问".equals(action) ? "" : "\n" + portalUrl + "#proof=" + proof;
        message.setText(action + "。请在本人入口填写以下核验码，10 分钟内有效。\n" + proof
                + link + "\n如非本人申请，请忽略本邮件。请勿转发核验码。");
        try {
            javaMailSender.send(message);
            return true;
        } catch (org.springframework.mail.MailException failure) {
            return false;
        }
    }


    @Override
    public ApiResponse<String> sendLoginCode(String email, String code) {
        return sendMail(MailTemplateCodeEnum.LOGIN_VERIFICATION_CODE, java.util.Map.of("code", code), java.util.List.of(email));
    }

    @Resource
    private JavaMailSender javaMailSender;

    @Resource
    private MailTemplateMapper mailTemplateMapper;

    @Resource
    private SystemEnvironment systemEnvironment;

    @Value("${spring.mail.username}")
    private String clientMail;

    /**
     * 使用模板发送邮件
     */
    public ApiResponse<String> sendMail(MailTemplateCodeEnum templateCode, Map<String, Object> templateParamsMap, List<String> receiverUserList, List<File> fileList) {

        MailTemplateEntity mailTemplateEntity = mailTemplateMapper.selectByTemplateCode(templateCode.name());
        if (mailTemplateEntity == null) {
            return ApiResponse.userErrorParam("模版不存在");
        }

        if (mailTemplateEntity.getDisableFlag()) {
            return ApiResponse.userErrorParam("模版已禁用，无法发送");
        }

        String content = null;
        if (MailTemplateTypeEnum.FREEMARKER.name().equalsIgnoreCase(mailTemplateEntity.getTemplateType().trim())) {
            content = freemarkerResolverContent(mailTemplateEntity.getTemplateContent(), templateParamsMap);
        } else if (MailTemplateTypeEnum.STRING.name().equalsIgnoreCase(mailTemplateEntity.getTemplateType().trim())) {
            content = stringResolverContent(mailTemplateEntity.getTemplateContent(), templateParamsMap);
        } else {
            return ApiResponse.userErrorParam("模版类型不存在");
        }

        try {

            this.sendMail(mailTemplateEntity.getTemplateSubject(), content, fileList, receiverUserList, true);

        } catch (Throwable e) {
            log.error("邮件发送失败，异常类型 {}", e.getClass().getSimpleName());
            return ApiResponse.userErrorParam("邮件发送失败");
        }
        return ApiResponse.ok();
    }

    /**
     * 使用模板发送邮件
     */
    public ApiResponse<String> sendMail(MailTemplateCodeEnum templateCode, Map<String, Object> templateParamsMap, List<String> receiverUserList) {
        return this.sendMail(templateCode, templateParamsMap, receiverUserList, null);
    }

    /**
     * 发送邮件
     *
     * @param subject          主题
     * @param content          内容
     * @param fileList         文件
     * @param receiverUserList 接收方
     * @throws MessagingException
     */
    public void sendMail(String subject, String content, List<File> fileList, List<String> receiverUserList, boolean isHtml) throws MessagingException {

        if (CollectionUtils.isEmpty(receiverUserList)) {
            throw new RuntimeException("接收方不能为空");
        }

        if (StringUtils.isBlank(content)) {
            throw new RuntimeException("邮件内容不能为空");
        }

        if (!systemEnvironment.isProd()) {
            subject = "(测试)" + subject;
        }

        MimeMessage mimeMessage = javaMailSender.createMimeMessage();

        //是否为多文件上传
        boolean multiparty = !CollectionUtils.isEmpty(fileList);
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, multiparty);
        helper.setFrom(clientMail);
        helper.setTo(receiverUserList.toArray(new String[0]));
        helper.setSubject(subject);
        //发送html格式
        helper.setText(content, isHtml);

        //附件
        if (multiparty) {
            for (File file : fileList) {
                helper.addAttachment(file.getName(), file);
            }
        }
        javaMailSender.send(mimeMessage);
    }

    /**
     * 使用字符串生成最终内容
     */
    private String stringResolverContent(String stringTemplate, Map<String, Object> templateParamsMap) {
        StringSubstitutor stringSubstitutor = new StringSubstitutor(templateParamsMap);
        String contractHtml = stringSubstitutor.replace(stringTemplate);
        Document doc = Jsoup.parse(contractHtml);
        doc.outputSettings().syntax(Document.OutputSettings.Syntax.xml);
        return doc.outerHtml();
    }

    /**
     * 使用 freemarker 生成最终内容
     */
    private String freemarkerResolverContent(String htmlTemplate, Map<String, Object> templateParamsMap) {
        Configuration configuration = new Configuration(Configuration.VERSION_2_3_23);
        StringTemplateLoader stringLoader = new StringTemplateLoader();
        String templateName = IdUtil.fastSimpleUUID();
        stringLoader.putTemplate(templateName, htmlTemplate);
        configuration.setTemplateLoader(stringLoader);
        try {
            Template template = configuration.getTemplate(templateName, "utf-8");
            Writer out = new StringWriter(2048);
            template.process(templateParamsMap, out);
            return out.toString();
        } catch (Throwable e) {
            log.error("邮件模板处理失败，异常类型 {}", e.getClass().getSimpleName());
        }
        return "";
    }
}
