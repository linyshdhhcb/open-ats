package org.openats.modules.opening.service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.opening.api.OfferTerms.Terms;
import org.openats.modules.opening.api.SeatApplications;
import org.openats.modules.opening.api.SeatFacts;
import org.openats.modules.opening.api.SeatFacts.Fact;
import org.openats.modules.opening.dto.*;
import org.openats.modules.opening.entity.OpeningReceiptEntity;
import org.openats.modules.opening.mapper.OpeningMapper;
import org.openats.modules.opening.mapper.SeatMapper;
import org.openats.modules.opening.vo.*;
import org.openats.modules.recruiting.api.OpeningAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SeatService {
    private final OpeningMapper openings;
    private final SeatMapper mapper;
    private final SeatFacts facts;
    private final SeatApplications applications;
    private final CurrentStaff identity;
    private final OpeningAccess access;

    boolean lock(Long company, Long opening, Long seat) {
        return mapper.lock(company, opening, seat) != null;
    }

    private List<SeatVO> inventory(Long company, List<Long> ids) {
        var rows = mapper.inventory(company, ids);
        var offers = facts.commitments(company, rows.stream().map(SeatVO::getSeatId).toList());
        var stages = applications.statuses(company, offers.stream().map(Fact::applicationId).distinct().toList());
        var active = offers.stream().collect(Collectors.groupingBy(Fact::seatId));
        for (var seat : rows) {
            seat.setFrozen(seat.getFreezeId() != null);
            var claims = active.getOrDefault(seat.getSeatId(), List.of());
            String group = classify(seat, claims, stages);
            seat.setAnomaly(group == null);
            seat.setGroupCode(group == null ? "PENDING_RELEASE" : group);
            seat.setAvailable("IDLE".equals(group) && !seat.isFrozen());
            if ("ARRIVED".equals(group)) seat.setArrivalId(claims.get(0).arrivalId());
        }
        return rows;
    }

    private static String classify(SeatVO seat, List<Fact> claims, java.util.Map<Long, SeatApplications.Status> stages) {
        if ("OPEN".equals(seat.getStatus()))
            return seat.getOccupationId() == null && claims.isEmpty() ? "IDLE" : null;
        if (seat.getOccupationId() == null || claims.size() != 1) return null;
        var fact = claims.get(0);
        if (!seat.getOccupationId().equals(fact.occupationId()) || !Objects.equals(seat.getOfferId(), fact.offerId())) return null;
        var status = stages.get(fact.applicationId());
        String expected = "PENDING_RELEASE".equals(fact.groupCode()) ? "REJECTED" : fact.groupCode();
        if (status == null || !seat.getOpeningId().equals(status.openingId()) || !status.stage().equals(expected)) return null;
        if ("FILLED".equals(seat.getStatus()))
            return "ARRIVED".equals(fact.groupCode()) && fact.arrivalId() != null ? "ARRIVED" : null;
        if (status.withdrawalPending()) return "PENDING_RELEASE";
        return fact.groupCode() != null && List.of("WAIT_RESPONSE", "PENDING_RELEASE", "PENDING_ARRIVAL").contains(fact.groupCode())
                ? fact.groupCode() : null;
    }

    void describe(Long company, List<OpeningVO> rows, boolean detail) {
        if (rows.isEmpty()) return;
        var grouped = inventory(company, rows.stream().map(OpeningVO::getOpeningId).toList())
                .stream().collect(Collectors.groupingBy(SeatVO::getOpeningId));
        for (var row : rows) {
            var seats = grouped.getOrDefault(row.getOpeningId(), List.of());
            if (detail) {
                boolean actors = row.getAllowedActions() != null && row.getAllowedActions().contains("OPENING_UNFREEZE_SEAT")
                        && identity.has("opening:unfreezeSeat");
                var history = mapper.history(company, row.getOpeningId(), actors).stream()
                        .collect(Collectors.groupingBy(SeatFreezeVO::getSeatId));
                seats.forEach(s -> s.setFreezes(history.getOrDefault(s.getSeatId(), List.of())));
                row.setSeats(seats);
            }
            row.setEffectiveCount(seats.size());
            for (var seat : seats) {
                if (!row.getOwnerAssignmentId().equals(seat.getOwnerAssignmentId())) {
                    seat.setGroupCode("PENDING_RELEASE");
                    seat.setAnomaly(true);
                    seat.setAvailable(false);
                }
                if (seat.isFrozen()) row.setFrozenCount(row.getFrozenCount() + 1);
                if (seat.isAvailable()) row.setAvailableCount(row.getAvailableCount() + 1);
                switch (seat.getGroupCode()) {
                    case "IDLE" -> row.setIdleCount(row.getIdleCount() + 1);
                    case "WAIT_RESPONSE" -> row.setWaitingResponseCount(row.getWaitingResponseCount() + 1);
                    case "PENDING_ARRIVAL" -> row.setPendingArrivalCount(row.getPendingArrivalCount() + 1);
                    case "PENDING_RELEASE" -> row.setPendingReleaseCount(row.getPendingReleaseCount() + 1);
                    case "ARRIVED" -> row.setArrivedCount(row.getArrivedCount() + 1);
                    default -> throw new IllegalStateException("未知名额分组");
                }
            }
            if ("PENDING".equals(row.getFullNoticeStatus()) && (!full(row)
                    || seats.stream().noneMatch(s -> Objects.equals(row.getFullFactId(), s.getArrivalId()))))
                row.setFullNoticeStatus("INVALID");
        }
    }

    private static boolean full(OpeningVO row) {
        return row.getPeriodId() != null && row.getEffectiveCount() > 0
                && row.getEffectiveCount() == row.getSeatCount() && row.getArrivedCount() == row.getEffectiveCount();
    }

    List<Terms> terms(List<Long> ids, boolean lock) {
        if (ids.isEmpty()) return List.of();
        if (lock) openings.lockOpenings(ids);
        var rows = openings.terms(ids, lock);
        var blocked = new java.util.HashSet<Long>();
        for (var company : rows.stream().collect(Collectors.groupingBy(Terms::companyId)).entrySet()) {
            var jobs = company.getValue().stream().map(Terms::openingId).distinct().toList();
            var seats = inventory(company.getKey(), jobs).stream().collect(Collectors.toMap(SeatVO::getSeatId, s -> s));
            for (var item : company.getValue()) {
                var seat = seats.get(item.seatId());
                if (seat == null || seat.isAnomaly() || !item.assignmentId().equals(seat.getOwnerAssignmentId())
                        || "OPEN".equals(item.status()) && !seat.isAvailable()) blocked.add(item.seatId());
            }
        }
        return rows.stream().map(t -> blocked.contains(t.seatId()) ? t.blocked() : t).toList();
    }

    void arrival(Long company, Long opening, Long fact, Instant recorded) {
        var row = openings.find(opening, true);
        if (row == null || !company.equals(row.getCompanyId())) throw new IllegalStateException("到岗职位不一致");
        describe(company, List.of(row), true);
        if ("CLOSED".equals(row.getIntakeStatus()) || !full(row) || row.getSeats().stream().noneMatch(s -> fact.equals(s.getArrivalId()))) return;
        if (fact.equals(row.getFullFactId())) return;
        one(mapper.publish(company, opening, row.getPeriodId(), fact, recorded));
    }

    @Transactional
    public ApiResponse<SeatReceiptVO> freezeSeat(FreezeSeatDTO input) {
        if (input.getFreezeId() != null) return conflict("新冻结不能指定冻结号");
        return change(input, "FREEZE_SEAT", "OPENING_FREEZE_SEAT");
    }

    @Transactional
    public ApiResponse<SeatReceiptVO> unfreezeSeat(FreezeSeatDTO input) {
        if (input.getFreezeId() == null) return conflict("请选择本次冻结");
        return change(input, "UNFREEZE_SEAT", "OPENING_UNFREEZE_SEAT");
    }

    @Transactional
    public ApiResponse<SeatReceiptVO> ackFullNotice(AckFullNoticeDTO input) {
        return change(input, "ACK_FULL_NOTICE", "OPENING_CLOSE");
    }

    private ApiResponse<SeatReceiptVO> change(SeatCommandDTO input, String command, String action) {
        var actor = identity.currentStaffId();
        var subject = openings.find(input.getOpeningId(), false);
        if (actor == null || subject == null || !access.lockForWrite(subject.getCompanyId(),
                subject.getDepartmentId(), actor, actor)) return denied();
        var company = subject.getCompanyId();
        var row = openings.find(input.getOpeningId(), true);
        if (row == null || !row.getCompanyId().equals(company)
                || !row.getDepartmentId().equals(subject.getDepartmentId())) return denied();
        var grant = OpeningService.authorized(row, access.grants(company, actor), action);
        if (grant == null) return denied();
        var key = input instanceof FreezeSeatDTO freeze
                ? OpeningService.command(company, actor, command, input.getRequestId(), input.getOpeningId(),
                        input.getPeriodId(), input.getExpectedVersion(), freeze.getSeatId(), freeze.getExpectedSeatVersion(),
                        freeze.getFreezeId(), freeze.getReason())
                : OpeningService.command(company, actor, command, input.getRequestId(), input.getOpeningId(),
                        input.getPeriodId(), input.getExpectedVersion(), ((AckFullNoticeDTO) input).getFullFactId());
        var prior = openings.receipt(key);
        if (prior != null) {
            if (!grant.id().equals(prior.getAssignmentId())) return denied();
            return key.getContentDigest().equals(prior.getContentDigest()) ? receipt(prior) : conflict("请求编号已用于其他内容");
        }
        if (!input.getPeriodId().equals(row.getPeriodId()) || !input.getExpectedVersion().equals(row.getVersion()))
            return conflict("职位轮次或版本已变化，请刷新");
        key.setAssignmentId(grant.id());
        key.setOpeningId(row.getOpeningId());
        key.setPeriodId(row.getPeriodId());
        key.setVersion(row.getVersion() + 1);
        if (input instanceof FreezeSeatDTO freeze) {
            if (!freeze.getExpectedSeatVersion().equals(mapper.lock(company, row.getOpeningId(), freeze.getSeatId())))
                return conflict("名额或版本已变化，请刷新");
            describe(company, List.of(row), true);
            var seat = row.getSeats().stream().filter(s -> s.getSeatId().equals(freeze.getSeatId())).findFirst().orElseThrow();
            key.setReason(freeze.getReason());
            key.setResultType("FREEZE");
            key.setResultVersion(seat.getVersion() + 1);
            if (freeze.getFreezeId() == null) {
                if (seat.isFrozen() || seat.isAnomaly() || "FILLED".equals(seat.getStatus())) return conflict("该名额不可冻结");
                key.setResultId(Objects.requireNonNull(mapper.freeze(key, seat.getSeatId())));
            } else {
                if (!freeze.getFreezeId().equals(seat.getFreezeId())) return conflict("本次冻结已变化，请重新确认");
                key.setResultId(freeze.getFreezeId());
                one(mapper.unfreeze(key, seat.getSeatId()));
            }
            one(mapper.reviseSeat(seat.getSeatId(), seat.getVersion()));
        } else {
            var ack = (AckFullNoticeDTO) input;
            describe(company, List.of(row), false);
            if (!"PENDING".equals(row.getFullNoticeStatus()) || !ack.getFullFactId().equals(row.getFullFactId()))
                return conflict("招满条件或提示已变化");
            key.setReason("暂不关岗");
            key.setResultType("FULL_NOTICE");
            key.setResultId(ack.getFullFactId());
            key.setResultVersion(key.getVersion());
            one(mapper.acknowledge(key));
        }
        one(mapper.reviseOpening(row.getOpeningId(), row.getVersion()));
        one(openings.remember(key));
        return receipt(key);
    }

    private static void one(int changed) {
        if (changed != 1) throw new IllegalStateException("名额记录已变化");
    }

    private static ApiResponse<SeatReceiptVO> receipt(OpeningReceiptEntity key) {
        return ApiResponse.ok(new SeatReceiptVO(key.getOpeningId(), key.getVersion(), key.getResultId(), key.getResultVersion()));
    }

    private static ApiResponse<SeatReceiptVO> denied() {
        return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
    }

    private static ApiResponse<SeatReceiptVO> conflict(String message) {
        return ApiResponse.error(UserErrorCodeEnum.PARAM_ERROR, message);
    }
}
