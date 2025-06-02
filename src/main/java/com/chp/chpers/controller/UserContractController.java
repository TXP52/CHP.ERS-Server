package com.chp.chpers.controller;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ContractsDTO;
import com.chp.chpers.service.ContractService;
import com.chp.chpers.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")      // tránh lặp “…/contracts/contracts”
@RequiredArgsConstructor
@Tag(name = "Quản lý hợp đồng", description = "API hợp đồng của nhân viên")
public class UserContractController {

    private final ContractService contractService;

    /* ---------- 1. Tạo hợp đồng ---------- */
    @PostMapping("/contracts")
    @Operation(summary = "Tạo hợp đồng mới cho user")
    public ResponseEntity<APIResponse<Void>> createContract(@Valid @RequestBody ContractsDTO.CreateContractRequest req) {
       contractService.create(req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo hợp đồng thành công");
        return ResponseEntity.ok(resp);
    }

    /* ---------- 2. Cập nhật hợp đồng ---------- */
    @PutMapping("/contracts")
    @Operation(summary = "Cập nhật hợp đồng")
    public ResponseEntity<APIResponse<Void>> updateContract(@Valid @RequestBody ContractsDTO.UpdateContractRequest req) {
        contractService.update(req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật hợp đồng thành công");
        return ResponseEntity.ok(resp);
    }

    /* ---------- 3. Vô hiệu hoá (soft delete) ---------- */
    @DeleteMapping("/contracts/{contractId}")
    @Operation(summary = "Vô hiệu hoá hợp đồng")
    public ResponseEntity<APIResponse<Void>> disableContract(
            @PathVariable Integer contractId) {

        contractService.disable(contractId);

        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Vô hiệu hoá hợp đồng thành công");
        return ResponseEntity.ok(resp);
    }

    /* ---------- 4. Chi tiết ---------- */
    @GetMapping("/contracts/{contractId}")
    @Operation(summary = "Chi tiết hợp đồng")
    public ResponseEntity<APIResponse<ContractsDTO.ContractDetail>> getContractDetail(
            @PathVariable Integer contractId) {

        ContractsDTO.ContractDetail detail = contractService.getDetail(contractId);
        return APIResponse.build(detail);
    }

    /* ---------- 5. Danh sách hợp đồng theo user ---------- */
    @GetMapping("/{userId}/contracts")
    @Operation(summary = "Danh sách hợp đồng của user")
    public ResponseEntity<APIResponse<ContractsDTO.ContractListResponse>> listContracts(
            @PathVariable Integer userId) {

        ContractsDTO.ContractListResponse list = contractService.listByUser(userId);
        return APIResponse.build(list);
    }
}


