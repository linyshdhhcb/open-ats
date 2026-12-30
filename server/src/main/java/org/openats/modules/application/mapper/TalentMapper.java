package org.openats.modules.application.mapper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TalentMapper {
    record Source(Long application, Long company, Long candidate, Long resume, Long consent) {}
    record Member(Long id, Long company, Long department, Long assignment, Long owner, Long opening, Long application,
                  Long candidate, Long resume, String source, String sourceName, LocalDate appliedDate, String email,
                  String category, String tags, boolean favorite, boolean downloadable, boolean confidential, Instant untilAt) {}
    record Share(Long employee, String name, Instant untilAt, boolean downloadable) {}
    record Invite(Long id, Long opening, String title, String status, Instant untilAt, Instant verifiedAt, String evidence, Long result) {}
    @org.apache.ibatis.annotations.Select("SELECT application_id FROM t_application WHERE application_id=#{application} AND privacy_state='ACTIVE' FOR UPDATE")
    Long lockSubject(Long application);
    Long lockPortal(Long application);
    Source source(Long application);
    int add(Source src, Long owner, String category, String tags);
    List<Member> members(Long actor, Long company, Long id);
    Long application(Long id);
    Long lock(Long id);
    int classify(Long id, String category, String tags);
    int favorite(Long id, Long actor, boolean value);
    List<Share> shares(Long id);
    int share(Long id, Long employee, Instant until, boolean download);
    int unshare(Long id, Long employee);
    int revoke(Long application);
    List<Invite> history(Long id);
    int expire(Long id);
    int invite(Long id, Long opening, Instant until);
    int verify(Long id, Long invite, String status, String evidence);
    int finish(Long id, Long invite, Long result);
    Long existing(Long candidate, Long opening);
}
