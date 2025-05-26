package com.chp.chpers.config.security.user;

import com.chp.chpers.common.constant.StatusConstant;
import com.chp.chpers.common.constant.UserStatusEnum;
import com.chp.chpers.entity.UserEntity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Getter
@Setter
public class UserDetailsImpl implements UserDetails {

    private String username;
    private String email;
    private String password;
    private Integer status;
    private Collection<? extends GrantedAuthority> authorities;

    public UserDetailsImpl(String username, String email, String password, Integer status,
                           Collection<? extends GrantedAuthority> authorities) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.authorities = authorities;
        this.status = status;
    }

    public UserDetailsImpl(String username, String email, UserStatusEnum status, List<GrantedAuthority> authorities) {
    }

    public static UserDetailsImpl build(UserEntity user) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        authorities.add(new SimpleGrantedAuthority("USER"));

        return new UserDetailsImpl(
                user.getUsername(),
                user.getEmail(),
                user.getStatus(),
                authorities
        );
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
        return StatusConstant.ACTIVE.equals(status);
    }
}
