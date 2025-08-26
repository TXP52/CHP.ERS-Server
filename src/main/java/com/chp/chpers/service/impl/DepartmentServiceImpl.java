// chp-cdc/chp-ers.server/CHP-CDC-CHP-ERS.Server-61e32690e6db178f1106ffb36679886be5e3096e/src/main/java/com/chp/chpers/service/impl/DepartmentServiceImpl.java
package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.event.approval.ApprovalExecutedEvent;
import com.chp.chpers.common.event.cache.UserContextChangedEvent;
import com.chp.chpers.common.event.department.DepartmentCreatedEvent;
import com.chp.chpers.common.event.department.DepartmentUpdatedEvent;
import com.chp.chpers.common.event.department.UserAssignedToDepartmentEvent;
import com.chp.chpers.common.event.user.UserPromotedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.config.approval.ApprovalContext;
import com.chp.chpers.config.approval.RequiresApproval;
import com.chp.chpers.dto.DepartmentDTO;
import com.chp.chpers.dto.UsersDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.repository.DepartmentRepository;
import com.chp.chpers.repository.FailedApprovalEventRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.service.DepartmentService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository deptRepo;
    private final UserRepository userRepo;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final FailedApprovalEventRepository failedEventRepo;




    @Override
    @Transactional(noRollbackFor = ApprovalPendingException.class)
    @RequiresApproval(
            resourceCode = "DEPARTMENT",
            descriptionTemplate = "Yêu cầu tạo bộ phận '{{name}}' do '{{departmentHead.fullName}}' quản lý",
            targetMethodName = "createDepartment"
    )
    public Integer createDepartment(DepartmentDTO.CreateDepartmentPayload dto) {
        UserEntity head = userRepo.findById(dto.departmentHeadId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy departmentHeadId: " + dto.departmentHeadId()));

        DepartmentEntity dept = new DepartmentEntity();

        // copyCreateFields bây giờ sẽ nhận payload
        copyCreateFieldsFromPayload(dto, dept);
        dept.setDepartmentHead(head);
        dept.setCreatedAt(LocalDateTime.now());
        dept.setCreatedBy(CommonUtils.getCurrentUserName());
        dept.setIsDeleted(false);
        dept.setHistory(CommonUtils.MAPPER.createArrayNode());

        DepartmentEntity savedDept = deptRepo.save(dept);

        eventPublisher.publishEvent(new DepartmentCreatedEvent(
                this,
                savedDept.getId(),
                savedDept.getName(),
                savedDept.getDepartmentHead().getId(),
                CommonUtils.getCurrentUserName()
        ));

        eventPublisher.publishEvent(new UserPromotedEvent(
                this, savedDept.getDepartmentHead().getId(), CommonUtils.getCurrentUserName(),
                "Giám đốc bộ phận", savedDept.getName(), "DEPARTMENT", savedDept.getId()
        ));

        return savedDept.getId();
    }

    @Transactional
    @Override
    public void updateDepartment(Integer id, DepartmentDTO.UpdateDepartmentRequest dto) {
        DepartmentEntity dept = deptRepo.findByIdAndIsDeletedFalse(id);
        Integer oldHeadId = dept.getDepartmentHead() != null ? dept.getDepartmentHead().getId() : null;

        if (dept == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Không tìm thấy bộ phận id: " + id);
        }

        // Check if another department with the same code already exists
        deptRepo.findByDepartmentCodeAndIsDeletedFalse(dto.departmentCode()).ifPresent(existingDept -> {
            if (!existingDept.getId().equals(id)) { // So sánh ID của bộ phận tìm được với ID bộ phận đang cập nhật
                throw new APIException(ErrorEnum.DEPARTMENT_EXIST);
            }
        });

        UserEntity head = userRepo.findById(dto.departmentHeadId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy departmentHeadId: " + dto.departmentHeadId()));

        // 1. Snapshot cũ
        ObjectNode snap = CommonUtils.toDepartmentSnapshot(dept);
        ArrayNode newHistory = CommonUtils.appendHistory(dept.getHistory(), snap);
        dept.setHistory(newHistory);

        // 2. Cập nhật field
        copyUpdateFields(dto, dept);
        dept.setDepartmentHead(head);
        dept.setUpdatedAt(LocalDateTime.now());
        dept.setUpdatedBy(CommonUtils.getCurrentUserName());

        deptRepo.save(dept);
        eventPublisher.publishEvent(new DepartmentUpdatedEvent(this, id, CommonUtils.getCurrentUserName()));

        if (dto.departmentHeadId() != null && !dto.departmentHeadId().equals(oldHeadId)) {
            eventPublisher.publishEvent(new UserPromotedEvent(
                    this, dto.departmentHeadId(), CommonUtils.getCurrentUserName(),
                    "Giám đốc bộ phận", dept.getName(), "DEPARTMENT", dept.getId()
            ));
        }

    }

    @Transactional
    @Override
    public void disableDepartment(Integer id) {
        DepartmentEntity dept = deptRepo.findByIdAndIsDeletedFalse(id);
        if (dept == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Không tìm thấy bộ phận id: " + id);
        }
        dept.setIsDeleted(true);
        dept.setUpdatedAt(LocalDateTime.now());
        dept.setUpdatedBy(CommonUtils.getCurrentUserName());
        deptRepo.save(dept);
    }

    @Override
    public DepartmentDTO.DepartmentDetail getDepartmentDetail(Integer id) {
        DepartmentEntity dept = deptRepo.findByIdAndIsDeletedFalse(id);
        if (dept == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Không tìm thấy bộ phận id: " + id);
        }
        String headFullName = "";
        if (dept.getDepartmentHead() != null && dept.getDepartmentHead().getUserInfo() != null) {
            headFullName = dept.getDepartmentHead().getUserInfo().getFirstName()
                    + " " + dept.getDepartmentHead().getUserInfo().getLastName();
        }
        UsersDTO.UserSearchItemDTO headDto = dept.getDepartmentHead() != null
                ? new UsersDTO.UserSearchItemDTO(dept.getDepartmentHead().getId(),
                dept.getDepartmentHead().getUsername(),
                headFullName,
                dept.getDepartmentHead().getAvatarUrl())
                : null;

        return new DepartmentDTO.DepartmentDetail(
                dept.getId(),
                headDto,
                dept.getDepartmentCode(),
                dept.getName(),
                dept.getDescription(),
                dept.getEstablishedDate()
        );
    }

    @Override
    public DepartmentDTO.DepartmentListResponse listDepartments() {
        // 1. Lấy tất cả bộ phận chưa bị xóa
        List<DepartmentEntity> departments = deptRepo.findByIsDeletedFalse();

        // 2. Sắp xếp: ưu tiên theo mã bộ phận, sau đó theo tên để đảm bảo thứ tự ổn định
        departments.sort(Comparator.comparing(DepartmentEntity::getDepartmentCode)
                .thenComparing(DepartmentEntity::getName));

        // 3. Chuyển đổi sang DTO
        var list = departments.stream()
                .map(d -> {
                    UsersDTO.UserSearchItemDTO headDto = null;
                    if (d.getDepartmentHead() != null) {
                        UserInfoEntity userInfo = d.getDepartmentHead().getUserInfo();
                        String fullName = "";
                        if (userInfo != null) {
                            String firstName = userInfo.getFirstName() != null ? userInfo.getFirstName() : "";
                            String lastName = userInfo.getLastName() != null ? userInfo.getLastName() : "";
                            fullName = (firstName + " " + lastName).trim();
                        }
                        headDto = new UsersDTO.UserSearchItemDTO(
                                d.getDepartmentHead().getId(),
                                d.getDepartmentHead().getUsername(),
                                fullName,
                                d.getDepartmentHead().getAvatarUrl());
                    }
                    return new DepartmentDTO.DepartmentListItem(
                            d.getId(),
                            d.getDepartmentCode(),
                            d.getName(),
                            headDto
                    );
                }).collect(Collectors.toList());

        return new DepartmentDTO.DepartmentListResponse(list);
    }

    @Transactional
    @Override
    public void assignUsersToDepartment(Integer departmentId, List<Integer> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            // Although @NotEmpty on DTO should catch this, good to have service layer check
            throw new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Danh sách UserID không được rỗng.");
        }

        DepartmentEntity department = deptRepo.findByIdAndIsDeletedFalse(departmentId);
        if (department == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy bộ phận ID: " + departmentId);
        }

        // Fetch all users in one go
        List<UserEntity> usersToUpdate = userRepo.findAllById(userIds);

        // Validate if all requested users were found
        if (usersToUpdate.size() != userIds.stream().distinct().count()) {
            // Create a list of found user IDs for comparison
            List<Integer> foundUserIds = usersToUpdate.stream().map(UserEntity::getId).collect(Collectors.toList());
            List<Integer> missingUserIds = userIds.stream().filter(id -> !foundUserIds.contains(id)).collect(Collectors.toList());
            if (!missingUserIds.isEmpty()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Một hoặc nhiều UserID không tìm thấy: " + missingUserIds);
            }
        }

        int assignedCount = 0;
        for (UserEntity user : usersToUpdate) {
            if (Boolean.TRUE.equals(user.getIsDeleted())) {
                continue;
            }
            // Check if user is already in this department to avoid unnecessary updates (optional)
            if (department.equals(user.getDepartment())) {
                assignedCount++; // Count as "assigned" if already in correct department
                continue;
            }
            user.setDepartment(department);
            user.setUpdatedAt(LocalDateTime.now());
            user.setUpdatedBy(CommonUtils.getCurrentUserName()); // Assuming you want to track who made the change
            assignedCount++;
        }

        if (!usersToUpdate.isEmpty()) {
            userRepo.saveAll(usersToUpdate);
            String actorUsername = CommonUtils.getCurrentUserName(); // Lấy tên người thực hiện
            userIds.forEach(userId -> {
                // Phát sự kiện để xóa cache
                eventPublisher.publishEvent(new UserContextChangedEvent(this, userId));
                // Phát sự kiện mới để gửi thông báo
                eventPublisher.publishEvent(new UserAssignedToDepartmentEvent(this, userId, departmentId, actorUsername));
            });
        }
    }

    @Override
    public List<UsersDTO.UserSearchItemDTO> getUsersByDepartment(Integer departmentId) {
        // 1. Kiểm tra xem bộ phận có tồn tại và chưa bị xóa
        DepartmentEntity department = deptRepo.findByIdAndIsDeletedFalse(departmentId);
        if (department == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy bộ phận ID: " + departmentId);
        }

        // 2. Tìm kiếm người dùng chưa bị xóa trong bộ phận
        List<UserEntity> users = userRepo.findByDepartment_IdAndIsDeletedFalse(departmentId);

        // 3. Map to DTO
        return users.stream()
                .map(user -> {
                    UserInfoEntity userInfo = user.getUserInfo();
                    String fullName = "";
                    if (userInfo != null) {
                        String firstName = userInfo.getFirstName() != null ? userInfo.getFirstName() : "";
                        String lastName = userInfo.getLastName() != null ? userInfo.getLastName() : "";
                        fullName = (firstName + " " + lastName).trim();
                    }
                    return new UsersDTO.UserSearchItemDTO(
                            user.getId(),
                            user.getUsername(),
                            fullName,
                            user.getAvatarUrl()
                    );
                })
                .collect(Collectors.toList());
    }

    @Override
    public void removeUsersFromDepartment(Integer departmentId, List<Integer> userIds) {
        DepartmentEntity department = deptRepo.findByIdAndIsDeletedFalse(departmentId);

        //1. Kiểm tra xem bộ phận có tồn tại và chưa bị xóa
        if (department == null) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy bộ phận ID: " + departmentId);
        }

        // 2. Tìm kiếm người dùng chưa bị xóa trong bộ phận
        List<UserEntity> users = userRepo.findByDepartment_IdAndIsDeletedFalse(departmentId);

        //3. Kiểm tra xem tất cả userIds có tồn tại trong danh sách người dùng của bộ phận không
        List<Integer> existingUserIds = users.stream()
                .map(UserEntity::getId)
                .collect(Collectors.toList());

        //4. Nếu có userIds không tồn tại trong danh sách người dùng của bộ phận, ném ngoại lệ
        List<Integer> missingUserIds = userIds.stream()
                .filter(id -> !existingUserIds.contains(id))
                .collect(Collectors.toList());
        if (!missingUserIds.isEmpty()) {
            throw new APIException(ErrorEnum.USER_NOT_FOUND_IN_DEPARTMENT, "Một hoặc nhiều UserID không tìm thấy trong bộ phận: " + missingUserIds);
        }

        //5. Cập nhật người dùng để xóa khỏi bộ phận
        List<UserEntity> usersToUpdate = users.stream()
                .filter(user -> userIds.contains(user.getId()))
                .collect(Collectors.toList());
        for (UserEntity user : usersToUpdate) {
            user.setDepartment(null); // Xóa khỏi bộ phận
            user.setUpdatedAt(LocalDateTime.now());
            user.setUpdatedBy(CommonUtils.getCurrentUserName()); // Lưu tên người thực hiện
        }
        userRepo.saveAll(usersToUpdate);
    }


    /*--------- Helper copy fields ----------*/
    private static void copyCreateFieldsFromPayload(DepartmentDTO.CreateDepartmentPayload src, DepartmentEntity dst) {
        dst.setDepartmentCode(src.departmentCode());
        dst.setName(src.name());
        dst.setDescription(src.description());
        dst.setEstablishedDate(src.establishedDate());
    }

    private static void copyUpdateFields(DepartmentDTO.UpdateDepartmentRequest src, DepartmentEntity dst) {
        dst.setDepartmentCode(src.departmentCode());
        dst.setName(src.name());
        dst.setDescription(src.description());
        dst.setEstablishedDate(src.establishedDate());
    }
}