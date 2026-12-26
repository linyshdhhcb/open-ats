package org.openats.modules.system.health.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.system.health.dto.HeartbeatRecordQueryDTO;
import org.openats.modules.system.health.entity.HeartbeatRecordEntity;
import org.openats.modules.system.health.vo.HeartbeatRecordVO;
import org.springframework.stereotype.Component;

/**
 * 心跳记录
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Mapper
public interface HeartbeatRecordMapper extends BaseMapper<HeartbeatRecordEntity> {

    /**
     * 更新心跳日志
     *
     * @param id
     * @param heartBeatTime
     */
    void updateHeartBeatTimeById(@Param("id") Long id, @Param("heartBeatTime") LocalDateTime heartBeatTime);

    /**
     * 查询心跳日志
     *
     * @param heartBeatRecordEntity
     * @return
     */
    HeartbeatRecordEntity query(HeartbeatRecordEntity heartBeatRecordEntity);

    /**
     * 分页查询
     * @param heartBeatRecordQueryForm
     * @return
     */
    List<HeartbeatRecordVO> pageQuery(Page page, @Param("query") HeartbeatRecordQueryDTO heartBeatRecordQueryForm);
}
