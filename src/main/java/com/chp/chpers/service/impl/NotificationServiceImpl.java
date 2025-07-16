package com.chp.chpers.service.impl;

import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.event.category.CompanyCreatedEvent;
import com.chp.chpers.common.event.notification.ApprovalRequestCreatedEvent;
import com.chp.chpers.common.event.cache.RoleAssignedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.constant.ErrorEnum;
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
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.LocalDateTime;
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

    @Override
    @Transactional
    public void processAndSend(NotificationTemplateEntity template, ApplicationEvent event) {
        Optional<NotificationContext> contextOpt = buildContextFromEvent(event);
        if (contextOpt.isEmpty()) {
            log.warn("Could not build context for event type: {}. Skipping notification.", event.getClass().getSimpleName());
            return;
        }
        NotificationContext context = contextOpt.get();

        Set<UserEntity> recipients = findRecipientsFromTemplate(template, context);
        if (recipients.isEmpty()) {
            log.info("Event-driven notification for template '{}' has no recipients.", template.getEventType());
            return;
        }

        String title = resolvePlaceholders(template.getTitleTemplate(), context);
        String content = resolvePlaceholders(template.getContentTemplate(), context);
        JsonNode navigationPayload = createNavigationPayload(event.getClass().getSimpleName(), context);

        String[] channels = template.getChannel().split(",");

        for (String channel : channels) {
            String trimmedChannel = channel.trim().toUpperCase();
            log.info("Processing notification for channel: {}", trimmedChannel);

            switch (trimmedChannel) {
                case "EMAIL":
                    sendEmailNotification(title, content, recipients);
                    break;
                case "IN_APP":
                    createInAppNotification(template, title, content, navigationPayload, recipients);
                    break;
                default:
                    log.warn("Unsupported notification channel '{}' in template ID {}.", trimmedChannel, template.getId());
            }
        }
    }

    @Override
    @Transactional
    public void createManualNotification(NotificationDTO.ManualCreateRequest request) {
        Set<UserEntity> recipients = findRecipientsFromCriteria(request.getRecipientCriteria());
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
    public PaginatedResponse<NotificationDTO.NotificationItem> getNotificationsForUser(Integer userId, Pageable pageable) {
        Page<Object[]> results = notificationRepo.findCombinedNotificationsForUser(userId, pageable);
        List<NotificationDTO.NotificationItem> dtoList = results.getContent().stream()
                .map(this::mapObjectArrayToNotificationItem)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        return new PaginatedResponse<>(dtoList, results.getNumber(), results.getSize(), results.getTotalElements(), results.getTotalPages());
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
        // Sử dụng EmailTemplateService để render nội dung với layout chuẩn
        String finalHtml = emailTemplateService.generateNotificationHtml(subject, htmlContent, null, null);
        for (UserEntity user : recipients) {
            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                emailService.sendEmail(user.getEmail(), subject, finalHtml);
            } else {
                log.warn("User {} (ID: {}) does not have an email address. Cannot send email notification.", user.getUsername(), user.getId());
            }
        }
    }

    private Optional<NotificationContext> buildContextFromEvent(ApplicationEvent event) {
        if (event instanceof RoleAssignedEvent e) {
            UserEntity targetUser = userRepo.findById(e.getTargetUserId()).orElse(null);
            UserEntity actor = userRepo.findOneByUsername(e.getActorUsername()).orElse(null);
            RoleEntity role = roleRepo.findById(e.getRoleId()).orElse(null);
            if (targetUser == null || actor == null || role == null) return Optional.empty();
            return Optional.of(NotificationContext.builder().actor(actor).targetUser(targetUser).additionalData(Map.of("role", role)).build());
        } else if (event instanceof CompanyCreatedEvent e) {
            UserEntity actor = userRepo.findOneByUsername(e.getActorUsername()).orElse(null);
            CompanyEntity company = companyRepo.findById(e.getCompanyId()).orElse(null);
            if (actor == null || company == null) return Optional.empty();
            return Optional.of(NotificationContext.builder().actor(actor).additionalData(Map.of("company", company)).build());
        } else if (event instanceof ApprovalRequestCreatedEvent e) {
            ApprovalRequestEntity request = approvalRepo.findByIdWithAssigneeRoles(e.getRequestId()).orElse(null);
            if (request == null) return Optional.empty();
            UserEntity requester = userRepo.findById(request.getRequesterId()).orElse(null);
            return Optional.of(NotificationContext.builder().actor(requester).targetUser(null).additionalData(Map.of("request", request)).build());
        } else if (event instanceof ApprovalExecutedEvent e) {
            ApprovalRequestEntity request = e.getRequest();
            UserEntity requester = userRepo.findById(request.getRequesterId()).orElse(null);
            if (requester == null) {
                log.error("Could not find requester with ID {} for ApprovalExecutedEvent.", request.getRequesterId());
                return Optional.empty();
            }
            return Optional.of(NotificationContext.builder().actor(requester).targetUser(null).additionalData(Map.of("request", request)).build());
        }
        return Optional.empty();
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
            case "ALL_USERS":
                return new HashSet<>(userRepo.findAll());
            case "APPROVERS":
                Object requestObj = context.getAdditionalData().get("request");
                if (requestObj instanceof ApprovalRequestEntity request) {
                    Set<Integer> roleIds = request.getAssigneeRoles().stream().map(RoleEntity::getId).collect(Collectors.toSet());
                    if (roleIds.isEmpty()) return Collections.emptySet();
                    return userRepo.findByRoles_IdInAndIsDeletedFalse(roleIds);
                }
                return Collections.emptySet();
            default:
                log.warn("Unsupported recipient type in template: {}", recipientType);
                return Collections.emptySet();
        }
    }

    private String resolvePlaceholders(String templateString, NotificationContext context) {
        if (templateString == null) return "";
        Pattern pattern = Pattern.compile("\\{\\{([^}]+)\\}\\}");
        Matcher matcher = pattern.matcher(templateString);
        return matcher.replaceAll(matchResult -> {
            String placeholder = matchResult.group(1);
            String[] parts = placeholder.split("\\.");
            try {
                if ("actor".equals(parts[0]) && context.getActor() != null) return getProperty(context.getActor(), parts[1]);
                if ("targetUser".equals(parts[0]) && context.getTargetUser() != null) return getProperty(context.getTargetUser(), parts[1]);
                if (context.getAdditionalData().containsKey(parts[0])) {
                    return getProperty(context.getAdditionalData().get(parts[0]), parts[1]);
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
            } else if (obj instanceof RoleEntity role) {
                if ("name".equals(propertyName)) return role.getName();
            } else if (obj instanceof CompanyEntity company) {
                if ("name".equals(propertyName)) return company.getName();
            } else if (obj instanceof ApprovalRequestEntity request) {
                if ("description".equals(propertyName)) return request.getDescription();
                if ("requesterUsername".equals(propertyName)) return request.getRequesterUsername();
            }
            return "";
        } catch (Exception e) {
            log.error("Error getting property '{}' from object of type {}", propertyName, obj.getClass().getSimpleName(), e);
            return "";
        }
    }

    private JsonNode createNavigationPayload(String eventType, NotificationContext context) {
        ObjectNode payload = CommonUtils.MAPPER.createObjectNode();
        ObjectNode params = CommonUtils.MAPPER.createObjectNode();
        if ("RoleAssignedEvent".equals(eventType)) {
            payload.put("action", "VIEW_USER_PROFILE");
            params.put("userId", context.getTargetUser().getId());
            payload.set("params", params);
            return payload;
        } else if ("ApprovalRequestCreatedEvent".equals(eventType) || "ApprovalExecutedEvent".equals(eventType)) {
            Object requestObj = context.getAdditionalData().get("request");
            if (requestObj instanceof ApprovalRequestEntity request) {
                payload.put("action", "VIEW_APPROVAL_DETAIL");
                params.put("requestId", request.getId());
                payload.set("params", params);
                return payload;
            }
        }
        return null;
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
            BigInteger statusIdBigInt = (row[1] != null) ? (BigInteger) row[1] : null;
            Long statusId = (statusIdBigInt != null) ? statusIdBigInt.longValue() : null;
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
            boolean isRead = (Boolean) row[7];
            Long interactiveId = (statusId != null) ? statusId : notificationId.longValue();
            return NotificationDTO.NotificationItem.builder()
                    .id(interactiveId).title(title).content(content).url(url)
                    .navigationPayload(navigationPayload).isRead(isRead).createdAt(createdAt).build();
        } catch (Exception e) {
            log.error("Error mapping native query result to NotificationItem. Row data: {}", Arrays.toString(row), e);
            return null;
        }
    }
}
