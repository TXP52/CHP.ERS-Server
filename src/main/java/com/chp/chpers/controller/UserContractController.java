package com.chp.chpers.controller;

import com.chp.chpers.common.constant.ContractTypeEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.security.authz.annotations.resources.UserContractPermissions; // Import mới
import com.chp.chpers.dto.ContractsDTO;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.service.ContractService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/users") // Giữ nguyên base path để nhất quán
@RequiredArgsConstructor
@Tag(name = "Quản lý Hợp đồng Nhân viên", description = "APIs cho hợp đồng của nhân viên")
public class UserContractController {

    private final ContractService contractService;
    private final ObjectMapper objectMapper;

    @PostMapping(value = "/contracts", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Tạo hợp đồng mới cho nhân viên (kèm file upload)")
    @UserContractPermissions.CanCreate
    public ResponseEntity<APIResponse<Void>> createContract(
            @RequestPart("data") String contractDtoString,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        try {
            ContractsDTO.CreateContractRequest req = objectMapper.readValue(contractDtoString, ContractsDTO.CreateContractRequest.class);
            contractService.create(req, file);
            return APIResponse.build(null, "Tạo hợp đồng thành công. File sẽ được tải lên trong nền.");
        } catch (Exception e) {
            throw new APIException("Dữ liệu JSON không hợp lệ: " + e.getMessage());
        }
    }

    @PutMapping(value = "/contracts", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    @Operation(summary = "Cập nhật hợp đồng của nhân viên (kèm file upload)")
    @UserContractPermissions.CanUpdate
    public ResponseEntity<APIResponse<Void>> updateContract(
            @RequestPart("data") String contractDtoString,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        try {
            ContractsDTO.UpdateContractRequest req = objectMapper.readValue(contractDtoString, ContractsDTO.UpdateContractRequest.class);
            contractService.update(req, file);
            return APIResponse.build(null, "Cập nhật hợp đồng thành công.");
        } catch (Exception e) {
            throw new APIException("Dữ liệu JSON không hợp lệ: " + e.getMessage());
        }
    }

    @DeleteMapping("/contracts/{contractId}")
    @Operation(summary = "Vô hiệu hoá hợp đồng của nhân viên")
    @UserContractPermissions.CanDelete
    public ResponseEntity<APIResponse<Void>> disableContract(@PathVariable Integer contractId) {
        contractService.disable(contractId);
        return APIResponse.build(null, "Vô hiệu hoá hợp đồng thành công.");
    }

    @GetMapping("/contracts/{contractId}")
    @Operation(summary = "Lấy chi tiết hợp đồng của nhân viên")
    @UserContractPermissions.CanRead
    public ResponseEntity<APIResponse<ContractsDTO.ContractDetail>> getContractDetail(
            @PathVariable Integer contractId) {
        ContractsDTO.ContractDetail detail = contractService.getDetail(contractId);
        return APIResponse.build(detail);
    }

    @GetMapping("/{userId}/contracts")
    @Operation(summary = "Lấy danh sách hợp đồng của một nhân viên (không phân trang)")
    @UserContractPermissions.CanRead
    public ResponseEntity<APIResponse<ContractsDTO.ContractListResponse>> listContracts(
            @PathVariable Integer userId) {
        ContractsDTO.ContractListResponse list = contractService.listByUser(userId);
        return APIResponse.build(list);
    }

    @GetMapping("/{userId}/contracts/search")
    @Operation(summary = "Lấy danh sách hợp đồng của một nhân viên (có tìm kiếm, phân trang)")
    @UserContractPermissions.CanRead
    public ResponseEntity<APIResponse<PaginatedResponse<ContractsDTO.ContractListItem>>> searchContracts(
            @PathVariable Integer userId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "effectiveDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PaginatedResponse<ContractsDTO.ContractListItem> list = contractService.listByUser(userId, search, page, size, sortBy, sortDir);
        return APIResponse.build(list);
    }

    @GetMapping("/contracts/search")
    @Operation(summary = "Tìm kiếm và lọc danh sách hợp đồng toàn bộ công ty")
    @UserContractPermissions.CanRead
    public ResponseEntity<APIResponse<PaginatedResponse<ContractsDTO.ContractManagementListItem>>> searchAllContracts(
            @RequestParam(required = false) Integer userId,
            @RequestParam(required = false) Integer companyId,
            @RequestParam(required = false) ContractTypeEnum contractType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "effectiveDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        PaginatedResponse<ContractsDTO.ContractManagementListItem> result = contractService.searchAllContracts(
                userId, companyId, contractType, status, searchTerm, page, size, sortBy, sortDir
        );
        return APIResponse.build(result);
    }

    @GetMapping("/me/contracts/search")
    @Operation(summary = "Lấy danh sách hợp đồng của người dùng hiện tại (có tìm kiếm, phân trang, dùng token)")
    public ResponseEntity<APIResponse<PaginatedResponse<ContractsDTO.ContractListItem>>> searchMyContracts(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "effectiveDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        PaginatedResponse<ContractsDTO.ContractListItem> list = contractService.listByUser(currentUserId, search, page, size, sortBy, sortDir);
        return APIResponse.build(list);
    }
}