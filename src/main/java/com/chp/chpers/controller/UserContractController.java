package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.ContractsDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.ContractService;
import com.fasterxml.jackson.databind.ObjectMapper; // Thêm import
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType; // Thêm import
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile; // Thêm import

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Quản lý hợp đồng", description = "API hợp đồng của nhân viên")
public class UserContractController {

    private final ContractService contractService;
    private final ObjectMapper objectMapper;

    /* ---------- 1. Tạo hợp đồng ---------- */
    @PostMapping(value = "/contracts", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Tạo hợp đồng mới cho user (kèm file upload)")
    public ResponseEntity<APIResponse<Void>> createContract(
            @RequestPart("data") String contractDtoString,
            @RequestPart(value = "file", required = false) MultipartFile file
    ) {
        try {
            ContractsDTO.CreateContractRequest req = objectMapper.readValue(contractDtoString, ContractsDTO.CreateContractRequest.class);
            contractService.create(req, file);
            APIResponse<Void> resp = new APIResponse<>();
            resp.setSuccess(true);
            resp.setMessage("Tạo hợp đồng thành công. File sẽ được tải lên trong nền.");
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            throw new APIException("Dữ liệu JSON không hợp lệ: " + e.getMessage());
        }
    }

    /* ---------- 2. Cập nhật hợp đồng ---------- */
    @PutMapping(value = "/contracts", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Cập nhật hợp đồng (kèm file upload)")
    public ResponseEntity<APIResponse<Void>> updateContract(
            @RequestPart("data") String contractDtoString,
            @RequestPart(value = "file", required = false) MultipartFile file
    ) {
        try {
            ContractsDTO.UpdateContractRequest req = objectMapper.readValue(contractDtoString, ContractsDTO.UpdateContractRequest.class);
            contractService.update(req, file); // Thay đổi
            APIResponse<Void> resp = new APIResponse<>();
            resp.setSuccess(true);
            resp.setMessage("Cập nhật hợp đồng thành công.");
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            throw new APIException("Dữ liệu JSON không hợp lệ: " + e.getMessage());
        }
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

    @GetMapping("/{userId}/contracts/search")
    @Operation(summary = "Danh sách hợp đồng của user (có tìm kiếm, phân trang)")
    public ResponseEntity<APIResponse<PaginatedResponse<ContractsDTO.ContractListItem>>> listContracts(
            @PathVariable Integer userId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "effectiveDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        PaginatedResponse<ContractsDTO.ContractListItem> list = contractService.listByUser(userId, search, page, size, sortBy, sortDir);
        return APIResponse.build(list);
    }
}