package com.chp.chpers.dto.auth;

import jakarta.validation.constraints.NotEmpty;
import com.chp.chpers.common.validator.ValidPhoneNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.Length;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {
    @NotEmpty(message = "Số điện thoại không được để trống")
    @ValidPhoneNumber
    private String mobile;
    @NotEmpty(message = "Password không được để trống")
    @Length(min = 5, max = 50, message = "Password có độ dài khoảng 5 đến 50 ký tự")
    private String password;
}
