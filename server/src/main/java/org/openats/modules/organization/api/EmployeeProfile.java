package org.openats.modules.organization.api;

import lombok.Getter;
import lombok.Setter;

/** Deliberately excludes password, UID and persistence metadata. */
@Getter
@Setter
public class EmployeeProfile {
    private Long employeeId;
    private String loginName;
    private String actualName;
    private String avatar;
    private Integer gender;
    private String phone;
    private String email;
    private Long departmentId;
    private Long positionId;
    private Boolean administratorFlag;
    private Boolean disabledFlag;
    private Boolean deletedFlag;
    private String remark;
}
