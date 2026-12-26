package org.openats.modules.notification.message.repository;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.openats.modules.notification.message.entity.MessageEntity;
import org.openats.modules.notification.message.mapper.MessageMapper;
import org.springframework.stereotype.Service;

/**
 * 消息持久化
 *
 * 
 * @date 2024/06/22 20:20
 */
@Service
public class MessageRepository extends ServiceImpl<MessageMapper, MessageEntity> {

}
