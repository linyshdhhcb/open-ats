package org.openats.modules.opening.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.common.response.PageResult;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.api.ApplicationAccess;
import org.openats.modules.opening.entity.OpeningReceiptEntity;
import org.openats.modules.opening.mapper.OpeningMapper;
import org.openats.modules.opening.vo.*;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.openats.modules.recruiting.api.OpeningAccess.Grant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OpeningService implements ApplicationAccess, org.openats.modules.opening.api.OfferTerms {
    private final OpeningMapper mapper;
    private final CurrentStaff identity;
    private final OpeningAccess access;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<PageResult<OpeningVO>> queryPage(OpeningQueryDTO input) {
        Long actor = identity.currentStaffId();
        if (actor == null) return denied();
        var scope = access.grants(input.getCompanyId(), actor).stream()
                .filter(g -> g.actions().contains("OPENING_READ"))
                .filter(g -> input.getDepartmentId() == null || g.permits(input.getDepartmentId(), "OPENING_READ"))
                .toList();
        if (scope.isEmpty()) return denied();
        long size = input.getPageSize();
        long total = mapper.count(input, scope);
        var rows = mapper.page(input, scope, (input.getPageNum() - 1L) * size);
        var page = new PageResult<OpeningVO>();
        page.setPageNum(input.getPageNum().longValue());
        page.setPageSize(size);
        page.setPages((total + size - 1) / size);
        page.setTotal(total);
        page.setList(rows);
        page.setEmptyFlag(rows.isEmpty());
        return ApiResponse.ok(page);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApiResponse<OpeningVO> detail(Long id) {
        Long actor = identity.currentStaffId();
        var row = mapper.find(id, false);
        if (actor == null || row == null || !canRead(row, access.grants(row.getCompanyId(), actor))) return denied();
        row.setSeats(mapper.seats(id));
        return ApiResponse.ok(row);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Scope applicationScope(Long openingId, Operation operation) {
        Long actor = identity.currentStaffId();
        if (actor == null || openingId == null) return null;
        var row = mapper.find(openingId, false);
        if (row == null) return null;
        Long company = row.getCompanyId();
        Long department = row.getDepartmentId();
        boolean writing = operation == Operation.REGISTER || operation == Operation.ADVANCE || operation == Operation.SCHEDULE
                || operation == Operation.DRAFT || operation == Operation.ISSUE;
        if (writing) {
            if (!access.lockForWrite(company, department, actor, actor)) return null;
            row = mapper.find(openingId, true);
            if (row == null || !company.equals(row.getCompanyId()) || !department.equals(row.getDepartmentId())
                    || (operation == Operation.REGISTER && row.getAvailableCount() < 1)) return null;
        }
        var readers = new java.util.ArrayList<Long>();
        for (var grant : access.grants(company, actor)) {
            if (grant.manager() || !grant.permits(department, operation == Operation.ISSUE ? "OFFER_READ" : "OPENING_READ")) continue;
            boolean board = grant.actions().contains("APPLICATION_READ");
            boolean read = board && grant.actions().contains("RESUME_READ");
            boolean advance = board && grant.actions().contains("APPLICATION_ADVANCE");
            boolean permitted = switch (operation) {
                case REGISTER -> grant.actions().contains("APPLICATION_REGISTER");
                case MATERIAL -> read;
                case BOARD -> board;
                case ADVANCE -> advance;
                case ISSUE -> grant.actions().contains("OFFER_ISSUE");
                case DRAFT -> board && grant.actions().containsAll(List.of("OFFER_READ", "OFFER_CREATE", "SALARY_WRITE"));
                case SCHEDULE -> board && grant.actions().contains("INTERVIEW_SCHEDULE");
            };
            if (!permitted) continue;
            if (actor.equals(row.getOwnerEmployeeId()) && grant.id().equals(row.getOwnerAssignmentId())) {
                return new Scope(company, actor, grant.id(), read && grant.fields().contains("CONTACT"),
                        read && grant.actions().contains("RESUME_REUSE"), advance, false, List.of(), department);
            }
            if (!writing) readers.add(grant.id());
        }
        if (readers.isEmpty()) return null;
        Long owner = row.getOwnerAssignmentId();
        boolean activeOwner = access.grants(company, row.getOwnerEmployeeId()).stream()
                .anyMatch(g -> g.id().equals(owner) && !g.manager() && g.permits(department, "OPENING_READ")
                        && g.actions().contains("APPLICATION_READ"));
        return activeOwner ? new Scope(company, actor, owner, false, false, false, true, List.copyOf(readers), department) : null;
    }

    @Override
    public List<Long> scheduledOpenings(Long company, Long actor, List<Long> assignments) {
        return assignments.isEmpty() || !actor.equals(identity.currentStaffId())
                ? List.of() : mapper.scheduledOpenings(company, actor, assignments);
    }

    @Override
    public List<Terms> terms(List<Long> seats, boolean lock) {
        return seats.isEmpty() ? List.of() : mapper.terms(seats, lock);
    }

    private static boolean canRead(OpeningVO row, List<Grant> grants) {
        return grants.stream().anyMatch(g -> g.permits(row.getDepartmentId(), "OPENING_READ")
                && (g.manager() || g.id().equals(row.getOwnerAssignmentId())));
    }

    private Long assignee(Long company, Long department, Long owner) {
        return access.grants(company, owner).stream().filter(g -> g.permits(department, "OPENING_READ"))
                .map(Grant::id).max(Long::compareTo).orElse(null);
    }

    @Transactional
    public ApiResponse<OpeningReceiptVO> create(OpeningCreateDTO input) {
        Long actor = identity.currentStaffId();
        Long company = input.getCompanyId();
        Long dept = input.getDepartmentId();
        Long owner = input.getOwnerEmployeeId();
        if (actor == null || !access.lockForWrite(company, dept, actor, owner)) return denied();
        var grants = access.grants(company, actor);
        if (grants.stream().noneMatch(g -> g.permits(dept, "OPENING_CREATE"))) return denied();
        Long assignment = assignee(company, dept, owner);
        if (assignment == null) return denied();

        var key = command(company, actor, "CREATE", input.getRequestId(), dept, input.getTitle(),
                input.getLocation(), owner, input.getSeatCount(), input.getTargetDate());
        var prior = mapper.receipt(key);
        if (prior != null) {
            var current = mapper.find(prior.getOpeningId(), false);
            // A create-only grant can recover the original receipt until responsibility changes.
            if (current == null || (!canRead(current, grants)
                    && (!current.getVersion().equals(prior.getVersion())
                        || !current.getOwnerAssignmentId().equals(assignment)))) return denied();
            return replay(key, prior);
        }
        var row = new OpeningVO();
        row.setCompanyId(company);
        row.setDepartmentId(dept);
        row.setTitle(input.getTitle().strip());
        row.setLocation(input.getLocation().strip());
        row.setOwnerEmployeeId(owner);
        row.setOwnerAssignmentId(assignment);
        row.setSeatCount(input.getSeatCount());
        row.setTargetDate(input.getTargetDate());
        requireCount(mapper.create(row, actor), 1);
        requireCount(mapper.addSeats(row.getOpeningId()), input.getSeatCount());
        return remember(key, row.getOpeningId(), 1L);
    }

    @Transactional
    public ApiResponse<OpeningReceiptVO> reassign(OpeningReassignDTO input) {
        Long actor = identity.currentStaffId();
        Long owner = input.getOwnerEmployeeId();
        if (actor == null || actor.equals(owner)) return denied();
        var subject = mapper.find(input.getOpeningId(), false);
        if (subject == null) return denied();
        Long company = subject.getCompanyId();
        Long dept = subject.getDepartmentId();
        // Lock company before opening, so concurrent revocation and handoff have a single order.
        if (!access.lockForWrite(company, dept, actor, owner)
                || access.grants(company, actor).stream().noneMatch(g -> g.manager()
                    && g.permits(dept, "OPENING_REASSIGN") && g.actions().contains("OPENING_READ"))) return denied();
        Long next = assignee(company, dept, owner);
        if (next == null) return denied();
        var row = mapper.find(input.getOpeningId(), true);
        if (row == null || !company.equals(row.getCompanyId()) || !dept.equals(row.getDepartmentId())) return denied();
        var key = command(company, actor, "REASSIGN", input.getRequestId(), input.getOpeningId(),
                input.getPreviousAssignmentId(), owner, input.getExpectedVersion(), input.getReason());
        var prior = mapper.receipt(key);
        if (prior != null) return replay(key, prior);
        if (!row.getVersion().equals(input.getExpectedVersion())
                || !row.getOwnerAssignmentId().equals(input.getPreviousAssignmentId())
                || row.getOwnerEmployeeId().equals(owner)) return conflict("请刷新职位并选择新的负责人");
        requireCount(mapper.handoff(input, next, actor), 1);
        requireCount(mapper.changeOwner(input, next), 1);
        requireCount(mapper.changeSeats(row.getOpeningId()), row.getSeatCount());
        return remember(key, row.getOpeningId(), row.getVersion() + 1);
    }

    private static void requireCount(int actual, int expected) {
        if (actual != expected) throw new IllegalStateException("职位与名额写入数量不一致");
    }

    private static OpeningReceiptEntity command(Long company, Long actor, String command, String request, Object... parts) {
        var key = new OpeningReceiptEntity();
        key.setCompanyId(company);
        key.setActorId(actor);
        key.setCommand(command);
        key.setRequestId(request);
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (Object part : parts) {
                String s = part == null ? "" : part.toString();
                digest.update(((part == null ? -1 : s.length()) + ":" + s).getBytes(StandardCharsets.UTF_8));
            }
            key.setContentDigest(HexFormat.of().formatHex(digest.digest()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        return key;
    }

    private ApiResponse<OpeningReceiptVO> remember(OpeningReceiptEntity key, Long opening, Long version) {
        key.setOpeningId(opening);
        key.setVersion(version);
        requireCount(mapper.remember(key), 1);
        return replay(key, key);
    }

    private ApiResponse<OpeningReceiptVO> replay(OpeningReceiptEntity key, OpeningReceiptEntity prior) {
        if (!key.getContentDigest().equals(prior.getContentDigest())) return conflict("请求编号已用于其他内容");
        var seats = mapper.seats(prior.getOpeningId()).stream().map(SeatVO::getSeatId).toList();
        return ApiResponse.ok(new OpeningReceiptVO(prior.getOpeningId(), seats, prior.getVersion()));
    }

    private static <T> ApiResponse<T> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static <T> ApiResponse<T> conflict(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Reservation occupy(Terms seat, Long offerId, Long contentVersion) {
        if (!seat.ownerId().equals(identity.currentStaffId()) || mapper.occupy(seat) != 1) return null;
        var reservation = mapper.reserve(seat, offerId, contentVersion);
        if (reservation == null) throw new IllegalStateException("名额占用写入失败");
        return reservation;
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public boolean active(Claim claim) {
        return mapper.active(claim) != null;
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void settle(Claim claim, boolean fill) {
        if (mapper.settle(claim, fill ? "FILLED" : "OPEN") != 1 || (!fill && mapper.release(claim) != 1)) {
            throw new IllegalStateException("占用轮次已变更");
        }
    }
}
