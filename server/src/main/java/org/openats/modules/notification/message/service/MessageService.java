package org.openats.modules.notification.message.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.PageQueryUtils;
import org.openats.modules.notification.message.dto.MessageQueryDTO;
import org.openats.modules.notification.message.dto.MessageSendDTO;
import org.openats.modules.notification.message.entity.MessageEntity;
import org.openats.modules.notification.message.mapper.MessageMapper;
import org.openats.modules.notification.message.repository.MessageRepository;
import org.openats.modules.notification.message.vo.MessageVO;
import org.springframework.stereotype.Service;
import org.openats.modules.notification.api.WorkMessages;
import org.openats.modules.notification.api.WorkInbox;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

/**
 * 
 * @date 2024/6/27 12:14 上午
 */
@Service
public class MessageService implements WorkMessages {

    @org.springframework.beans.factory.annotation.Autowired(required=false)
    private WorkInbox workInbox;

    private List<String> keys(Integer type, Long employee) {
        if (workInbox==null || employee==null || !UserTypeEnum.ADMIN_EMPLOYEE.getValue().equals(type)
                || !messageMapper.hasWork(employee)) return List.of();
        return workInbox.visibleKeys(employee);
    }

    @Override
    public boolean enqueue(Reminder reminder) {
        int inserted = messageMapper.enqueue(reminder, reminder.day()==null ? "工作台催办" : "工作台提醒");
        return inserted==1 || reminder.request()!=null && messageMapper.replay(reminder);
    }

    @Resource
    private MessageMapper messageMapper;

    @Resource
    private MessageRepository messageRepository;

    /**
     * 分页查询 消息
     */
    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public PageResult<MessageVO> query(MessageQueryDTO queryForm) {
        Page page = PageQueryUtils.convert2PageQuery(queryForm);
        List<MessageVO> messageVOList = messageMapper.query(page, queryForm,
                queryForm.isPersonal() ? keys(queryForm.getReceiverUserType(),queryForm.getReceiverUserId()) : List.of());
        return PageQueryUtils.convert2PageResult(page, messageVOList);
    }

    /**
     * 查询未读消息数量
     */
    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public Long getUnreadCount(UserTypeEnum userType, Long userId) {
        return messageMapper.getUnreadCount(userType.getValue(), userId, keys(userType.getValue(),userId));
    }

    /**
     * 更新已读状态
     */
    @Transactional(isolation=Isolation.REPEATABLE_READ)
    public void updateReadFlag(Long messageId, UserTypeEnum userType, Long receiverUserId) {
        messageMapper.updateReadFlag(messageId, userType.getValue(), receiverUserId, true, keys(userType.getValue(),receiverUserId));
    }

    /**
     * 发送消息
     */
    public void sendMessage(MessageSendDTO... sendForms) {
        this.sendMessage(Lists.newArrayList(sendForms));
    }

    /**
     * 批量发送通知消息
     */
    public void sendMessage(List<MessageSendDTO> sendList) {
        for (MessageSendDTO sendDTO : sendList) {
            String verify = BeanCopyUtils.verify(sendDTO);
            if (null != verify) {
                throw new RuntimeException("send msg error: " + verify);
            }
        }
        List<MessageEntity> messageEntityList = sendList.stream().map(e -> {
            MessageEntity messageEntity = new MessageEntity();
            messageEntity.setMessageType(e.getMessageType());
            messageEntity.setReceiverUserType(e.getReceiverUserType());
            messageEntity.setReceiverUserId(e.getReceiverUserId());
            messageEntity.setDataId(String.valueOf(e.getDataId()));
            messageEntity.setTitle(e.getTitle());
            messageEntity.setContent(e.getContent());
            return messageEntity;
        }).collect(Collectors.toList());
        messageRepository.saveBatch(messageEntityList);
    }

    // 删除消息
    public ApiResponse<String> delete(Long messageId) {
        if(messageId == null){
            return ApiResponse.userErrorParam();
        }
        messageMapper.deleteOrdinary(messageId);
        return ApiResponse.ok();
    }
}