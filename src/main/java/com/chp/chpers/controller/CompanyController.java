package com.chp.chpers.controller;

import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.dto.CompanyDTO;
import com.chp.chpers.service.CompanyService;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/companies")
@RequiredArgsConstructor
@Tag(name = "Quản lý công ty", description = "API CRUD cho công ty")
public class CompanyController {

    private final CompanyService companyService;

    /*---------- 1. Tạo công ty (no id in body) ----------*/
    @PostMapping
    @Operation(summary = "Tạo mới công ty")
    public ResponseEntity<APIResponse<Integer>> createCompany(
            @Valid @RequestBody CompanyDTO.CreateCompanyRequest req) {

        Integer id = companyService.createCompany(req);
        APIResponse<Integer> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Tạo công ty thành công");
        resp.setData(id);
        return ResponseEntity.ok(resp);
    }

    /*---------- 2. Cập nhật công ty (id from path) ----------*/
    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật công ty")
    public ResponseEntity<APIResponse<Void>> updateCompany(
            @PathVariable Integer id,
            @Valid @RequestBody CompanyDTO.UpdateCompanyRequest req) {

        companyService.updateCompany(id, req);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Cập nhật công ty thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 3. Vô hiệu hoá công ty ----------*/
    @DeleteMapping("/{id}")
    @Operation(summary = "Vô hiệu hoá công ty (soft delete)")
    public ResponseEntity<APIResponse<Void>> disableCompany(@PathVariable Integer id) {
        companyService.disableCompany(id);
        APIResponse<Void> resp = new APIResponse<>();
        resp.setSuccess(true);
        resp.setMessage("Vô hiệu hoá công ty thành công");
        return ResponseEntity.ok(resp);
    }

    /*---------- 4. Chi tiết công ty ----------*/
    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết công ty")
    public ResponseEntity<APIResponse<CompanyDTO.CompanyDetail>> getCompanyDetail(@PathVariable Integer id) {
        CompanyDTO.CompanyDetail detail = companyService.getCompanyDetail(id);
        return APIResponse.build(detail);
    }

    /*---------- 5. Danh sách công ty ----------*/
    @GetMapping
    @Operation(summary = "Danh sách công ty chưa xóa")
    public ResponseEntity<APIResponse<CompanyDTO.ListCompanyResponse>> listCompanies() {
        CompanyDTO.ListCompanyResponse list = companyService.listCompanies();
        return APIResponse.build(list);
    }


}
