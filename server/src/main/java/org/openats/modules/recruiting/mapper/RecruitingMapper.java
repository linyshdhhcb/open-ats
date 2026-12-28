package org.openats.modules.recruiting.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.recruiting.entity.AssignmentEntity;
import org.openats.modules.recruiting.entity.CompanyEntity;
import org.openats.modules.recruiting.entity.ReceiptEntity;

@Mapper
public interface RecruitingMapper {
    int createCompany(@Param("company") CompanyEntity company, @Param("actor") long actor);
    CompanyEntity companyByRef(@Param("ref") String ref);
    CompanyEntity company(@Param("id") long id, @Param("lock") boolean lock);
    List<Long> departments(@Param("id") long id);
    int addDepartment(@Param("company") long company, @Param("department") long department);
    int addMember(@Param("company") long company, @Param("employee") long employee, @Param("department") long department);
    List<AssignmentEntity> assignments(@Param("company") Long company, @Param("ids") List<Long> ids);
    List<AssignmentEntity> eligibleRows(@Param("company") long company, @Param("department") long department);
    List<Long> members(@Param("company") long company);
    Long membership(@Param("company") long company, @Param("employee") long employee);
    int addAssignment(@Param("row") AssignmentEntity row, @Param("actor") long actor);
    List<AssignmentEntity> mine(@Param("employee") long employee);
    AssignmentEntity manager(@Param("company") long company, @Param("employee") long employee);
    AssignmentEntity assignment(@Param("company") long company, @Param("id") long id);
    long count(@Param("company") long company, @Param("department") Long department);
    List<AssignmentEntity> page(@Param("company") long company, @Param("department") Long department,
                                @Param("offset") long offset, @Param("limit") int limit);
    int revoke(@Param("company") long company, @Param("id") long id, @Param("version") long version,
               @Param("actor") long actor, @Param("reason") String reason);
    ReceiptEntity receipt(ReceiptEntity key);
    int remember(ReceiptEntity row);
}
