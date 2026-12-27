package org.openats.modules.organization.employee.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.openats.common.constant.StringConstants;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.enums.UserTypeEnum;
import org.openats.common.model.RequestUser;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.PageQueryUtils;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.file.api.AvatarFiles;
import org.openats.modules.organization.api.EmployeeChanged;
import org.openats.modules.organization.api.EmployeePasswords;
import org.openats.modules.organization.api.EmployeeRoles;
import org.openats.modules.organization.department.entity.DepartmentEntity;
import org.openats.modules.organization.department.mapper.DepartmentMapper;
import org.openats.modules.organization.department.service.DepartmentService;
import org.openats.modules.organization.department.vo.DepartmentVO;
import org.openats.modules.organization.employee.dto.EmployeeAvatarUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeeCreateDTO;
import org.openats.modules.organization.employee.dto.EmployeeDepartmentBatchUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeePasswordUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeeProfileUpdateDTO;
import org.openats.modules.organization.employee.dto.EmployeeQueryDTO;
import org.openats.modules.organization.employee.dto.EmployeeUpdateDTO;
import org.openats.modules.organization.employee.entity.EmployeeEntity;
import org.openats.modules.organization.employee.mapper.EmployeeMapper;
import org.openats.modules.organization.employee.repository.EmployeeRepository;
import org.openats.modules.organization.employee.vo.EmployeeVO;
import org.openats.modules.organization.position.entity.PositionEntity;
import org.openats.modules.organization.position.mapper.PositionMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 员工 service
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Service
public class EmployeeService {

    @Resource
    private EmployeeMapper employeeMapper;

    @Resource
    private PermissionChecker permission;

    @Resource
    private AvatarFiles avatarFiles;

    @Resource
    private DepartmentMapper departmentMapper;

    @Resource
    private EmployeeRepository employeeRepository;

    @Resource
    private EmployeeRoles employeeRoles;

    @Resource
    private DepartmentService departmentService;

    @Resource
    private EmployeePasswords passwords;

    @Resource
    private ApplicationEventPublisher events;

    @Resource
    private PositionMapper positionMapper;

    /**
     * 查询员工列表
     */
    public ApiResponse<PageResult<EmployeeVO>> queryEmployee(EmployeeQueryDTO employeeQueryForm) {
        employeeQueryForm.setDeletedFlag(false);
        Page pageParam = PageQueryUtils.convert2PageQuery(employeeQueryForm);

        List<Long> departmentIdList = new ArrayList<>();
        if (employeeQueryForm.getDepartmentId() != null) {
            departmentIdList.addAll(departmentService.selfAndChildrenIdList(employeeQueryForm.getDepartmentId()));
        }

        List<EmployeeVO> employeeList = employeeMapper.queryEmployee(pageParam, employeeQueryForm, departmentIdList);
        if (CollectionUtils.isEmpty(employeeList)) {
            PageResult<EmployeeVO> pageResult = PageQueryUtils.convert2PageResult(pageParam, employeeList);
            return ApiResponse.ok(pageResult);
        }

        // 查询员工角色
        List<Long> employeeIdList = employeeList.stream().map(EmployeeVO::getEmployeeId).collect(Collectors.toList());
        List<EmployeeRoles.Assignment> roleEmployeeEntityList = employeeIdList.isEmpty() ? Collections.emptyList() : employeeRoles.findAssignments(employeeIdList);
        Map<Long, List<Long>> employeeRoleIdListMap = roleEmployeeEntityList.stream().collect(Collectors.groupingBy(EmployeeRoles.Assignment::employeeId, Collectors.mapping(EmployeeRoles.Assignment::roleId, Collectors.toList())));
        Map<Long, List<String>> employeeRoleNameListMap = roleEmployeeEntityList.stream().collect(Collectors.groupingBy(EmployeeRoles.Assignment::employeeId, Collectors.mapping(EmployeeRoles.Assignment::roleName, Collectors.toList())));

        // 查询员工职位
        List<Long> positionIdList = employeeList.stream().map(EmployeeVO::getPositionId).filter(Objects::nonNull).collect(Collectors.toList());
        List<PositionEntity> positionEntityList = positionIdList.isEmpty() ? Collections.emptyList() : positionMapper.selectBatchIds(positionIdList);
        Map<Long, String> positionNameMap = positionEntityList.stream().collect(Collectors.toMap(PositionEntity::getPositionId, PositionEntity::getPositionName));

        employeeList.forEach(e -> {
            e.setRoleIdList(employeeRoleIdListMap.getOrDefault(e.getEmployeeId(), Lists.newArrayList()));
            e.setRoleNameList(employeeRoleNameListMap.getOrDefault(e.getEmployeeId(), Lists.newArrayList()));
            e.setDepartmentName(departmentService.getDepartmentPath(e.getDepartmentId()));
            e.setPositionName(positionNameMap.get(e.getPositionId()));
        });
        PageResult<EmployeeVO> pageResult = PageQueryUtils.convert2PageResult(pageParam, employeeList);
        return ApiResponse.ok(pageResult);
    }

    /**
     * 新增员工
     */
    public synchronized ApiResponse<String> addEmployee(EmployeeCreateDTO employeeAddForm) {
        // 校验登录名是否重复
        EmployeeEntity employeeEntity = employeeMapper.getByLoginName(employeeAddForm.getLoginName(), null);
        if (null != employeeEntity) {
            return ApiResponse.userErrorParam("登录名重复");
        }
        // 校验电话是否存在
        employeeEntity = employeeMapper.getByPhone(employeeAddForm.getPhone(), null);
        if (null != employeeEntity) {
            return ApiResponse.userErrorParam("手机号已存在");
        }
        // 部门是否存在
        Long departmentId = employeeAddForm.getDepartmentId();
        DepartmentEntity department = departmentMapper.selectById(departmentId);
        if (department == null) {
            return ApiResponse.userErrorParam("部门不存在");
        }

        EmployeeEntity entity = BeanCopyUtils.copy(employeeAddForm, EmployeeEntity.class);
        // 员工uid
        String employeeUid = cn.hutool.core.lang.UUID.randomUUID(true).toString(true);
        entity.setEmployeeUid(employeeUid);

        // 设置密码 随机密码
        String randomPassword = passwords.randomPassword();
        String generateSaltPassword = generateSaltPassword(randomPassword, employeeUid);
        entity.setLoginPwd(passwords.encode(generateSaltPassword));

        // 保存数据
        entity.setDeletedFlag(Boolean.FALSE);
        employeeRepository.saveEmployee(entity, employeeAddForm.getRoleIdList());

        return ApiResponse.ok(randomPassword);
    }

    /**
     * 更新员工
     */
    public synchronized ApiResponse<String> updateEmployee(EmployeeUpdateDTO employeeUpdateForm) {

        Long employeeId = employeeUpdateForm.getEmployeeId();
        EmployeeEntity employeeEntity = employeeMapper.selectById(employeeId);
        if (null == employeeEntity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }

        // 部门是否存在
        Long departmentId = employeeUpdateForm.getDepartmentId();
        DepartmentEntity departmentEntity = departmentMapper.selectById(departmentId);
        if (departmentEntity == null) {
            return ApiResponse.userErrorParam("部门不存在");
        }

        // 检查唯一性
        ApiResponse<String> checkResponse = checkUniqueness(employeeId, employeeUpdateForm.getLoginName(), employeeUpdateForm.getPhone(), employeeUpdateForm.getEmail());
        if (!checkResponse.getOk()) {
            return checkResponse;
        }

        EmployeeEntity entity = BeanCopyUtils.copy(employeeUpdateForm, EmployeeEntity.class);
        // 不更新密码
        entity.setLoginPwd(null);

        // 更新数据
        employeeRepository.updateEmployee(entity, employeeUpdateForm.getRoleIdList());

        events.publishEvent(new EmployeeChanged(employeeId, false));

        return ApiResponse.ok();
    }

    /**
     * 更新员工个人中心信息
     */
    public ApiResponse<String> updateCenter(EmployeeProfileUpdateDTO updateCenterForm) {

        Long employeeId = updateCenterForm.getEmployeeId();
        EmployeeEntity employeeEntity = employeeMapper.selectById(employeeId);
        if (null == employeeEntity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }

        // 检查唯一性 登录账号不能修改则不需要检查
        ApiResponse<String> checkResponse = checkUniqueness(employeeId, "", updateCenterForm.getPhone(), updateCenterForm.getEmail());
        if (!checkResponse.getOk()) {
            return checkResponse;
        }

        EmployeeEntity employee = BeanCopyUtils.copy(updateCenterForm, EmployeeEntity.class);
        // 不更新密码
        employee.setLoginPwd(null);

        // 更新数据
        employeeMapper.updateById(employee);

        events.publishEvent(new EmployeeChanged(employeeId, false));

        return ApiResponse.ok();
    }

    /**
     * 检查唯一性
     */
    private ApiResponse<String> checkUniqueness(Long employeeId, String loginName, String phone, String email) {
        EmployeeEntity existEntity = employeeMapper.getByLoginName(loginName, null);
        if (null != existEntity && !Objects.equals(existEntity.getEmployeeId(), employeeId)) {
            return ApiResponse.userErrorParam("登录名重复");
        }

        existEntity = employeeMapper.getByPhone(phone, null);
        if (null != existEntity && !Objects.equals(existEntity.getEmployeeId(), employeeId)) {
            return ApiResponse.userErrorParam("手机号已存在");
        }

        existEntity = employeeMapper.getByEmail(email, null);
        if (null != existEntity && !Objects.equals(existEntity.getEmployeeId(), employeeId)) {
            return ApiResponse.userErrorParam("邮箱账号已存在");
        }

        return ApiResponse.ok();
    }

    /**
     * 更新登录人头像
     */
    public ApiResponse<String> updateAvatar(EmployeeAvatarUpdateDTO employeeUpdateAvatarForm) {
        var actor = permission.currentStaff();
        Long employeeId = actor == null ? null : actor.getUserId();
        if (employeeId == null || !employeeId.equals(employeeUpdateAvatarForm.getEmployeeId())
                || !avatarFiles.ownsAvatar(employeeUpdateAvatarForm.getAvatar())) {
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        }
        EmployeeEntity employeeEntity = employeeMapper.selectById(employeeId);
        if (employeeEntity == null) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        // 更新头像
        EmployeeEntity updateEntity = new EmployeeEntity();
        updateEntity.setEmployeeId(employeeId);
        updateEntity.setAvatar(employeeUpdateAvatarForm.getAvatar());
        employeeMapper.updateById(updateEntity);

        events.publishEvent(new EmployeeChanged(employeeId, false));
        return ApiResponse.ok();
    }

    /**
     * 更新禁用/启用状态
     */
    public ApiResponse<String> updateDisableFlag(Long employeeId) {
        if (null == employeeId) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        EmployeeEntity employeeEntity = employeeMapper.selectById(employeeId);
        if (null == employeeEntity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }

        // 更新禁用状态
        employeeMapper.updateDisableFlag(employeeId, !employeeEntity.getDisabledFlag());

        // 强制退出登录
        events.publishEvent(new EmployeeChanged(employeeId, true));

        return ApiResponse.ok();
    }

    /**
     * 批量删除员工
     */
    public ApiResponse<String> batchUpdateDeleteFlag(List<Long> employeeIdList) {
        if (CollectionUtils.isEmpty(employeeIdList)) {
            return ApiResponse.ok();
        }
        List<EmployeeEntity> employeeEntityList = employeeRepository.listByIds(employeeIdList);
        if (CollectionUtils.isEmpty(employeeEntityList)) {
            return ApiResponse.ok();
        }
        // 更新删除
        List<EmployeeEntity> deleteList = employeeIdList.stream().map(e -> {
            EmployeeEntity updateEmployee = new EmployeeEntity();
            updateEmployee.setEmployeeId(e);
            updateEmployee.setDeletedFlag(true);
            return updateEmployee;
        }).collect(Collectors.toList());
        employeeRepository.updateBatchById(deleteList);

        // 批量更新已完成。即使某次撤销失败，也要让剩余员工的事件全部送达。
        RuntimeException firstFailure = null;
        for (Long employeeId : employeeIdList) {
            try {
                events.publishEvent(new EmployeeChanged(employeeId, true));
            } catch (RuntimeException failure) {
                if (firstFailure == null) firstFailure = failure;
            }
        }
        if (firstFailure != null) throw firstFailure;
        return ApiResponse.ok();
    }

    /**
     * 批量更新部门
     */
    public ApiResponse<String> batchUpdateDepartment(EmployeeDepartmentBatchUpdateDTO batchUpdateDepartmentForm) {
        List<Long> employeeIdList = batchUpdateDepartmentForm.getEmployeeIdList();
        List<EmployeeEntity> employeeEntityList = employeeMapper.selectBatchIds(employeeIdList);
        if (employeeIdList.size() != employeeEntityList.size()) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        // 更新
        List<EmployeeEntity> updateList = employeeIdList.stream().map(e -> {
            EmployeeEntity updateEmployee = new EmployeeEntity();
            updateEmployee.setEmployeeId(e);
            updateEmployee.setDepartmentId(batchUpdateDepartmentForm.getDepartmentId());
            return updateEmployee;
        }).collect(Collectors.toList());
        employeeRepository.updateBatchById(updateList);

        return ApiResponse.ok();
    }

    /**
     * 更新密码
     */
    @Transactional(rollbackFor = Throwable.class)
    public ApiResponse<String> updatePassword(RequestUser requestUser, EmployeePasswordUpdateDTO updatePasswordForm) {
        Long employeeId = updatePasswordForm.getEmployeeId();
        var actor = permission.currentStaff();
        if (actor == null || !isStaffActor(requestUser) || !actor.getUserId().equals(requestUser.getUserId())
                || !actor.getUserId().equals(employeeId)) {
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        }
        EmployeeEntity employeeEntity = employeeMapper.selectById(employeeId);
        if (employeeEntity == null) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }

        // 校验原始密码
        if (!passwords.matches(generateSaltPassword(updatePasswordForm.getOldPassword(), employeeEntity.getEmployeeUid()), employeeEntity.getLoginPwd())) {
            return ApiResponse.userErrorParam("原密码有误，请重新输入");
        }

        // 新旧密码相同
        if (Objects.equals(updatePasswordForm.getOldPassword(), updatePasswordForm.getNewPassword())) {
            return ApiResponse.userErrorParam("新密码与原始密码相同，请重新输入");
        }

        // 校验密码复杂度
        ApiResponse<String> validatePassComplexity = passwords.validatePasswordComplexity(updatePasswordForm.getNewPassword());
        if (!validatePassComplexity.getOk()) {
            return validatePassComplexity;
        }

        // 根据三级等保规则，校验密码是否重复
        ApiResponse<String> passwordRepeatTimes = passwords.validatePasswordRepeatTimes(actor, generateSaltPassword(updatePasswordForm.getNewPassword(), employeeEntity.getEmployeeUid()));
        if (!passwordRepeatTimes.getOk()) {
            return ApiResponse.error(passwordRepeatTimes);
        }

        // 更新密码
        String newEncryptPassword = passwords.encode(generateSaltPassword(updatePasswordForm.getNewPassword(), employeeEntity.getEmployeeUid()));
        if (employeeMapper.updatePassword(employeeId, employeeEntity.getLoginPwd(), null, newEncryptPassword) != 1) {
            return ApiResponse.userErrorParam("账号凭据已变更，请重新验证");
        }

        // 保存修改密码密码记录
        passwords.saveUserChangePasswordLog(actor, newEncryptPassword, employeeEntity.getLoginPwd());
        events.publishEvent(new EmployeeChanged(employeeId, true));

        return ApiResponse.ok();
    }

    /**
     * 获取某个部门的员工信息
     */
    public ApiResponse<List<EmployeeVO>> getAllEmployeeByDepartmentId(Long departmentId) {
        List<EmployeeEntity> employeeEntityList = employeeMapper.selectByDepartmentId(departmentId, Boolean.FALSE);

        if (CollectionUtils.isEmpty(employeeEntityList)) {
            return ApiResponse.ok(Collections.emptyList());
        }

        DepartmentVO department = departmentService.getDepartmentById(departmentId);

        List<EmployeeVO> voList = employeeEntityList.stream().map(e -> {
            EmployeeVO employeeVO = BeanCopyUtils.copy(e, EmployeeVO.class);
            if (department != null) {
                employeeVO.setDepartmentName(department.getDepartmentName());
            }
            return employeeVO;
        }).collect(Collectors.toList());
        return ApiResponse.ok(voList);
    }

    /**
     * 重置密码
     */
    @Transactional(rollbackFor = Throwable.class)
    public ApiResponse<String> resetPassword(Long employeeId) {
        if (!permission.has("system:employee:password:reset")) {
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        }
        boolean administrator = permission.isAdministrator();
        EmployeeEntity employeeEntity = employeeMapper.selectById(employeeId);
        if (employeeEntity == null) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }

        Boolean targetAdministrator = employeeEntity.getAdministratorFlag();
        if (targetAdministrator == null || (targetAdministrator && !administrator)) {
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        }
        String password = passwords.randomPassword();
        String saltPassword = generateSaltPassword(password, employeeEntity.getEmployeeUid());
        if (employeeMapper.updatePassword(employeeId, employeeEntity.getLoginPwd(), targetAdministrator,
                passwords.encode(saltPassword)) != 1) {
            return ApiResponse.userErrorParam("账号状态已变更，请重新核对");
        }
        events.publishEvent(new EmployeeChanged(employeeId, true));
        return ApiResponse.ok(password);
    }

    private static boolean isStaffActor(RequestUser actor) {
        return actor != null && actor.getUserId() != null && actor.getUserType() == UserTypeEnum.ADMIN_EMPLOYEE;
    }

    /**
     * 查询全部员工
     */
    public ApiResponse<List<EmployeeVO>> queryAllEmployee(Boolean disabledFlag) {
        List<EmployeeVO> employeeList = employeeMapper.selectEmployeeByDisabledAndDeleted(disabledFlag, Boolean.FALSE);
        return ApiResponse.ok(employeeList);
    }

    /**
     * 生成加盐密码
     * 格式为：[password]_[uid大写]_[uid小写]
     */
    static String generateSaltPassword(String password, String employeeUid) {
        return password + StringConstants.UNDERLINE +
                employeeUid.toUpperCase() +
                StringConstants.UNDERLINE +
                employeeUid.toLowerCase();
    }
}
