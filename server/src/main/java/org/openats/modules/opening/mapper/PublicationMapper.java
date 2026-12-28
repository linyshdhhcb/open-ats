package org.openats.modules.opening.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import org.openats.modules.opening.vo.PublicationVO;

@Mapper
public interface PublicationMapper {
    java.util.List<org.openats.modules.opening.api.PublicOpenings.Job> referralJobs(Long actor);
    Long openingFor(@Param("company") long company, @Param("publication") long publication);
    PublicationVO latest(@Param("publication") long publication);
    Long acceptingCompany(@Param("id") Long id);
    List<PublicationVO> visible(@Param("id") Long id);
    PublicationVO current(@Param("opening") Long opening);
    int withdraw(@Param("opening") Long opening, @Param("actor") Long actor);
    int publish(@Param("opening") Long opening, @Param("actor") Long actor, @Param("row") PublicationVO row);
    int advanceVersion(@Param("opening") Long opening);
}
