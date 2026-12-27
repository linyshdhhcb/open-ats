package org.openats.modules.file.api;

/** 校验当前员工能否将指定文件绑定为本人的头像。 */
public interface AvatarFiles {
    boolean ownsAvatar(String fileKey);
}
