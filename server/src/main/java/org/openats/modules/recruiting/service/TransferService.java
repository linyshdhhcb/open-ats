package org.openats.modules.recruiting.service;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import org.apache.commons.codec.digest.DigestUtils;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.config.RecruitingApprovalProperties;
import org.openats.modules.recruiting.dto.TransferDTO;
import org.openats.modules.recruiting.mapper.*;
import org.openats.modules.recruiting.vo.TransferVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransferService {
    private final RecruitingMapper recruiting;
    private final OpeningAccess access;
    private final TransferMapper mapper;
    private final CurrentStaff staff;
    private final RecruitingApprovalProperties approvals;
    private final PlatformTransactionManager transactions;
    @Value("${openats.transfer.directory:}") private String directory;

    private boolean authorized(long company,long grant,long actor,String recipient,boolean lock) {
        if (!mapper.canTransfer() || !staff.has("recruiting:transfer")) return false;
        if (lock && !access.lockForWrite(company,recruiting.departments(company),List.of(actor))) return false;
        var subject = recruiting.company(company,false);
        if (subject==null || access.grants(company,actor).stream().noneMatch(g ->
                g.id()==grant && g.department()==null && g.actions().contains("TRANSFER_EXPORT"))) return false;
        var row = recruiting.assignment(company,grant);
        return row!=null && row.getValidUntil()!=null && row.getValidUntil().toInstant().isAfter(Instant.now())
                && approvals.getApprovals().stream().anyMatch(a->subject.getApprovalRef().equals(a.getApprovalRef())
                && a.getTransferEmployeeIds().contains(actor) && (recipient==null || recipient.equals(a.getTransferRecipient())));
    }

    public ApiResponse<List<TransferVO>> list(TransferDTO input) {
        long actor=staff.currentStaffId();
        if (!authorized(input.companyId(),input.assignmentId(),actor,null,false)) return denied();
        return ApiResponse.ok(mapper.list(input.companyId(),actor,input.assignmentId()));
    }

    @Transactional
    public ApiResponse<TransferVO> request(TransferDTO.Create input) {
        long actor=staff.currentStaffId(), company=input.companyId(), grant=input.assignmentId();
        if (!authorized(company,grant,actor,input.recipient(),true)) return denied();
        var prior=mapper.previous(company,actor,grant,input.requestId());
        if (prior!=null) return prior.recipient().equals(input.recipient()) ? ApiResponse.ok(prior) : denied();
        if (mapper.request(company,actor,grant,input.recipient(),input.requestId())!=1) return denied();
        return ApiResponse.ok(mapper.previous(company,actor,grant,input.requestId()));
    }

    public byte[] download(TransferDTO.Delivery input) {
        long actor=staff.currentStaffId(), company=input.companyId(), grant=input.assignmentId();
        if (directory.isBlank() || !authorized(company,grant,actor,input.recipient(),false)) return null;
        String digest=mapper.ready(company,actor,grant,input.packageId());
        if (digest==null) return null;
        Path root=Path.of(directory).toAbsolutePath().normalize();
        Path file=root.resolve(input.packageId()+".oats");
        try {
            if (!root.equals(root.toRealPath()) || !Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)
                    || Files.size(file)>256L*1024*1024) return null;
            byte[] data;
            try (var stream=Files.newInputStream(file,LinkOption.NOFOLLOW_LINKS)) {
                data=stream.readNBytes(256*1024*1024+1);
            }
            if (data.length>256*1024*1024 || !DigestUtils.sha256Hex(data).equals(digest)) return null;
            Boolean claimed=new TransactionTemplate(transactions).execute(tx ->
                    authorized(company,grant,actor,input.recipient(),true)
                    && mapper.claim(company,actor,grant,input.packageId(),digest,input.recipient())==1);
            return Boolean.TRUE.equals(claimed) ? data : null;
        } catch (java.io.IOException unavailable) {
            return null;
        }
    }

    @Transactional
    public ApiResponse<Boolean> acknowledge(TransferDTO.Receipt input) {
        long actor=staff.currentStaffId(), company=input.companyId(), grant=input.assignmentId();
        if (!authorized(company,grant,actor,input.recipient(),true)
                || mapper.deliver(company,actor,grant,input.packageId(),input.digest(),input.recipient())!=1) return denied();
        return ApiResponse.ok(true);
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }
}
