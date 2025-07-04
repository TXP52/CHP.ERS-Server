package com.chp.chpers.service.impl;

import com.chp.chpers.common.event.notification.CompanyCreatedEvent;
import com.chp.chpers.common.event.cache.RoleAssignedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.dto.NotificationDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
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

    private final NotificationRepository notificationRepo;
    private final NotificationUserStatusRepository userStatusRepo;
    private final UserReadBroadcastRepository userReadBroadcastRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final DepartmentRepository departmentRepo;
    private final CompanyRepository companyRepo;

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
            NotificationEntity notification = builder.build();
            notificationRepo.save(notification);
            log.info("Created BROADCAST notification '{}' for {} users.", request.getTitle(), recipients.size());
        } else {
            builder.notificationType("TARGETED");
            NotificationEntity notification = builder.build();
            notificationRepo.save(notification);

            List<NotificationUserStatusEntity> statuses = recipients.stream().map(user ->
                    NotificationUserStatusEntity.builder()
                            .user(user)
                            .notification(notification)
                            .isRead(false)
                            .createdAt(LocalDateTime.now())
                            .build()
            ).collect(Collectors.toList());

            userStatusRepo.saveAll(statuses);
            log.info("Created TARGETED notification '{}' for {} users.", request.getTitle(), recipients.size());
        }
    }

    @Override
    @Transactional
    public void processAndSend(NotificationTemplateEntity template, ApplicationEvent event) {
        // 1. Xây dựng ngữ cảnh từ sự kiện
        Optional<NotificationContext> contextOpt = buildContextFromEvent(event);
        if (contextOpt.isEmpty()) {
            log.warn("Could not build context for event type: {}. Skipping notification.", event.getClass().getSimpleName());
            return;
        }
        NotificationContext context = contextOpt.get();

        // 2. Tìm người nhận dựa trên template và ngữ cảnh
        Set<UserEntity> recipients = findRecipientsFromTemplate(template, context);
        if (recipients.isEmpty()) {
            log.info("Event-driven notification for template '{}' has no recipients.", template.getEventType());
            return;
        }

        // 3. Tạo nội dung từ template và ngữ cảnh
        String title = resolvePlaceholders(template.getTitleTemplate(), context);
        String content = resolvePlaceholders(template.getContentTemplate(), context);
        JsonNode navigationPayload = createNavigationPayload(template.getEventType(), context);

        // 4. Phân loại và lưu thông báo
        boolean isBroadcast = "ALL_USERS".equalsIgnoreCase(template.getRecipientType());

        NotificationEntity.NotificationEntityBuilder builder = NotificationEntity.builder()
                .template(template)
                .title(title)
                .content(content)
                .navigationPayload(navigationPayload)
                .createdAt(LocalDateTime.now())
                .createdBy("SYSTEM")
                .isDeleted(false);

        if (isBroadcast) {
            builder.notificationType("BROADCAST");
            notificationRepo.save(builder.build());
            log.info("Processed event '{}' and created a BROADCAST notification.", template.getEventType());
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
            log.info("Processed event '{}' and sent TARGETED notifications to {} users.", template.getEventType(), recipients.size());
        }
    }

    @Override
    public PaginatedResponse<NotificationDTO.NotificationItem> getNotificationsForUser(Integer userId, Pageable pageable) {
        Page<Object[]> results = notificationRepo.findCombinedNotificationsForUser(userId, pageable);

        List<NotificationDTO.NotificationItem> dtoList = results.getContent().stream()
                .map(this::mapObjectArrayToNotificationItem)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return new PaginatedResponse<>(
                dtoList,
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages()
        );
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

            Timestamp createdAtTimestamp = (Timestamp) row[6];
            LocalDateTime createdAt = createdAtTimestamp.toLocalDateTime();
            boolean isRead = (Boolean) row[7];

            Long interactiveId = (statusId != null) ? statusId : notificationId.longValue();

            return NotificationDTO.NotificationItem.builder()
                    .id(interactiveId)
                    .title(title)
                    .content(content)
                    .url(url)
                    .navigationPayload(navigationPayload)
                    .isRead(isRead)
                    .createdAt(createdAt)
                    .build();
        } catch (Exception e) {
            log.error("Error mapping native query result to NotificationItem. Row data: {}", Arrays.toString(row), e);
            return null;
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

            UserReadBroadcastEntity readRecord = UserReadBroadcastEntity.builder()
                    .userId(userId)
                    .notificationId(notiId)
                    .readAt(LocalDateTime.now())
                    .build();
            userReadBroadcastRepo.save(readRecord);
        }
    }

    @Override
    public long countUnreadNotifications(Integer userId) {
        long unreadTargeted = userStatusRepo.countByUser_IdAndIsReadFalse(userId);
        long totalBroadcast = notificationRepo.countTotalBroadcastNotifications();
        long readBroadcast = userReadBroadcastRepo.countByUserId(userId);
        return unreadTargeted + (totalBroadcast - readBroadcast);
    }

    // ================== Helper Methods for Event Processing ==================

    private Optional<NotificationContext> buildContextFromEvent(ApplicationEvent event) {
        if (event instanceof RoleAssignedEvent e) {
            UserEntity targetUser = userRepo.findById(e.getTargetUserId()).orElse(null);
            UserEntity actor = userRepo.findOneByUsername(e.getActorUsername()).orElse(null);
            RoleEntity role = roleRepo.findById(e.getRoleId()).orElse(null);

            if (targetUser == null || actor == null || role == null) {
                log.error("Could not find all entities for RoleAssignedEvent. Target: {}, Actor: {}, Role: {}", e.getTargetUserId(), e.getActorUsername(), e.getRoleId());
                return Optional.empty();
            }

            return Optional.of(NotificationContext.builder()
                    .actor(actor)
                    .targetUser(targetUser)
                    .additionalData(Map.of("role", role))
                    .build());
        }
        // === **FIX HERE**: THÊM LOGIC XỬ LÝ CHO CompanyCreatedEvent ===
        else if (event instanceof CompanyCreatedEvent e) {
            UserEntity actor = userRepo.findOneByUsername(e.getActorUsername()).orElse(null);
            CompanyEntity company = companyRepo.findById(e.getCompanyId()).orElse(null);

            if (actor == null || company == null) {
                log.error("Could not find all entities for CompanyCreatedEvent. Actor: {}, CompanyId: {}", e.getActorUsername(), e.getCompanyId());
                return Optional.empty();
            }

            return Optional.of(NotificationContext.builder()
                    .actor(actor)
                    .additionalData(Map.of("company", company))
                    .build());
        }

        return Optional.empty();
    }

    private Set<UserEntity> findRecipientsFromTemplate(NotificationTemplateEntity template, NotificationContext context) {
        String recipientType = template.getRecipientType();
        JsonNode criteria = template.getRecipientCriteria();

        switch (recipientType.toUpperCase()) {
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
                    Set<String> roleNames = StreamSupport.stream(criteria.get("roles").spliterator(), false)
                            .map(JsonNode::asText).collect(Collectors.toSet());
                    return userRepo.findByRoles_NameInAndIsDeletedFalse(roleNames);
                }
                return Collections.emptySet();
            // === **FIX HERE**: THÊM LOGIC XỬ LÝ CHO ALL_USERS ===
            case "ALL_USERS":
                return new HashSet<>(userRepo.findAll()); // Lấy tất cả user
            default:
                log.warn("Unsupported recipient type in template: {}", recipientType);
                return Collections.emptySet();
        }
    }

    private String resolvePlaceholders(String templateString, NotificationContext context) {
        if (templateString == null) return "";
        Pattern pattern = Pattern.compile("\\{\\{([^}]+)\\}\\}"); // Pattern for {{variable.path}}
        Matcher matcher = pattern.matcher(templateString);

        return matcher.replaceAll(matchResult -> {
            String placeholder = matchResult.group(1); // e.g., "actor.username" or "role.name"
            String[] parts = placeholder.split("\\.");

            try {
                if ("actor".equals(parts[0])) {
                    return getProperty(context.getActor(), parts[1]);
                }
                if ("targetUser".equals(parts[0])) {
                    return getProperty(context.getTargetUser(), parts[1]);
                }
                if (context.getAdditionalData().containsKey(parts[0])) {
                    Object dataObject = context.getAdditionalData().get(parts[0]);
                    return getProperty(dataObject, parts[1]);
                }
            } catch (Exception e) {
                log.error("Could not resolve placeholder: {}", placeholder, e);
                return matchResult.group(0); // Return the original placeholder on error
            }

            return matchResult.group(0); // Return original if not found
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
            }
            // === **FIX HERE**: THÊM LOGIC LẤY THUỘC TÍNH TỪ CompanyEntity ===
            else if (obj instanceof CompanyEntity company) {
                if ("name".equals(propertyName)) return company.getName();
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

        // Logic to create payload based on event type
        if ("ROLE_ASSIGNED".equals(eventType)) {
            payload.put("action", "VIEW_USER_PROFILE");
            params.put("userId", context.getTargetUser().getId());
            payload.set("params", params);
            return payload;
        }
        // Add other event types here

        return null;
    }

    private Set<UserEntity> findRecipientsFromCriteria(JsonNode criteria) {
        if (criteria == null || !criteria.has("type") || !criteria.has("ids")) {
            throw new APIException(ErrorEnum.INVALID_INPUT, "Recipient criteria không hợp lệ.");
        }

        String type = criteria.get("type").asText().toUpperCase();
        JsonNode idsNode = criteria.get("ids");
        if (idsNode == null || !idsNode.isArray() || idsNode.isEmpty()) {
            return Collections.emptySet();
        }

        Set<UserEntity> recipients = new HashSet<>();

        switch (type) {
            case "USER":
                List<Integer> userIds = StreamSupport.stream(idsNode.spliterator(), false)
                        .map(JsonNode::asInt)
                        .collect(Collectors.toList());
                recipients.addAll(userRepo.findAllById(userIds));
                break;
            case "ROLE":
                Set<String> roleNames = StreamSupport.stream(idsNode.spliterator(), false)
                        .map(JsonNode::asText)
                        .collect(Collectors.toSet());
                recipients.addAll(userRepo.findByRoles_NameInAndIsDeletedFalse(roleNames));
                break;
            case "DEPARTMENT":
                Set<Integer> departmentIds = StreamSupport.stream(idsNode.spliterator(), false)
                        .map(JsonNode::asInt)
                        .collect(Collectors.toSet());
                recipients.addAll(userRepo.findAllByDepartment_IdInAndIsDeletedFalse(departmentIds));
                break;
            default:
                throw new APIException(ErrorEnum.INVALID_INPUT, "Loại người nhận không được hỗ trợ: " + type);
        }
        return recipients.stream().filter(u -> !Boolean.TRUE.equals(u.getIsDeleted())).collect(Collectors.toSet());
    }
}
