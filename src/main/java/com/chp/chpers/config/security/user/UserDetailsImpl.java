package com.chp.chpers.config.security.user;

import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.entity.UserEntity;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@Setter
@Builder
public class UserDetailsImpl implements UserDetails {

    private Integer id;
    private String username;
    private String email;
    private String password;
    private UserStatusEnum status;
    private Collection<? extends GrantedAuthority> authorities;

    // Constructor cho builder pattern
    public UserDetailsImpl(Integer id, String username, String email, String password, 
                          UserStatusEnum status, Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.status = status;
        this.authorities = authorities;
    }

    // Default constructor cho builder
    public UserDetailsImpl() {}

    public static UserDetailsImpl build(UserEntity user) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        
        // Load roles với prefix ROLE_
        user.getRoles().forEach(role -> {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
            
            // Load permissions từ roles
            role.getPermissions().forEach(permission -> 
                authorities.add(new SimpleGrantedAuthority(permission.getName()))
            );
        });
        
        // Load direct permissions (chỉ những permission chưa hết hạn)
        user.getUserPermissions().stream()
                .filter(userPerm -> userPerm.getExpiresAt() == null || 
                                   userPerm.getExpiresAt().isAfter(LocalDateTime.now()))
                .forEach(userPerm -> 
                    authorities.add(new SimpleGrantedAuthority(userPerm.getPermission().getName()))
                );
        
        // Loại bỏ duplicate authorities
        List<GrantedAuthority> uniqueAuthorities = authorities.stream()
                .distinct()
                .collect(Collectors.toList());
        
        return UserDetailsImpl.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .password(user.getPassword())
                .status(user.getStatus())
                .authorities(uniqueAuthorities)
                .build();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return UserStatusEnum.ACTIVE.equals(status);
    }

    public Integer getId() {
        return id;
    }
}