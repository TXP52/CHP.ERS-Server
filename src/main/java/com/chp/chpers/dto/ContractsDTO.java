package com.chp.chpers.dto;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ContractsDTO {

    /* --- Dùng khi tạo hợp đồng mới --- */
    public record CreateContractRequest(
            @NotNull(message = "CompanyId không được để trống")
            Integer companyId,

            @NotNull(message = "UserId không được để trống")
            Integer userId,

            @NotBlank(message = "Số hợp đồng không được để trống")
            String contractNo,

            @NotNull(message = "Loại hợp đồng không được để trống")
            Byte contractType,

            @FutureOrPresent(message = "Ngày hiệu lực phải ≥ hiện tại")
            LocalDate effectiveDate,

            @Future(message = "Ngày hết hạn phải > hiện tại")
            LocalDate expiryDate,

            LocalDate signDate,

            @URL(message = "URL file không hợp lệ")
            String fileUrl
    ) {}

    /* --- Dùng khi update hợp đồng --- */
    public record UpdateContractRequest(
            @NotNull(message = "ContractId không được để trống")
            Integer contractId,

            @NotNull(message = "CompanyId không được để trống")
            Integer companyId,

            @NotBlank(message = "Số hợp đồng không được để trống")
            String contractNo,

            @NotNull(message = "Loại hợp đồng không được để trống")
            Byte contractType,

            @FutureOrPresent(message = "Ngày hiệu lực phải ≥ hiện tại")
            LocalDate effectiveDate,

            @Future(message = "Ngày hết hạn phải > hiện tại")
            LocalDate expiryDate,

            LocalDate signDate,

            @URL(message = "URL file không hợp lệ")
            String fileUrl
    ) {}

    /* --- DTO trả về cho /detail --- */
    public record ContractDetail(
            Integer contractId,
            String contractNo,
            Byte contractType,
            LocalDate effectiveDate,
            LocalDate expiryDate,
            LocalDate signDate,
            String fileUrl,
            String companyName,
            String userFullName
    ) {}

    /* --- DTO list (danh sách theo user) --- */
    public record ContractListItem(
            Integer contractId,
            String contractNo,
            Byte contractType,
            LocalDate effectiveDate,
            LocalDate expiryDate,
            String companyName
    ) {}

    /* --- Tổng hợp list có phân trang (nếu cần) --- */
    public record ContractListResponse(
            List<ContractListItem> contracts
    ){}
}
