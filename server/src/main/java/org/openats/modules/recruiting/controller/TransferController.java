package org.openats.modules.recruiting.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.response.ApiResponse;
import org.openats.modules.audit.api.AuditedAction;
import org.openats.modules.recruiting.dto.TransferDTO;
import org.openats.modules.recruiting.service.TransferService;
import org.openats.modules.recruiting.vo.TransferVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@AuditedAction
public class TransferController {
    private final TransferService service;

    @PostMapping("/recruiting/transfer/list")
    @PreAuthorize("@permission.has('recruiting:transfer')")
    @Operation(summary="查询企业迁出批次")
    public ApiResponse<List<TransferVO>> list(@RequestBody @Valid TransferDTO input) {
        return service.list(input);
    }

    @PostMapping("/recruiting/transfer/request")
    @PreAuthorize("@permission.has('recruiting:transfer')")
    @Operation(summary="申请企业迁出")
    public ApiResponse<TransferVO> request(@RequestBody @Valid TransferDTO.Create input) {
        return service.request(input);
    }

    @PostMapping("/recruiting/transfer/acknowledge")
    @PreAuthorize("@permission.has('recruiting:transfer')")
    @Operation(summary="按接收方回执确认企业迁出")
    public ApiResponse<Boolean> acknowledge(@RequestBody @Valid TransferDTO.Receipt input) {
        return service.acknowledge(input);
    }

    @PostMapping("/recruiting/transfer/download")
    @PreAuthorize("@permission.has('recruiting:transfer')")
    @Operation(summary="领取企业迁出包")
    public ApiResponse<Void> download(@RequestBody @Valid TransferDTO.Delivery input,HttpServletResponse response)
            throws java.io.IOException {
        byte[] data=service.download(input);
        if (data==null) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        response.setContentType("application/octet-stream");
        response.setHeader("Cache-Control","no-store");
        response.setHeader("Content-Disposition","attachment; filename=\""+input.packageId()+".oats\"");
        response.setContentLength(data.length);
        response.getOutputStream().write(data);
        return null;
    }
}
