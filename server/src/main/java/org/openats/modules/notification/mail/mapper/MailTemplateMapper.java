package org.openats.modules.notification.mail.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.notification.mail.entity.MailTemplateEntity;

/**
 * 邮件模板
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Mapper
public interface MailTemplateMapper extends BaseMapper<MailTemplateEntity> {

    MailTemplateEntity selectByTemplateCode(@Param("templateCode") String templateCode);
}
