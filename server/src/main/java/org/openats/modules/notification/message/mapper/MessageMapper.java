package org.openats.modules.notification.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.notification.message.dto.MessageQueryDTO;
import org.openats.modules.notification.message.entity.MessageEntity;
import org.openats.modules.notification.message.vo.MessageVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.openats.modules.notification.api.WorkMessages.Reminder;

/**
 * 消息 接受者类型枚举
 *
 * 
 * @date 2024/06/22 20:20
 */
@Mapper
public interface MessageMapper extends BaseMapper<MessageEntity> {

    /**
     * 分页查询消息
     *
     */
    List<MessageVO> query(Page<?> page, @Param("query") MessageQueryDTO queryForm, @Param("keys") List<String> keys);

    /**
     * 更新已读状态
     */
    Integer updateReadFlag(@Param("messageId") Long messageId,
                           @Param("receiverUserType") Integer receiverUserType,
                           @Param("receiverUserId") Long receiverUserId,
                           @Param("readFlag") Boolean readFlag, @Param("keys") List<String> keys);

    /**
     * 查询未读消息数
     */
    Long getUnreadCount( @Param("receiverUserType") Integer receiverUserType,
                         @Param("receiverUserId") Long receiverUserId, @Param("keys") List<String> keys);

    @Select("SELECT EXISTS(SELECT FROM t_message WHERE receiver_user_id=#{employee} AND work_company_id IS NOT NULL)")
    boolean hasWork(Long employee);

    @Delete("DELETE FROM t_message WHERE message_id=#{id} AND work_company_id IS NULL")
    int deleteOrdinary(Long id);

    @Insert("""
            INSERT INTO t_message(message_type,receiver_user_type,receiver_user_id,data_id,title,content,
                                  work_company_id,reminder_day,reminded_by,reminder_request)
            VALUES (1,1,#{r.owner},#{r.key},#{title},'你有一项待办需要处理，请进入工作台查看。',
                    #{r.company},#{r.day},#{r.actor},CAST(#{r.request} AS uuid))
            ON CONFLICT DO NOTHING
            """)
    int enqueue(@Param("r") Reminder reminder, @Param("title") String title);

    @Select("""
            SELECT EXISTS (SELECT FROM t_message WHERE work_company_id=#{company} AND reminded_by=#{actor}
               AND reminder_request=CAST(#{request} AS uuid) AND receiver_user_id=#{owner} AND data_id=#{key})
            """)
    boolean replay(Reminder reminder);
}
