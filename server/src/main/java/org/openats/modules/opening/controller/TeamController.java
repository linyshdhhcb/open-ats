package org.openats.modules.opening.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.opening.dto.TeamDTO;
import org.openats.modules.opening.service.TeamService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name="招聘协作")
@AuditedAction
@RequiredArgsConstructor
public class TeamController {
    private final TeamService team;

    @PostMapping("/opening/team/overview")
    @Operation(summary="查询本人获授的部门汇总和协作范围")
    public ApiResponse<?> overview(@Valid @RequestBody TeamDTO.Query query) { return team.overview(query); }

    @PostMapping("/opening/team/thread")
    @PreAuthorize("@permission.has('application:board')")
    @Operation(summary="读取有效职位或单条应聘协作")
    public ApiResponse<?> thread(@Valid @RequestBody TeamDTO.Query query) { return team.thread(query); }

    @PostMapping("/opening/team/write")
    @PreAuthorize("@permission.has('application:board')")
    @Operation(summary="评论、关注、派单或授权协作")
    public ApiResponse<?> write(@Valid @RequestBody TeamDTO.Write input) { return team.write(input); }

    @PostMapping("/opening/team/close")
    @PreAuthorize("@permission.has('application:board')")
    @Operation(summary="完成派单、取消关注或撤销协作")
    public ApiResponse<?> close(@Valid @RequestBody TeamDTO.Close input) { return team.close(input); }

    @PostMapping("/opening/team/handoff")
    @PreAuthorize("@permission.has('opening:reassign')")
    @Operation(summary="按原责任和版本逐项预览或交接职位")
    public ApiResponse<?> handoff(@Valid @RequestBody TeamDTO.Batch input) { return team.handoff(input); }
}
