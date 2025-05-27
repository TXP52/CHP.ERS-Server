package com.chp.chpers.config.security.auth;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.model.CredentialPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private final UserEntityRepository userEntityRepository;
    private final PasswordEncoder passwordEncoder;


    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {
        final String username = (String) authentication.getPrincipal();
        final String password = (String) authentication.getCredentials();

        System.out.println("account: " + username + " password: " + password);

        final UserEntity user = userEntityRepository.findOneByUsername(username)
                .orElseThrow(() -> new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                        "Không tìm thấy thông tin người dùng"));
        System.out.println("user: " + user);


        if (Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Người dùng đang bị khóa");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Mật khẩu không chính xác");
        }
        if (UserStatusEnum.INACTIVE.equals(user.getStatus())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Tài khoản chưa được kích hoạt");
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
