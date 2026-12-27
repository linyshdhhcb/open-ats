package org.openats.modules.permission.role.service;

import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import java.util.List;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.util.BeanCopyUtils;
import org.openats.modules.permission.role.dto.RoleDataScopeUpdateDTO;
import org.openats.modules.permission.role.entity.RoleDataScopeEntity;
import org.openats.modules.permission.role.repository.RoleDataScopeRepository;
import org.openats.modules.permission.role.vo.RoleDataScopeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

/**
 * 角色-数据范围
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class RoleDataScopeService {

    @Resource
    private RoleDataScopeRepository roleDataScopeRepository;
    @Resource
    private RoleGrantGuard grantGuard;

    /**
     * 获取某个角色的数据范围设置信息
     *
     */
    public ApiResponse<List<RoleDataScopeVO>> getRoleDataScopeList(Long roleId) {
        List<RoleDataScopeEntity> roleDataScopeEntityList = roleDataScopeRepository.getBaseMapper().listByRoleId(roleId);
        if (CollectionUtils.isEmpty(roleDataScopeEntityList)) {
            return ApiResponse.ok(Lists.newArrayList());
        }
        List<RoleDataScopeVO> roleDataScopeList = BeanCopyUtils.copyList(roleDataScopeEntityList, RoleDataScopeVO.class);
        return ApiResponse.ok(roleDataScopeList);
    }

    /**
     * 批量设置某个角色的数据范围设置信息
     *
     */
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<String> updateRoleDataScopeList(RoleDataScopeUpdateDTO roleDataScopeUpdateForm) {
        List<RoleDataScopeUpdateDTO.RoleUpdateDataScopeListFormItem> batchSetList = roleDataScopeUpdateForm.getDataScopeItemList();
        if (CollectionUtils.isEmpty(batchSetList)) {
            return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, "缺少配置信息");
        }
        grantGuard.lock();
        List<RoleDataScopeEntity> roleDataScopeEntityList = BeanCopyUtils.copyList(batchSetList, RoleDataScopeEntity.class);
        roleDataScopeEntityList.forEach(e -> e.setRoleId(roleDataScopeUpdateForm.getRoleId()));
        grantGuard.requireScopeChange(roleDataScopeUpdateForm.getRoleId(), roleDataScopeEntityList);
        roleDataScopeRepository.getBaseMapper().deleteByRoleId(roleDataScopeUpdateForm.getRoleId());
        roleDataScopeRepository.saveBatch(roleDataScopeEntityList);
        return ApiResponse.ok();
    }
}
