package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.StatusEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.user.*;
import com.chp.chpers.entity.UserCardEntity;
import com.chp.chpers.entity.UserDetailEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.UserDetailRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.repository.OrganizationRepository;
import com.chp.chpers.service.UserService;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserDetailRepository userDetailRepository;

    private final OrganizationRepository organizationRepository;



    @Override
    public List<UserEntity> test() {
        return userRepository.findAll();
    }

    @Override
    public UserEntity register(UserEntity userEntity) {

        userEntity.setPassword(passwordEncoder.encode(userEntity.getPassword()));
        userEntity.setCreatedAt(LocalDateTime.now());
        userEntity.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(userEntity);
    }

    @Override
    public UserDetailResponse getUserDetail() {
        Long userId = CommonUtils.getCurrentUserId();
        if (userId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED);
        }

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.NOT_FOUND_COMMON,
                        "Không tìm thấy thông tin người dùng"));

        // Get user detail if exists, otherwise return null
        UserDetailEntity userDetail = userDetailRepository.findByUserId(userId)
                .orElse(null);

        return UserDetailResponse.builder()
                .mobile(user.getMobile())
                .email(user.getEmail() != null ? user.getEmail() : null)
                // Check if userDetail exists before getting its fields
                .jobName(userDetail != null ? userDetail.getJobName() : null)
                .studentId(userDetail != null ? userDetail.getStudentId() : null)
                .militaryId(userDetail != null ? userDetail.getMilitaryId() : null)
                .addressContact(userDetail != null ? userDetail.getAddressContact() : null)
                .timeDonation(userDetail != null ? userDetail.getTimeDonation() : null)
                .bloodGroup(userDetail != null ? userDetail.getBloodGroup() : null)
                .build();
    }




}