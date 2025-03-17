package com.chp.chpers.dto.user;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.chp.chpers.common.validator.ValidPhoneNumber;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;
import org.hibernate.validator.constraints.Length;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UserCreatedRequest {
    @NotEmpty(message = "Username không được rỗng")
    @Length(min = 5, max = 50, message = "Username có độ dài khoảng 5 đến 50 ký tự")
    private String username;
    @NotEmpty(message = "Password không được để trống")
    @Length(min = 5, max = 50, message = "Password có độ dài khoảng 5 đến 50 ký tự")
    private String password;
    @NotEmpty(message = "Email không được để trống")
    @Email(message = "Email không hợp lệ")
    private String email;
    @NotEmpty(message = "Số điện thoại không được để trống")
    @ValidPhoneNumber
    private String mobile;
    private List<String> roles;
}
