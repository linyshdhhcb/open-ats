package org.openats.modules.permission.api;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

/** Login navigation snapshot, independent of menu update forms. */
@Getter
@Setter
public class MenuItem {
    /** The same action names are used when checking a grant and when loading a session. */
    public static Set<String> declaredActions(Integer permsType, String apiPerms) {
        if (permsType == null || apiPerms == null || apiPerms.isEmpty()) return Set.of();
        return Set.copyOf(Arrays.asList(apiPerms.split(",")));
    }

    private String menuName;
    private Integer menuType;
    private Long parentId;
    private Integer sort;
    private String path;
    private String component;
    private Boolean frameFlag;
    private String frameUrl;
    private Boolean cacheFlag;
    private Boolean visibleFlag;
    private Boolean disabledFlag;
    private Integer permsType;
    private String webPerms;
    private String apiPerms;
    private String icon;
    private Long contextMenuId;
    private Long menuId;
    private LocalDateTime createTime;
    private Long createUserId;
    private LocalDateTime updateTime;
    private Long updateUserId;
}
