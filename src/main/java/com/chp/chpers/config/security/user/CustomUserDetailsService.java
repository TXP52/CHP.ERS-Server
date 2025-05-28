package com.chp.chpers.config.security.user;

import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserEntityRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Slf4j
@RequiredArgsConstructor
@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final UserEntityRepository userEntityRepository;

    @Transactional
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        try {
            log.debug("Loading user by username: {}", username);
            
            UserEntity user = userEntityRepository.findByUsernameWithRolesAndPermissions(username)
                    .orElseThrow(() -> new UsernameNotFoundException("User Not Found with username: " + username));
            
            log.debug("User found: {} with {} roles and {} direct permissions", 
                    username, 
                    user.getRoles() != null ? user.getRoles().size() : 0,
                    user.getUserPermissions() != null ? user.getUserPermissions().size() : 0);
            
            UserDetailsImpl userDetails = UserDetailsImpl.build(user);
            
            log.debug("UserDetails created with {} authorities", userDetails.getAuthorities().size());
            
            return userDetails;
            
        } catch (Exception e) {
            log.error("Error loading user by username: {}", username, e);
            throw new UsernameNotFoundException("Error loading user: " + username, e);
        }
    }
}