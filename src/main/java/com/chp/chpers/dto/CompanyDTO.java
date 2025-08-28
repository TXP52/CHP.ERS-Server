package com.chp.chpers.dto;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.time.LocalDate;
import java.util.List;

public class CompanyDTO {

    /*---------- Create Request (bỏ id) ----------*/
    public record CreateCompanyRequest(
            @NotNull(message = "DirectorId không được để trống")
            Integer directorId,

            @NotBlank(message = "Tên công ty không được để trống")
            @Size(max = 255, message = "Tên công ty không được vượt quá 255 ký tự")
            String name,

            @NotBlank(message = "Mã số thuế không được để trống")
            @Size(max = 255, message = "Mã thuế công ty không được vượt quá 255 ký tự")
            String taxCode,

            @NotBlank(message = "Địa chỉ không được để trống")
            @Size(max = 255, message = "Địa chỉ công ty không được vượt quá 255 ký tự")
            String address,

            @Pattern(regexp = "^[0-9\\-\\+]{7,15}$", message = "Số điện thoại không hợp lệ")
            String phone,

            @Email(message = "Email không hợp lệ")
            String email,

            String logo,

            @NotBlank(message = "Tên người đại diện không được để trống")
            String representativeName,

            @NotNull(message = "Ngày thành lập không được để trống")
            LocalDate establishedDate,

            @NotBlank(message = "Ngành nghề không được để trống")
            String industry,

            @URL(message = "Website không hợp lệ")
            String website
    ) {}

    public record CreateCompanyPayload(
            Integer directorId,
            String name,
            String taxCode,
            String address,
            String phone,
            String email,
            String logo,
            String representativeName,
            LocalDate establishedDate,
            String industry,
            String website,
            UsersDTO.UserSearchItemDTO director
    ) {}


    /*---------- Update Request (bỏ id) ----------*/
    public record UpdateCompanyRequest(
            @NotNull(message = "DirectorId không được để trống")
            Integer directorId,

            @NotBlank(message = "Tên công ty không được để trống")
            String name,

            @NotBlank(message = "Mã số thuế không được để trống")
            String taxCode,

            @NotBlank(message = "Địa chỉ không được để trống")
            String address,

            @Pattern(regexp = "^[0-9\\-\\+]{7,15}$", message = "Số điện thoại không hợp lệ")
            String phone,

            @Email(message = "Email không hợp lệ")
            String email,

            String logo,

            @NotBlank(message = "Tên người đại diện không được để trống")
            String representativeName,

            @NotNull(message = "Ngày thành lập không được để trống")
            LocalDate establishedDate,

            @NotBlank(message = "Ngành nghề không được để trống")
            String industry,

            @URL(message = "Website không hợp lệ")
            String website
    ) {}


    /*---------- Detail Response ----------*/
    public record CompanyDetail(
            Integer id,
            UsersDTO.UserSearchItemDTO director,
            String name,
            String taxCode,
            String address,
            String phone,
            String email,
            String logo,
            String representativeName,
            LocalDate establishedDate,
            String industry,
            String website
    ) {}


    /*---------- List Item ----------*/
    public record ListCompanyItem(
            Integer id,
            String name,
            String taxCode,
            String industry,
            String logo

    ) {}


    /*---------- List Response ----------*/
    public record ListCompanyResponse(
            List<ListCompanyItem> companies
    ) {}
}