package org.openats.modules.auth.history.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.PageQueryUtils;
import org.openats.modules.auth.history.dto.LoginLogQueryDTO;
import org.openats.modules.auth.history.entity.LoginLogEntity;
import org.openats.modules.auth.history.enums.LoginLogResultEnum;
import org.openats.modules.auth.history.mapper.LoginLogMapper;
import org.openats.modules.auth.history.vo.LoginLogVO;
import org.springframework.stereotype.Service;

/**
 * 登录日志
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
@Slf4j
public class LoginLogService {

    @Resource
    private LoginLogMapper loginLogMapper;

    /**
     * 
     * @description 分页查询
     */
    public ApiResponse<PageResult<LoginLogVO>> queryByPage(LoginLogQueryDTO queryForm) {
        Page page = PageQueryUtils.convert2PageQuery(queryForm);
        List<LoginLogVO> logList = loginLogMapper.queryByPage(page, queryForm);
        PageResult<LoginLogVO> pageResult = PageQueryUtils.convert2PageResult(page, logList);
        return ApiResponse.ok(pageResult);
    }

    /**
     * 
     * @description 添加
     */
    public void log(LoginLogEntity loginLogEntity) {
        try {
            loginLogMapper.insert(loginLogEntity);
        } catch (Throwable e) {
            log.error(e.getMessage(), e);
        }
    }

    /**
     * 查询上一个登录记录
     *
     * 
     * @description 查询上一个登录记录
     */
    public LoginLogVO queryLastByUserId(Long userId, UserTypeEnum userTypeEnum, LoginLogResultEnum loginLogResultEnum) {
        return loginLogMapper.queryLastByUserId(userId,userTypeEnum.getValue(), loginLogResultEnum.getValue());
    }

}
