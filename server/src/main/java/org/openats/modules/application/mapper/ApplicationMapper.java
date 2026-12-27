package org.openats.modules.application.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.openats.modules.application.dto.RegisterDTO;
import org.openats.modules.application.entity.ApplicationEntity;
import org.openats.modules.application.entity.RegistrationEntity;

@Mapper
public interface ApplicationMapper {
    Long opening(@Param("id") long id);
    ApplicationEntity detail(@Param("company") long company, @Param("opening") long opening, @Param("id") long id);
    long count(@Param("company") long company, @Param("opening") long opening);
    List<ApplicationEntity> page(@Param("company") long company, @Param("opening") long opening,
                                 @Param("offset") long offset, @Param("limit") int limit);
    RegistrationEntity receipt(RegistrationEntity key);
    int register(@Param("input") RegisterDTO input, @Param("key") RegistrationEntity key,
                 @Param("candidate") long candidate, @Param("resume") long resume);
    int startVisit(RegistrationEntity key);
    int remember(RegistrationEntity key);
}
