package org.openats.modules.system.config.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.openats.common.constant.ReloadConstants;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.common.util.BeanCopyUtils;
import org.openats.common.util.PageQueryUtils;
import org.openats.infrastructure.reload.annotation.ReloadListener;
import org.openats.modules.system.config.dto.ConfigCreateDTO;
import org.openats.modules.system.config.dto.ConfigQueryDTO;
import org.openats.modules.system.config.dto.ConfigUpdateDTO;
import org.openats.modules.system.config.entity.ConfigEntity;
import org.openats.modules.system.config.enums.ConfigKeyEnum;
import org.openats.modules.system.config.mapper.ConfigMapper;
import org.openats.modules.system.config.vo.ConfigVO;
import org.springframework.stereotype.Service;

/**
 * 系统配置业务类
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Slf4j
@Service
public class ConfigService {

    /**
     * 一个简单的系统配置缓存
     */
    private final ConcurrentHashMap<String, ConfigEntity> CONFIG_CACHE = new ConcurrentHashMap<>();

    @Resource
    private ConfigMapper configMapper;

    @ReloadListener(ReloadConstants.CONFIG_RELOAD)
    public void configReload(String param) {
        this.loadConfigCache();
    }

    /**
     * 初始化系统设置缓存
     */
    @PostConstruct
    private void loadConfigCache() {
        CONFIG_CACHE.clear();
        List<ConfigEntity> entityList = configMapper.selectList(null);
        if (CollectionUtils.isEmpty(entityList)) {
            return;
        }
        entityList.forEach(entity -> this.CONFIG_CACHE.put(entity.getConfigKey().toLowerCase(), entity));
        log.info("################# 系统配置缓存初始化完毕:{} ###################", CONFIG_CACHE.size());
    }

    /**
     * 刷新系统设置缓存
     */
    private void refreshConfigCache(Long configId) {
        // 重新查询 加入缓存
        ConfigEntity configEntity = configMapper.selectById(configId);
        if (null == configEntity) {
            return;
        }
        this.CONFIG_CACHE.put(configEntity.getConfigKey().toLowerCase(), configEntity);
    }

    /**
     * 分页查询系统配置
     *
     */
    public ApiResponse<PageResult<ConfigVO>> queryConfigPage(ConfigQueryDTO queryForm) {
        Page<?> page = PageQueryUtils.convert2PageQuery(queryForm);
        List<ConfigEntity> entityList = configMapper.queryByPage(page, queryForm);
        PageResult<ConfigVO> pageResult = PageQueryUtils.convert2PageResult(page, entityList, ConfigVO.class);
        return ApiResponse.ok(pageResult);
    }

    /**
     * 查询配置缓存
     *
     */
    public ConfigVO getConfig(ConfigKeyEnum configKey) {
        return this.getConfig(configKey.getValue());
    }

    /**
     * 查询配置缓存
     *
     */
    public ConfigVO getConfig(String configKey) {
        if (StrUtil.isBlank(configKey)) {
            return null;
        }
        ConfigEntity entity = this.CONFIG_CACHE.get(configKey.toLowerCase());
        return BeanCopyUtils.copy(entity, ConfigVO.class);
    }

    /**
     * 查询配置缓存参数
     *
     */
    public String getConfigValue(ConfigKeyEnum configKey) {
        ConfigVO config = this.getConfig(configKey);
        return config == null ? null : config.getConfigValue();
    }

    /**
     * 根据参数key查询 并转换为对象
     *
     */
    public <T> T getConfigValue2Obj(ConfigKeyEnum configKey, Class<T> clazz) {
        String configValue = this.getConfigValue(configKey);
        return JSON.parseObject(configValue, clazz);
    }

    /**
     * 添加系统配置
     *
     */
    public ApiResponse<String> add(ConfigCreateDTO configAddForm) {
        ConfigEntity entity = configMapper.selectByKey(configAddForm.getConfigKey());
        if (null != entity) {
            return ApiResponse.error(UserErrorCodeEnum.ALREADY_EXIST);
        }
        entity = BeanCopyUtils.copy(configAddForm, ConfigEntity.class);
        configMapper.insert(entity);

        // 刷新缓存
        this.refreshConfigCache(entity.getConfigId());
        return ApiResponse.ok();
    }

    /**
     * 更新系统配置
     *
     */
    public ApiResponse<String> updateConfig(ConfigUpdateDTO updateDTO) {
        Long configId = updateDTO.getConfigId();
        ConfigEntity entity = configMapper.selectById(configId);
        if (null == entity) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }
        ConfigEntity alreadyEntity = configMapper.selectByKey(updateDTO.getConfigKey());
        if (null != alreadyEntity && !Objects.equals(configId, alreadyEntity.getConfigId())) {
            return ApiResponse.error(UserErrorCodeEnum.ALREADY_EXIST, "config key 已存在");
        }

        // 更新数据
        entity = BeanCopyUtils.copy(updateDTO, ConfigEntity.class);
        configMapper.updateById(entity);

        // 刷新缓存
        this.refreshConfigCache(configId);
        return ApiResponse.ok();
    }

    /**
     * 更新系统配置
     *
     */
    public ApiResponse<String> updateValueByKey(ConfigKeyEnum key, String value) {
        ConfigVO config = this.getConfig(key);
        if (null == config) {
            return ApiResponse.error(UserErrorCodeEnum.DATA_NOT_EXIST);
        }

        // 更新数据
        Long configId = config.getConfigId();
        ConfigEntity entity = new ConfigEntity();
        entity.setConfigId(configId);
        entity.setConfigValue(value);
        configMapper.updateById(entity);

        // 刷新缓存
        this.refreshConfigCache(configId);
        return ApiResponse.ok();
    }
}
