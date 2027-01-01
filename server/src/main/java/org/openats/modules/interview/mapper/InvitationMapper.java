package org.openats.modules.interview.mapper;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InvitationMapper {
    record Batch(Long batchId, Long companyId, Long actorId, String requestDigest, String items, Instant createdAt) {}
    record Item(Long itemId, Long companyId, Long applicationId, Long interviewId, Long scheduleVersion,
                Long accessId, Long consentId, Long actorId, String status, int attempt, Instant leaseUntil) {}
    record Key(Long companyId, Long applicationId, Long interviewId, Long scheduleVersion, Long accessId) {}

    Batch prior(@Param("company") Long company, @Param("actor") Long actor, @Param("request") String request);
    Batch insertBatch(@Param("company") Long company, @Param("actor") Long actor, @Param("request") String request,
                      @Param("digest") String digest, @Param("refs") String refs);
    Batch detail(@Param("company") Long company, @Param("actor") Long actor, @Param("batch") Long batch);
    long total(@Param("company") Long company, @Param("actor") Long actor);
    List<Batch> page(@Param("company") Long company, @Param("actor") Long actor,
                     @Param("offset") long offset, @Param("size") int size);

    Item find(Key key);
    Long enqueue(@Param("key") Key key, @Param("consent") Long consent, @Param("actor") Long actor);
    Item item(@Param("company") Long company, @Param("id") Long id);
    @org.apache.ibatis.annotations.Select("""
        SELECT EXISTS(SELECT FROM t_interview_invite_item WHERE company_id=#{company} AND item_id=#{item}
          AND actor_id=#{actor} AND attempt=#{attempt} AND bounce_reason=#{reason})
        """)
    boolean sameBounce(Long company, Long item, Long actor, Integer attempt, String reason);
    int bounce(Long company, Long item, Long actor, Integer attempt, String reason);
    int retry(@Param("item") Item item, @Param("actor") Long actor);

    int recover();
    Item next();
    Item claim(Item item);
    Long lockContact(Item item);
    Long lockApplication(Item item);
    Long lockInterview(Item item);
    int enter(Item item);
    int invalidate(Item item);
    int receipt(@Param("itemId") Long itemId, @Param("attempt") int attempt, @Param("outcome") String outcome);
}
