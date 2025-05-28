package com.chp.chpers.config.security.auth;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserEntityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@RequiredArgsConstructor
public class CustomAuthenticationProvider implements AuthenticationProvider {

    private final UserEntityRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {

        String username = authentication.getName();
        String rawPwd   = authentication.getCredentials().toString();

        UserEntity user = userRepo.findOneByUsername(username)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.INVALID_INPUT_COMMON,
                        "Không tìm thấy người dùng"));

        if (Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Tài khoản bị khóa");
        }
        if (!passwordEncoder.matches(rawPwd, user.getPassword())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Mật khẩu không chính xác");
        }
        if (UserStatusEnum.INACTIVE.equals(user.getStatus())) {
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON,
                    "Tài khoản chưa được kích hoạt");
        }

        // Build UserDetailsImpl with id & roles
        var authorities = user.getRoles().stream()
                .map(r -> new org.springframework.security.core.authority.SimpleGrantedAuthority(r.getName()))
                .toList();

        UserDetailsImpl userDetails = UserDetailsImpl.builder()
                .id(user.getId())
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .build();

        return new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities()
        );
    }

    @Override
    public boolean supports(Class<?> auth) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(auth);
    }
}
