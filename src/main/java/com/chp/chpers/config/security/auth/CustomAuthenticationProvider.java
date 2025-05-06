package com.chp.chpers.config.security.auth;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.common.constant.UserTypeEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.CredentialPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class CustomAuthenticationProvider implements AuthenticationProvider {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {
        final String username = (String) authentication.getPrincipal();
        final String password = (String) authentication.getCredentials();

        System.out.println("account: " + username + " password: " + password);

        final UserEntity user = userRepository.findOneByUsername(username)
                .orElseThrow(() -> new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                        "Không tìm thấy thông tin người dùng"));
        System.out.println("user: " + user);

//        if(!UserTypeEnum.USER.getType().equals(user.getUserType())) {
//            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
//                    "Tài khoản không có quyền truy cập hệ thống admin");
//        }

        if (StringUtils.isBlank(password) || StringUtils.isBlank(user.getPassword())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Sai mật khẩu");
        }

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Sai mật khẩu");
        }

        if (Boolean.FALSE.equals(user.getIsDeleted())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Người dùng đang bị khóa");
        }

        final CredentialPayload payload = CredentialPayload.builder()
                .userId(Long.valueOf(user.getId()))
                .username(user.getUsername())
                .build();

        List<SimpleGrantedAuthority> roles = List.of(new SimpleGrantedAuthority("ROLE_USER"));

        return new UsernamePasswordAuthenticationToken(username, payload, roles);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return authentication.equals(UsernamePasswordAuthenticationToken.class);
    }

}
