package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.notification.NotificationListResponse;
import com.chp.chpers.mapper.NotificationMapper;
import com.chp.chpers.mapper.PaginatedResponseMapper;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.NotificationRecipientRepository;
import com.chp.chpers.repository.NotificationRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.NotificationService;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository notificationRecipientRepository;
    private final UserRepository userRepository;
    private final NotificationMapper notificationMapper;
    private final PaginatedResponseMapper paginatedResponseMapper;

    @Override
    @Transactional
    public PaginatedResponse<NotificationListResponse> getNotifications(Integer page, Integer size, String sortBy, String sortDir, Integer type, Boolean unread) {
        Pageable pageable = PageRequest.of(page, size);
        Long id = CommonUtils.getCurrentUserId();
        if (id == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED);
        }

        Page<NotificationListResponse> notificationResponses = notificationRepository.findAllByUserIdAndFilter(id, type, unread, pageable);

        List<NotificationListResponse> notificationListResponses = notificationResponses.getContent();

        List<Long> notificationIds = notificationListResponses.stream()
                .map(NotificationListResponse::getId)
                .collect(Collectors.toList());

        if (!notificationIds.isEmpty()) {
            LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
            notificationRecipientRepository.markNotificationsAsReadByIds(id, notificationIds, now);
        }

        return paginatedResponseMapper.toPaginatedResponse(
                new PageImpl<>(notificationListResponses, pageable, notificationResponses.getTotalElements())
        );
    }



    @Override
    @Transactional(readOnly = true)
    public Long getUnreadCount() {
        Long userId = CommonUtils.getCurrentUserId();
        if (userId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED);
        }
        return notificationRecipientRepository.countUnreadNotifications(userId);
    }

    @Override
    @Transactional
    public void markAllAsRead() {
        Long userId = CommonUtils.getCurrentUserId();
        if (userId == null) {
            throw new APIException(ErrorEnum.UNAUTHORIZED);
        }
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        notificationRecipientRepository.markAllNotificationsAsRead(userId, now);
    }
}
