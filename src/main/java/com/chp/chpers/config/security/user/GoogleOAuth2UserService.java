package com.chp.chpers.config.security.user;

import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GoogleOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final UserRepository userRepo;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest req) throws OAuth2AuthenticationException {
        OAuth2User oauthUser = new DefaultOAuth2UserService().loadUser(req);

        String email = oauthUser.getAttribute("email");
        String googleId = oauthUser.getName();                // sub
        String avatar = oauthUser.getAttribute("picture");

        // Nếu user chưa tồn tại → tạo “tạm”
        UserEntity user = userRepo.findByEmail(email).orElseGet(() -> {
            UserEntity u = new UserEntity();
            u.setEmail(email);
            u.setGoogleId(googleId);
            u.setAvatarUrl(avatar);
            u.setStatus(UserStatusEnum.INACTIVE);
            u.setCreatedAt(LocalDateTime.now());
            u.setIsDeleted(false);
            return userRepo.save(u);
        });

        // map role DB → GrantedAuthority
        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r.getName()))
                .toList();

        return new DefaultOAuth2User(authorities, oauthUser.getAttributes(), "sub");
    }
}

