package com.chp.chpers.service;

import com.chp.chpers.dto.user.*;
import com.chp.chpers.entity.UserEntity;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface UserService {
    List<UserEntity> test();
    //register
    UserEntity register(UserEntity userEntity);

    UserDetailResponse getUserDetail();

}
