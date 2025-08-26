package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.constant.TaskEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.dto.NotificationDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.EmailService;
import com.chp.chpers.service.EmailTemplateService;
import com.chp.chpers.service.NotificationService;
import com.chp.chpers.util.CommonUtils;
import com.chp.chpers.util.NotificationContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    // --- Dependencies ---
    private final NotificationRepository notificationRepo;
    private final NotificationUserStatusRepository userStatusRepo;
    private final UserReadBroadcastRepository userReadBroadcastRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final CompanyRepository companyRepo;
    private final ApprovalRequestRepository approvalRepo;
    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;
    private final NotificationTemplateRepository templateRepository;
    private final EmployeeContractRepository contractRepo;
    private final ProjectPermissionRepository projectPermissionRepo;
    private final PermissionRepository permissionRepo;



    /**
     * Xử lý ngữ cảnh đã được phân giải và gửi đi thông báo.
     * Phương thức này sẽ chạy bất đồng bộ.
     */
    @Override
    @Transactional
    @Async
    public void processAndSend(NotificationContext context, String eventType) {
        log.info("Processing event type: {} with resolved context.", eventType);
        try {
            List<NotificationTemplateEntity> templates = templateRepository.findByEventTypeAndIsActiveTrue(eventType);
            if (templates.isEmpty()) {
                log.warn("No active notification template found for event type: {}", eventType);
                return;
            }

            for (NotificationTemplateEntity template : templates) {
                Set<UserEntity> recipients = findRecipientsFromTemplate(template, context);
                if (recipients.isEmpty()) {
                    log.info("Event-driven notification for template '{}' has no recipients.", template.getEventType());
                    continue;
                }

                String title = resolvePlaceholders(template.getTitleTemplate(), context);
                String content = resolvePlaceholders(template.getContentTemplate(), context);
                String[] channels = template.getChannel().split(",");

                for (String channel : channels) {
                    String trimmedChannel = channel.trim();
                    if ("EMAIL".equalsIgnoreCase(trimmedChannel)) {
                        sendEmailNotification(title, content, recipients);
                    } else if ("IN_APP".equalsIgnoreCase(trimmedChannel)) {
                        // --- THAY ĐỔI QUAN TRỌNG: Lấy payload trực tiếp từ context ---
                        JsonNode navigationPayload = context.getNavigationPayload();
                        createInAppNotification(template, title, content, navigationPayload, recipients);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error processing event type {}: {}", eventType, e.getMessage(), e);
        }
    }

    @Override
    @Transactional
    public void createManualNotification(NotificationDTO.ManualCreateRequest request) {
        // Sử dụng hàm helper đã được cập nhật
        Set<UserEntity> recipients = findRecipientsForManualNotification(
                request.getUserIds(),
                request.getRoleIds(),
                request.getDepartmentIds(),
                request.getCompanyIds(),
                request.getProjectIds(),
                request.getSendToAll()
        );

        if (recipients.isEmpty()) {
            log.warn("Manual notification has no recipients. Aborting.");
            return;
        }

        NotificationEntity.NotificationEntityBuilder builder = NotificationEntity.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .url(request.getUrl())
                .navigationPayload(request.getNavigationPayload())
                .createdAt(LocalDateTime.now())
                .createdBy(CommonUtils.getCurrentUserName())
                .isDeleted(false);

        boolean isBroadcast = recipients.size() > 20;

        if (isBroadcast) {
            builder.notificationType("BROADCAST");
            notificationRepo.save(builder.build());
        } else {
            builder.notificationType("TARGETED");
            NotificationEntity notification = notificationRepo.save(builder.build());
            List<NotificationUserStatusEntity> statuses = recipients.stream().map(user ->
                    NotificationUserStatusEntity.builder()
                            .user(user)
                            .notification(notification)
                            .isRead(false)
                            .createdAt(LocalDateTime.now())
                            .build()
            ).collect(Collectors.toList());
            userStatusRepo.saveAll(statuses);
        }
    }

    @Override
    @Transactional
    public void updateNotification(Integer notificationId, NotificationDTO.UpdateNotificationRequest request) {
        NotificationEntity notification = notificationRepo.findById(notificationId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy thông báo với ID: " + notificationId));

        notification.setTitle(request.getTitle());
        notification.setContent(request.getContent());
        notification.setUrl(request.getUrl());
        notification.setNavigationPayload(request.getNavigationPayload());
        notification.setUpdatedAt(LocalDateTime.now());
        notification.setUpdatedBy(CommonUtils.getCurrentUserName());

        if (request.getUserIds() != null || request.getRoleIds() != null || request.getDepartmentIds() != null || request.getCompanyIds() != null || request.getProjectIds() != null || request.getSendToAll() != null) {
            log.info("Updating recipients for notification ID: {}", notificationId);

            Set<UserEntity> newRecipients = findRecipientsForManualNotification(
                    request.getUserIds(),
                    request.getRoleIds(),
                    request.getDepartmentIds(),
                    request.getCompanyIds(),
                    request.getProjectIds(),
                    request.getSendToAll()
            );

            if ("TARGETED".equals(notification.getNotificationType())) {
                userStatusRepo.deleteAllInBatch(userStatusRepo.findAllByNotification_Id(notificationId));
            }

            boolean isNewBroadcast = newRecipients.size() > 20;

            if (isNewBroadcast) {
                notification.setNotificationType("BROADCAST");
            } else {
                notification.setNotificationType("TARGETED");
                if (!newRecipients.isEmpty()) {
                    List<NotificationUserStatusEntity> statuses = newRecipients.stream().map(user ->
                            NotificationUserStatusEntity.builder()
                                    .user(user)
                                    .notification(notification)
                                    .isRead(false)
                                    .createdAt(LocalDateTime.now())
                                    .build()
                    ).collect(Collectors.toList());
                    userStatusRepo.saveAll(statuses);
                }
            }
        }

        notificationRepo.save(notification);
    }

    private Set<UserEntity> findRecipientsForManualNotification(List<Integer> userIds, List<Integer> roleIds, List<Integer> departmentIds, List<Integer> companyIds, List<Integer> projectIds, Boolean sendToAll) {
        Set<UserEntity> recipients = new HashSet<>();

        if (Boolean.TRUE.equals(sendToAll)) {
            recipients.addAll(userRepo.findAll());
            return recipients.stream().filter(u -> !Boolean.TRUE.equals(u.getIsDeleted())).collect(Collectors.toSet());
        }

        if (userIds != null && !userIds.isEmpty()) {
            recipients.addAll(userRepo.findAllById(userIds));
        }
        if (roleIds != null && !roleIds.isEmpty()) {
            recipients.addAll(userRepo.findByRoles_IdInAndIsDeletedFalse(new HashSet<>(roleIds)));
        }
        if (departmentIds != null && !departmentIds.isEmpty()) {
            recipients.addAll(userRepo.findAllByDepartment_IdInAndIsDeletedFalse(new HashSet<>(departmentIds)));
        }
        if (companyIds != null && !companyIds.isEmpty()) {
            recipients.addAll(userRepo.findByCompanyIds(new HashSet<>(companyIds)));
        }
        if (projectIds != null && !projectIds.isEmpty()) {
            recipients.addAll(userRepo.findByProjectIds(new HashSet<>(projectIds)));
        }

        return recipients.stream().filter(u -> !Boolean.TRUE.equals(u.getIsDeleted())).collect(Collectors.toSet());
    }


    @Override
    @Transactional
    public PaginatedResponse<NotificationDTO.NotificationItem> getNotificationsForUser(Integer userId, Boolean readStatus, Pageable pageable) {
        Page<Object[]> results = notificationRepo.findCombinedNotificationsForUser(userId, readStatus, pageable);
        List<Object[]> content = results.getContent();

        if (content.isEmpty()) {
            return new PaginatedResponse<>(Collections.emptyList(), results.getNumber(), results.getSize(), 0, 0);
        }

        List<NotificationDTO.NotificationItem> dtoList = content.stream()
                .map(this::mapObjectArrayToNotificationItem)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PaginatedResponse<>(dtoList, results.getNumber(), results.getSize(), results.getTotalElements(), results.getTotalPages());
    }

    /**
     * Phương thức bất đồng bộ để xử lý việc đánh dấu đã đọc trong nền.
     * @param userId ID người dùng hiện tại.
     * @param targetedIds Danh sách ID của bản ghi status (thông báo riêng).
     * @param broadcastIds Danh sách ID của bản ghi notification (thông báo chung).
     */
    @Async
    @Transactional
    public void markNotificationsAsReadAsync(Integer userId, List<Long> targetedIds, List<Integer> broadcastIds) {
        try {
            // Thực hiện cập nhật hàng loạt nếu có
            if (!targetedIds.isEmpty()) {
                userStatusRepo.markAsReadInBulk(userId, targetedIds);
                log.info("[Async] Marked {} targeted notifications as read for user {}", targetedIds.size(), userId);
            }
            if (!broadcastIds.isEmpty()) {
                List<UserReadBroadcastEntity> entitiesToSave = new ArrayList<>();
                LocalDateTime now = LocalDateTime.now();
                for (Integer notificationId : broadcastIds) {
                    UserReadBroadcastEntity.UserReadBroadcastId id = new UserReadBroadcastEntity.UserReadBroadcastId(userId, notificationId);
                    if (!userReadBroadcastRepo.existsById(id)) {
                        entitiesToSave.add(UserReadBroadcastEntity.builder()
                                .userId(userId)
                                .notificationId(notificationId)
                                .readAt(now)
                                .build());
                    }
                }
                if (!entitiesToSave.isEmpty()) {
                    userReadBroadcastRepo.saveAll(entitiesToSave);
                    log.info("[Async] Marked {} broadcast notifications as read for user {}", entitiesToSave.size(), userId);
                }
            }
        } catch (Exception e) {
            log.error("[Async] Error during async mark-as-read for user {}: {}", userId, e.getMessage(), e);
        }
    }

    @Override
    @Transactional
    public void markAsRead(Integer userId, Long id) {
        Optional<NotificationUserStatusEntity> statusOpt = userStatusRepo.findById(id);
        if (statusOpt.isPresent()) {
            NotificationUserStatusEntity status = statusOpt.get();
            if (!status.getUser().getId().equals(userId)) {
                throw new APIException(ErrorEnum.ACCESS_DENIED, "Không có quyền truy cập thông báo này.");
            }
            if (Boolean.TRUE.equals(status.getIsRead())) return;
            status.setIsRead(true);
            status.setReadAt(LocalDateTime.now());
            userStatusRepo.save(status);
        } else {
            Integer notiId = id.intValue();
            NotificationEntity broadcastNoti = notificationRepo.findById(notiId)
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Thông báo không tồn tại."));
            if (!"BROADCAST".equals(broadcastNoti.getNotificationType())) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Thông báo không hợp lệ.");
            }
            UserReadBroadcastEntity.UserReadBroadcastId readId = new UserReadBroadcastEntity.UserReadBroadcastId(userId, notiId);
            if (userReadBroadcastRepo.existsById(readId)) return;
            userReadBroadcastRepo.save(UserReadBroadcastEntity.builder().userId(userId).notificationId(notiId).readAt(LocalDateTime.now()).build());
        }
    }

    @Override
    @Transactional
    public void markAsReadBatch(Integer userId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }

        // 1. Truy vấn DB để tìm tất cả các ID thuộc về thông báo riêng (targeted) của user này
        List<NotificationUserStatusEntity> targetedStatuses = userStatusRepo.findByIdInAndUser_Id(ids, userId);
        List<Long> targetedIdsToMark = targetedStatuses.stream()
                .map(NotificationUserStatusEntity::getId)
                .collect(Collectors.toList());

        // 2. Xác định các ID còn lại là thông báo chung (broadcast)
        Set<Long> originalIdSet = new HashSet<>(ids);
        originalIdSet.removeAll(targetedIdsToMark); // Loại bỏ những ID đã xác định là targeted

        List<Integer> broadcastIdsToMark = originalIdSet.stream()
                .map(Long::intValue)
                .collect(Collectors.toList());

        // 3. Thực hiện cập nhật hàng loạt
        try {
            // Cập nhật thông báo riêng
            if (!targetedIdsToMark.isEmpty()) {
                userStatusRepo.markAsReadInBulk(userId, targetedIdsToMark);
                log.info("Marked {} targeted notifications as read for user {}", targetedIdsToMark.size(), userId);
            }

            // Cập nhật thông báo chung
            if (!broadcastIdsToMark.isEmpty()) {
                List<UserReadBroadcastEntity> entitiesToSave = new ArrayList<>();
                LocalDateTime now = LocalDateTime.now();

                // Lọc ra các broadcast notification thực sự tồn tại
                List<Integer> existingBroadcastIds = notificationRepo.findAllById(broadcastIdsToMark).stream()
                        .filter(n -> "BROADCAST".equals(n.getNotificationType()))
                        .map(NotificationEntity::getId)
                        .toList();

                for (Integer notificationId : existingBroadcastIds) {
                    UserReadBroadcastEntity.UserReadBroadcastId readId = new UserReadBroadcastEntity.UserReadBroadcastId(userId, notificationId);
                    if (!userReadBroadcastRepo.existsById(readId)) {
                        entitiesToSave.add(UserReadBroadcastEntity.builder()
                                .userId(userId)
                                .notificationId(notificationId)
                                .readAt(now)
                                .build());
                    }
                }
                if (!entitiesToSave.isEmpty()) {
                    userReadBroadcastRepo.saveAll(entitiesToSave);
                    log.info("Marked {} broadcast notifications as read for user {}", entitiesToSave.size(), userId);
                }
            }
        } catch (Exception e) {
            log.error("Error during batch mark-as-read for user {}: {}", userId, e.getMessage(), e);
            throw new APIException(ErrorEnum.INTERNAL_SERVER_ERROR, "Lỗi khi cập nhật trạng thái thông báo.");
        }
    }

    @Override
    @Transactional
    public void markAllAsRead(Integer userId) {
        // 1. Đánh dấu tất cả thông báo riêng (targeted) là đã đọc
        userStatusRepo.markAllAsReadForUser(userId);
        log.info("Marked all targeted notifications as read for user {}", userId);

        // 2. Xử lý các thông báo chung (broadcast)
        // Lấy danh sách ID của tất cả thông báo chung
        List<Integer> allBroadcastIds = notificationRepo.findAllBroadcastNotificationIds();
        if (allBroadcastIds.isEmpty()) {
            return; // Không có thông báo chung nào để xử lý
        }

        // Lấy danh sách ID thông báo chung mà user đã đọc
        Set<Integer> readBroadcastIds = userReadBroadcastRepo.findAllById(
                        allBroadcastIds.stream()
                                .map(id -> new UserReadBroadcastEntity.UserReadBroadcastId(userId, id))
                                .collect(Collectors.toList())
                ).stream()
                .map(UserReadBroadcastEntity::getNotificationId)
                .collect(Collectors.toSet());

        // Xác định các thông báo chung chưa đọc
        List<Integer> unreadBroadcastIds = allBroadcastIds.stream()
                .filter(id -> !readBroadcastIds.contains(id))
                .collect(Collectors.toList());

        // Tạo bản ghi đã đọc cho các thông báo chung chưa đọc
        if (!unreadBroadcastIds.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            List<UserReadBroadcastEntity> entitiesToSave = unreadBroadcastIds.stream()
                    .map(notificationId -> UserReadBroadcastEntity.builder()
                            .userId(userId)
                            .notificationId(notificationId)
                            .readAt(now)
                            .build())
                    .collect(Collectors.toList());
            userReadBroadcastRepo.saveAll(entitiesToSave);
            log.info("Marked {} broadcast notifications as read for user {}", entitiesToSave.size(), userId);
        }
    }

    @Override
    public long countUnreadNotifications(Integer userId) {
        long unreadTargeted = userStatusRepo.countByUser_IdAndIsReadFalse(userId);
        long totalBroadcast = notificationRepo.countTotalBroadcastNotifications();
        long readBroadcast = userReadBroadcastRepo.countByUserId(userId);
        return unreadTargeted + (totalBroadcast - readBroadcast);
    }



    // ================== HELPER METHODS (PRIVATE) ==================

    private void createInAppNotification(NotificationTemplateEntity template, String title, String content, JsonNode navigationPayload, Set<UserEntity> recipients) {
        boolean isBroadcast = "ALL_USERS".equalsIgnoreCase(template.getRecipientType());
        NotificationEntity.NotificationEntityBuilder builder = NotificationEntity.builder()
                .template(template).title(title).content(content).navigationPayload(navigationPayload)
                .createdAt(LocalDateTime.now()).createdBy("SYSTEM").isDeleted(false);

        if (isBroadcast) {
            builder.notificationType("BROADCAST");
            notificationRepo.save(builder.build());
        } else {
            builder.notificationType("TARGETED");
            NotificationEntity notification = notificationRepo.save(builder.build());
            List<NotificationUserStatusEntity> statuses = recipients.stream().map(user ->
                    NotificationUserStatusEntity.builder()
                            .user(user).notification(notification).isRead(false).createdAt(LocalDateTime.now()).build()
            ).collect(Collectors.toList());
            userStatusRepo.saveAll(statuses);
        }
    }

    private void sendEmailNotification(String subject, String htmlContent, Set<UserEntity> recipients) {
        String finalHtml = emailTemplateService.generateNotificationHtml(subject, htmlContent, null, null);
        for (UserEntity user : recipients) {
            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                emailService.sendEmail(user.getEmail(), subject, finalHtml);
            } else {
                log.warn("User {} (ID: {}) does not have an email address. Cannot send email notification.", user.getUsername(), user.getId());
            }
        }
    }


    private Set<UserEntity> findRecipientsFromTemplate(NotificationTemplateEntity template, NotificationContext context) {
        String recipientType = template.getRecipientType().toUpperCase();
        JsonNode criteria = template.getRecipientCriteria();
        switch (recipientType) {
            case "TARGET_USER":
                return context.getTargetUser() != null ? Set.of(context.getTargetUser()) : Collections.emptySet();
            case "ACTOR":
                return context.getActor() != null ? Set.of(context.getActor()) : Collections.emptySet();
            case "DEPARTMENT_MANAGER":
                if (context.getTargetUser() != null && context.getTargetUser().getDepartment() != null && context.getTargetUser().getDepartment().getDepartmentHead() != null) {
                    return Set.of(context.getTargetUser().getDepartment().getDepartmentHead());
                }
                return Collections.emptySet();
            case "SPECIFIC_ROLE":
                if (criteria != null && criteria.has("roles")) {
                    Set<String> roleNames = StreamSupport.stream(criteria.get("roles").spliterator(), false).map(JsonNode::asText).collect(Collectors.toSet());
                    return userRepo.findByRoles_NameInAndIsDeletedFalse(roleNames);
                }
                return Collections.emptySet();
            case "USERS_WITH_PERMISSION":
                if (criteria != null && criteria.has("resource") && criteria.has("operation")) {
                    String resource = criteria.get("resource").asText();
                    OpEnum operation = OpEnum.valueOf(criteria.get("operation").asText());
                    Set<RoleEntity> roles = permissionRepo.findRolesByPermission(resource, operation);
                    if (roles.isEmpty()) {
                        log.warn("No roles found with permission {}:{}", resource, operation);
                        return Collections.emptySet();
                    }
                    // Lấy tất cả user từ các vai trò đó
                    return roles.stream()
                            .flatMap(role -> role.getUsers().stream())
                            .filter(u -> !Boolean.TRUE.equals(u.getIsDeleted()))
                            .collect(Collectors.toSet());
                }
                return Collections.emptySet();
            case "ALL_USERS":
                return new HashSet<>(userRepo.findAll());

            case "APPROVERS":
                Object requestObj = context.getAdditionalData().get("request");
                if (requestObj instanceof ApprovalRequestEntity request) {
                    Set<UserEntity> recipients = new HashSet<>();

                    Set<RoleEntity> assigneeRoles = request.getAssigneeRoles();
                    if (assigneeRoles != null && !assigneeRoles.isEmpty()) {
                        Set<Integer> roleIds = assigneeRoles.stream()
                                .map(RoleEntity::getId)
                                .collect(Collectors.toSet());
                        if (!roleIds.isEmpty()) {
                            recipients.addAll(userRepo.findByRoles_IdInAndIsDeletedFalse(roleIds));
                        }
                    }

                    if (recipients.isEmpty() && request.getAssigneeId() != null) {
                        userRepo.findById(request.getAssigneeId()).ifPresent(recipients::add);
                    }

                    return recipients;
                }
                return Collections.emptySet();
            // <<< KẾT THÚC SỬA LỖI >>>

            case "ALL_USERS_IN_DEPARTMENT":
                Object deptObj = context.getAdditionalData().get("department");
                if (deptObj instanceof DepartmentEntity department) {
                    return userRepo.findAllByDepartment_IdInAndIsDeletedFalse(Set.of(department.getId()));
                }
                return Collections.emptySet();

            case "ALL_USERS_IN_COMPANY":
                Object compObj = context.getAdditionalData().get("company");
                if (compObj instanceof CompanyEntity company) {
                    return contractRepo.findByUser_IdAndIsDeletedFalse(null).stream()
                            .filter(c -> c.getCompany().getId().equals(company.getId()))
                            .filter(c -> c.getEffectiveDate() != null && !c.getEffectiveDate().isAfter(LocalDate.now()))
                            .filter(c -> c.getExpiryDate() == null || !c.getExpiryDate().isBefore(LocalDate.now()))
                            .map(c -> c.getUser())
                            .collect(Collectors.toSet());
                }
                return Collections.emptySet();
            case "ALL_PROJECT_MEMBERS":
                Object projectObj = context.getAdditionalData().get("project");
                if (projectObj instanceof ProjectEntity project) {
                    return projectPermissionRepo.findAllMembersByProjectId(project.getId()).stream()
                            .map(ProjectPermissionEntity::getUsers)
                            .collect(Collectors.toSet());
                }
                return Collections.emptySet();
            default:
                log.warn("Unsupported recipient type in template: {}", recipientType);
                return Collections.emptySet();
        }
    }

    // File: NotificationServiceImpl.java

    private String resolvePlaceholders(String templateString, NotificationContext context) {
        if (templateString == null) return "";
        Pattern pattern = Pattern.compile("\\{\\{([^}]+)\\}\\}");
        Matcher matcher = pattern.matcher(templateString);
        return matcher.replaceAll(matchResult -> {
            String placeholder = matchResult.group(1);
            String[] parts = placeholder.split("\\.");
            try {
                if ("actor".equals(parts[0]) && context.getActor() != null) {
                    return getProperty(context.getActor(), parts[1]);
                }
                if ("targetUser".equals(parts[0]) && context.getTargetUser() != null) {
                    return getProperty(context.getTargetUser(), parts[1]);
                }
                if (context.getAdditionalData().containsKey(parts[0])) {
                    Object data = context.getAdditionalData().get(parts[0]);
                    if (parts.length == 1) {
                        return data != null ? data.toString() : "";
                    } else {
                        return getProperty(data, parts[1]);
                    }
                }
            } catch (Exception e) {
                log.error("Could not resolve placeholder: {}", placeholder, e);
            }
            return matchResult.group(0);
        });
    }



    private String getProperty(Object obj, String propertyName) {
        if (obj == null) return "";
        try {
            if (obj instanceof UserEntity user) {
                if ("username".equals(propertyName)) return user.getUsername();
                if ("fullName".equals(propertyName)) return CommonUtil.generateFullName(user.getUserInfo());
                if ("email".equals(propertyName)) return user.getEmail();

            } else if (obj instanceof RoleEntity role) {
                if ("name".equals(propertyName)) return role.getName();
            } else if (obj instanceof CompanyEntity company) {
                if ("name".equals(propertyName)) return company.getName();
            } else if (obj instanceof ApprovalRequestEntity request) {
                if ("description".equals(propertyName)) return request.getDescription();
                if ("requesterUsername".equals(propertyName)) return request.getRequesterUsername();
            } else if (obj instanceof DepartmentEntity department) {
                if ("name".equals(propertyName)) return department.getName();
            }
            // === BỔ SUNG HỖ TRỢ CHO PROJECT VÀ TASK ===
            else if (obj instanceof ProjectEntity project) {
                if ("name".equals(propertyName)) return project.getName();
                if ("code".equals(propertyName)) return project.getCode();
                if ("type".equals(propertyName)) return project.getType();
            } else if (obj instanceof TaskEntity task) {
                if ("title".equals(propertyName)) return task.getTitle();
                if ("description".equals(propertyName)) return task.getDescription() != null ? task.getDescription() : "";
                if ("status".equals(propertyName)) return TaskEnum.Status.getDescriptionByCode(task.getStatus());
                if ("statusCode".equals(propertyName)) return task.getStatus() != null ? task.getStatus().toString() : "";
                if ("requestStatus".equals(propertyName)) return TaskEnum.RequestStatus.getDescriptionByCode(task.getRequestStatus());
                if ("requestStatusCode".equals(propertyName)) return task.getRequestStatus() != null ? task.getRequestStatus().toString() : "";
                if ("content".equals(propertyName)) return task.getContent() != null ? task.getContent() : "";
                if ("note".equals(propertyName)) return task.getNote() != null ? task.getNote() : "";
                if ("heading".equals(propertyName)) return task.getHeading() != null ? task.getHeading().toString() : "";
            }
            // === START: LOGIC MỚI ĐỂ SỬA LỖI ===
            else if (obj instanceof EmployeeContractEntity contract) {
                if ("contractNo".equals(propertyName)) return contract.getContractNo();
                if ("expiryDate".equals(propertyName) && contract.getExpiryDate() != null) return contract.getExpiryDate().toString();
                if ("company.name".equals(propertyName) && contract.getCompany() != null) return contract.getCompany().getName();
            } else if (obj instanceof PermissionEntity permission) {
                if ("name".equals(propertyName)) return permission.getName();
            } else if (obj instanceof CertificateEntity certificate) {
                if ("name".equals(propertyName)) return certificate.getName();
                if ("institution".equals(propertyName)) return certificate.getInstitution();
            } else if (obj instanceof UserSkillEntity userSkill) {
                if ("skill.name".equals(propertyName) && userSkill.getSkill() != null) return userSkill.getSkill().getName();
            }
            // === END: LOGIC MỚI ĐỂ SỬA LỖI ===
            return "";
        } catch (Exception e) {
            log.error("Error getting property '{}' from object of type {}", propertyName, obj.getClass().getSimpleName(), e);
            return "";
        }
    }


    private Set<UserEntity> findRecipientsFromCriteria(JsonNode criteria) {
        if (criteria == null || !criteria.has("type") || !criteria.has("ids")) {
            throw new APIException(ErrorEnum.INVALID_INPUT, "Recipient criteria không hợp lệ.");
        }
        String type = criteria.get("type").asText().toUpperCase();
        JsonNode idsNode = criteria.get("ids");
        if (idsNode == null || !idsNode.isArray() || idsNode.isEmpty()) return Collections.emptySet();
        Set<UserEntity> recipients = new HashSet<>();
        switch (type) {
            case "USER":
                recipients.addAll(userRepo.findAllById(StreamSupport.stream(idsNode.spliterator(), false).map(JsonNode::asInt).collect(Collectors.toList())));
                break;
            case "ROLE":
                recipients.addAll(userRepo.findByRoles_NameInAndIsDeletedFalse(StreamSupport.stream(idsNode.spliterator(), false).map(JsonNode::asText).collect(Collectors.toSet())));
                break;
            case "DEPARTMENT":
                recipients.addAll(userRepo.findAllByDepartment_IdInAndIsDeletedFalse(StreamSupport.stream(idsNode.spliterator(), false).map(JsonNode::asInt).collect(Collectors.toSet())));
                break;
            default:
                throw new APIException(ErrorEnum.INVALID_INPUT, "Loại người nhận không được hỗ trợ: " + type);
        }
        return recipients.stream().filter(u -> !Boolean.TRUE.equals(u.getIsDeleted())).collect(Collectors.toSet());
    }

    private NotificationDTO.NotificationItem mapObjectArrayToNotificationItem(Object[] row) {
        try {
            Integer notificationId = ((Number) row[0]).intValue();
            Number statusIdNumber = (Number) row[1];
            Long statusId = (statusIdNumber != null) ? statusIdNumber.longValue() : null;
            String title = (String) row[2];
            String content = (String) row[3];
            String url = (String) row[4];
            JsonNode navigationPayload = null;
            if (row[5] != null) {
                try {
                    navigationPayload = CommonUtils.MAPPER.readTree(row[5].toString());
                } catch (JsonProcessingException e) {
                    log.error("Failed to parse navigation_payload JSON for notificationId {}: {}", notificationId, row[5], e);
                }
            }
            LocalDateTime createdAt = ((Timestamp) row[6]).toLocalDateTime();
            boolean isRead = (Boolean) row[7]; // Lấy trạng thái isRead gốc từ DB
            Long interactiveId = (statusId != null) ? statusId : notificationId.longValue();

            return NotificationDTO.NotificationItem.builder()
                    .id(interactiveId)
                    .title(title)
                    .content(content)
                    .url(url)
                    .navigationPayload(navigationPayload)
                    .isRead(isRead) // Trả về trạng thái isRead gốc
                    .createdAt(createdAt)
                    .build();
        } catch (Exception e) {
            log.error("Error mapping native query result to NotificationItem. Row data: {}", Arrays.toString(row), e);
            return null;
        }
    }

    @Override
    @Transactional
    public void deleteNotificationForAdmin(Integer notificationId) {
        NotificationEntity notification = notificationRepo.findById(notificationId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy thông báo."));

        if (Boolean.TRUE.equals(notification.getIsDeleted())) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Thông báo đã bị xóa trước đó");
        }

        notification.setIsDeleted(true);
        notification.setUpdatedAt(LocalDateTime.now());
        notification.setUpdatedBy(CommonUtils.getCurrentUserName());
        notificationRepo.save(notification);
        log.info("Admin {} has soft-deleted notification with ID: {}", CommonUtils.getCurrentUserName(), notificationId);
    }

    @Override
    public PaginatedResponse<NotificationDTO.NotificationItem> searchAllNotifications(NotificationDTO.AdminNotificationFilterRequest filter) {
        // 1. Tạo Pageable
        Sort sort = Sort.by(Sort.Direction.fromString(filter.getSortDir()), filter.getSortBy());
        Pageable pageable = PageRequest.of(filter.getPage(), filter.getSize(), sort);

        // 2. Xây dựng Specification
        Specification<NotificationEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // <<< BẮT ĐẦU THAY ĐỔI >>>
            // Lọc các thông báo thủ công (không có template_id)
            if (Boolean.TRUE.equals(filter.isManualOnly())) {
                predicates.add(cb.isNull(root.get("template")));
            }
            // <<< KẾT THÚC THAY ĐỔI >>>

            // Lọc theo searchTerm
            if (filter.searchTerm() != null && !filter.searchTerm().isBlank()) {
                String likePattern = "%" + filter.searchTerm().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), likePattern),
                        cb.like(cb.lower(root.get("content")), likePattern)
                ));
            }

            // Lọc theo loại thông báo
            if (filter.notificationType() != null && !filter.notificationType().isBlank()) {
                predicates.add(cb.equal(root.get("notificationType"), filter.notificationType()));
            }

            // Lọc theo trạng thái xóa
            if (filter.isDeleted() != null) {
                predicates.add(cb.equal(root.get("isDeleted"), filter.isDeleted()));
            }

            // Lọc theo ngày tạo
            if (filter.createdAtFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.createdAtFrom().atStartOfDay()));
            }
            if (filter.createdAtTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.createdAtTo().atTime(LocalTime.MAX)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 3. Truy vấn và lấy kết quả
        Page<NotificationEntity> page = notificationRepo.findAll(spec, pageable);

        // 4. Map kết quả sang DTO
        List<NotificationDTO.NotificationItem> dtoList = page.getContent().stream()
                .map(this::mapEntityToNotificationItem)
                .collect(Collectors.toList());

        return new PaginatedResponse<>(
                dtoList,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    /**
     * Helper method mới để map từ NotificationEntity sang NotificationItem DTO.
     * Cần thiết cho API của admin.
     */
    private NotificationDTO.NotificationItem mapEntityToNotificationItem(NotificationEntity entity) {
        return NotificationDTO.NotificationItem.builder()
                .id(entity.getId().longValue())
                .title(entity.getTitle())
                .content(entity.getContent())
                .url(entity.getUrl())
                .navigationPayload(entity.getNavigationPayload())
                .createdAt(entity.getCreatedAt())
                .isRead(true)
                .build();
    }
}