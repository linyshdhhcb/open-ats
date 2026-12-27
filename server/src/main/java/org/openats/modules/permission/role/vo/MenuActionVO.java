package org.openats.modules.permission.role.vo;

/** The two fields needed to interpret a menu's declared actions. */
public record MenuActionVO(Integer permsType, String apiPerms) {}
