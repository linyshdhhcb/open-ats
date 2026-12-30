package org.openats.modules.interview.service;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import org.openats.modules.interview.mapper.InvitationMapper;
import org.openats.modules.interview.mapper.InvitationMapper.Item;
import org.openats.modules.interview.service.InvitationEligibility.Recipient;
import org.openats.modules.notification.api.InterviewMail;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@Slf4j
public class InvitationQueueService {
    public enum Receipt { ACCEPTED, FAILED, UNKNOWN, DELIVERED }
    private final InvitationMapper mapper;
    private final InvitationEligibility access;
    private final InterviewMail mail;
    private final TransactionTemplate tx;
    private final ObjectProvider<AsyncTaskExecutor> executor;
    private final boolean enabled;
    private final AtomicBoolean running = new AtomicBoolean();

    public InvitationQueueService(InvitationMapper mapper, InvitationEligibility access, InterviewMail mail,
                                  PlatformTransactionManager transactions,
                                  @Qualifier("openats-async-executor") ObjectProvider<AsyncTaskExecutor> executor,
                                  @Value("${openats.invitation.dispatch-enabled:true}") boolean enabled) {
        this.mapper = mapper;
        this.access = access;
        this.mail = mail;
        this.tx = new TransactionTemplate(transactions);
        this.executor = executor;
        this.enabled = enabled;
    }

    @Scheduled(initialDelay=5000,fixedDelay=1000)
    public void schedule() {
        if (!enabled || !running.compareAndSet(false,true)) return;
        try {
            executor.getObject().execute(() -> {
                try {
                    dispatch();
                } catch (RuntimeException failure) {
                    log.error("Invitation dispatch interrupted ({})",failure.getClass().getSimpleName());
                } finally {
                    running.set(false);
                }
            });
        } catch (RuntimeException rejected) {
            running.set(false);
            throw rejected;
        }
    }

    public void dispatch() {
        if (TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("邮件分发不能在业务事务内运行");
        mapper.recover();
        for (int i=0; i<50; i++) {
            var candidate = mapper.next();
            if (candidate==null) break;
            var item = tx.execute(status -> claim(candidate));
            if (item==null) continue;
            var recipient = tx.execute(status -> enter(item));
            if (recipient==null) continue;
            Receipt outcome;
            try {
                var response = mail.sendInvitation(recipient.address(),recipient.roundNo(),item.itemId(),item.attempt());
                outcome = Receipt.valueOf(response.name());
            } catch (RuntimeException uncertain) {
                // Once SENDING has committed, absence of an acknowledgement is not proof of failure.
                outcome = Receipt.UNKNOWN;
            }
            receipt(item.itemId(),item.attempt(),outcome);
        }
    }

    private Item claim(Item candidate) {
        if (!access.lock(candidate.companyId())) return null;
        var item = mapper.claim(candidate);
        if (item!=null && eligible(item)==null) {
            mapper.invalidate(item);
            return null;
        }
        return item;
    }

    private Recipient enter(Item item) {
        // Match candidate booking's portal-before-company lock order. Release all locks before SMTP.
        boolean present = mapper.lockContact(item)!=null && access.lock(item.companyId())
                && mapper.lockApplication(item)!=null && mapper.lockInterview(item)!=null;
        var recipient = present ? eligible(item) : null;
        if (recipient==null) {
            mapper.invalidate(item);
            return null;
        }
        return mapper.enter(item)==1 ? recipient : null;
    }

    private Recipient eligible(Item item) {
        var recipient = access.lookup(item.companyId(),item.actorId(),item.interviewId());
        return InvitationService.valid(item,recipient) ? recipient : null;
    }

    /** Trusted transport reconciliation only. A late attempt cannot overwrite a newer attempt or terminal result. */
    public boolean receipt(long itemId, int attempt, Receipt outcome) {
        return mapper.receipt(itemId,attempt,Objects.requireNonNull(outcome).name())==1;
    }
}
