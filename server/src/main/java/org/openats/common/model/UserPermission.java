package org.openats.common.model;

import java.io.Serializable;
import java.util.List;
import lombok.Data;

/**
 * sa-token 所需的权限信息
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

@Data
public class UserPermission implements Serializable {

    /**
     * 权限列表
     */
    private List<String> permissionList;

    /**
     * 角色列表
     */
    private List<String> roleList;

}
