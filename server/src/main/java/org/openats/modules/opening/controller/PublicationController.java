package org.openats.modules.opening.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.response.ApiResponse;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.opening.dto.PublicationDTO;
import org.openats.modules.opening.service.PublicationService;
import org.openats.modules.opening.vo.PublicationVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "招聘官网")
@AuditedAction
@RequiredArgsConstructor
public class PublicationController {
    private static final String EDIT = "@permission.has('opening:reviseJD')";
    private final PublicationService service;

    @org.openats.common.annotation.NoNeedLogin
    @GetMapping("/careers/embed")
    @Operation(summary = "企业站只读职位列表")
    public org.springframework.http.ResponseEntity<String> embed(@RequestParam(defaultValue="zh-CN") String lang) {
        return service.embed("en".equals(lang));
    }

    @org.openats.common.annotation.NoNeedLogin
    @GetMapping("/careers/jobs")
    @Operation(summary = "浏览公开职位")
    public ApiResponse<List<PublicationVO>> jobs(@RequestParam(value = "id", required = false) Long id) {
        return ApiResponse.ok(service.visible(id));
    }

    @PreAuthorize(EDIT)
    @GetMapping("/opening/publication/{id}")
    @Operation(summary = "查询官网发布版本")
    public ApiResponse<PublicationVO> current(@PathVariable("id") Long id) {
        return service.current(id);
    }

    @PreAuthorize(EDIT)
    @PostMapping("/opening/publish")
    @Operation(summary = "发布招聘官网职位")
    public ApiResponse<Long> publish(@Valid @RequestBody PublicationDTO input) {
        return service.publish(input);
    }

    @PreAuthorize(EDIT)
    @PostMapping("/opening/withdrawPublication/{id}/{version}")
    @Operation(summary = "下架招聘官网职位")
    public ApiResponse<Void> withdraw(@PathVariable("id") Long id, @PathVariable("version") Long version) {
        return service.withdraw(id, version);
    }
}
