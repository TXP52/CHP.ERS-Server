package com.chp.chpers.service.impl;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.event.cache.RoleAssignedEvent;
import com.chp.chpers.common.event.cache.RolePermissionsChangedEvent;
import com.chp.chpers.common.event.cache.UserContextChangedEvent;
import com.chp.chpers.common.event.user.DirectPermissionAssignedEvent;
import com.chp.chpers.common.event.user.DirectPermissionRevokedEvent;
import com.chp.chpers.common.event.user.RoleRevokedEvent;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.config.cache.PermissionCacheService;
import com.chp.chpers.dto.AuthzDTO.*;
import com.chp.chpers.entity.*;
import com.chp.chpers.entity.log.RolePermissionLogEntity;
import com.chp.chpers.entity.log.UserRoleLogEntity;
import com.chp.chpers.model.PaginatedResponse;
import com.chp.chpers.repository.*;
import com.chp.chpers.service.AuthzService;
import com.chp.chpers.util.CommonUtils;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthzServiceImpl implements AuthzService {

    /* ---------- Repositories & Mapper ---------- */
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final PermissionRepository permRepo;
    private final ResourceRepository resourceRepo;
    private final ModelMapper                mapper;
    private final PermissionCacheService permCache;
    private final UserRoleLogRepository        userRoleLogRepo;
    private final RolePermissionLogRepository  rolePermLogRepo;
    private final ApplicationEventPublisher eventPublisher;





    /* ------------------------------------------------------------------
     *  PERMISSION
     * ------------------------------------------------------------------ */
    @Override
    @Transactional
    public PermissionDto createPermission(CreatePermissionRequest req) {
        // 1. Duplicate check
        if (permRepo.existsByResourceAndOp(req.resourceCode(), req.operation())) {
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY,
                    "Quyền " + req.resourceCode() + ":" + req.operation() + " đã tồn tại");
        }

        // 2. Ensure resource row
        ResourceEntity res = resourceRepo.findByCode(req.resourceCode())
                .orElseGet(() -> {
                    ResourceEntity r = new ResourceEntity();
                    r.setCode(req.resourceCode());
                    r.setDescription(req.resourceCode());
                    return resourceRepo.save(r);
                });

        // 3. Build permission
        PermissionEntity p = new PermissionEntity();
        p.setResource(res);
        p.setOperation(req.operation());


        PermissionEntity saved = permRepo.save(p);
        log.info("Tạo quyền {}:{}", res.getCode(), req.operation());
        return toDto(saved);
    }

    @Override
    public String getPermissionGuidance(Integer resourceId, OpEnum operation) {
        // Tìm quyền dựa trên resourceId và operation
        PermissionEntity permission = permRepo.findByResourceIdAndOperation(resourceId, operation)
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy quyền cho resourceId=" + resourceId + " và operation=" + operation
                ));

        // Trả về trực tiếp chuỗi hướng dẫn, hoặc một chuỗi rỗng nếu nó null
        return permission.getGuidance() != null ? permission.getGuidance() : "";
    }


    @Transactional
    @Override
    public PermissionDto updatePermission(UpdatePermissionRequest req) {

        PermissionEntity p = permRepo.findById(req.id())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy quyền ID " + req.id()));


        return toDto(permRepo.save(p));
    }

    @Transactional
    @Override
    public void deletePermission(Integer id) {
        PermissionEntity p = permRepo.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy quyền ID " + id));

        if (!p.getRoles().isEmpty())
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED,
                    "Quyền đang gắn với vai trò, không thể xoá");


        permRepo.delete(p);
        log.info("Đã xoá quyền {}:{}", p.getResource().getCode(), p.getOperation());
    }

    @Override
    public PermissionDto getPermission(Integer id) {
        return toDto(permRepo.findById(id).orElseThrow(() ->
                new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy quyền ID " + id)));
    }


    /* ------------------------------------------------------------------
     *  ROLE
     * ------------------------------------------------------------------ */
    @Transactional
    @Override
    public RoleDto createRole(CreateRoleRequest req) {

        if (roleRepo.findByName(req.name()).isPresent())
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY,
                    "Role " + req.name() + " đã tồn tại");

        RoleEntity role = new RoleEntity();
        role.setName(req.name());
        role.setDescription(req.description());
        role.setCreatedAt(LocalDateTime.now());
        role.setCreatedBy(CommonUtils.getCurrentUserName());
        role.setIsDeleted(false);

        return toDto(roleRepo.save(role));
    }

    @Transactional
    @Override
    public RoleDto updateRole(UpdateRoleRequest req) {

        RoleEntity role = roleRepo.findById(req.id())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy role ID " + req.id()));


        role.setName(req.name());
        role.setDescription(req.description());
        role.setUpdatedAt(LocalDateTime.now());
        role.setUpdatedBy(CommonUtils.getCurrentUserName());
        ObjectNode snap = CommonUtils.toRoleSnapshot(role);
        ArrayNode newHistory = CommonUtils.appendHistory(role.getHistory(), snap);
        role.setHistory(newHistory);


        return toDto(roleRepo.save(role));
    }

    @Transactional
    @Override
    public void deleteRole(Integer id) {
        RoleEntity role = roleRepo.findById(id).orElseThrow(() ->
                new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy role ID " + id));

        if (!role.getUsers().isEmpty()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED,
                    "Role đang gán cho người dùng, không thể xoá");
        }

        if (Boolean.TRUE.equals(role.getIsDeleted())) {
            // Nếu role đã bị đánh dấu xóa -> phục hồi lại
            role.setIsDeleted(false);
            roleRepo.save(role);
            return;
        }

        // Ngược lại tiến hành đánh dấu xóa
        role.setIsDeleted(true);
        roleRepo.save(role);
        log.info("Đã xoá role {}", role.getName());
    }

    @Override
    public RoleDto getRole(Integer id) {
        return toDto(roleRepo.findById(id).orElseThrow(() ->
                new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy role ID " + id)));
    }

    @Override
    public List<RoleDtoForList> getAllRoles() {
        return roleRepo.findByIsDeletedFalse().stream().map(this::toDto2).toList();
    }

    @Override
    public List<RoleDtoForList> getAllRoles2() {
        return roleRepo.findAll().stream().map(this::toDto2).toList();
    }

    @Transactional
    @Override
    public void addPermissionsToRole(RolePermissisonRequest request) {
        RoleEntity role = roleRepo.findById(request.roleId()).orElseThrow(() ->
                new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy role ID " + request.roleId()));

        PermissionEntity perm = permRepo.findByResourceIdAndOperation(
                request.resourceId(), request.operation()
        ).orElseThrow(() -> new APIException(
                ErrorEnum.RESOURCE_NOT_FOUND,
                "Không tìm thấy quyền cho resourceId=" + request.resourceId() +
                        " và operation=" + request.operation()
        ));

        RolePermissionLogEntity logEntry = RolePermissionLogEntity.builder()
                .roleId(role.getId())
                .permissionId(perm.getId())
                .action("ADD")
                .changedAt(LocalDateTime.now())
                .changedBy(CommonUtils.getCurrentUserName())
                .build();
        rolePermLogRepo.save(logEntry);

        role.getPermissions().add(perm);
        roleRepo.save(role);
        eventPublisher.publishEvent(new RolePermissionsChangedEvent(this, role.getId()));


    }

    /* ------------------------------------------------------------------
     *  USER ↔ ROLE / PERMISSION
     * ------------------------------------------------------------------ */
    @Transactional
    @Override
    public void assignRole(AssignRoleRequest req) {
        UserEntity user = fetchUser(req.userId());
        RoleEntity role = fetchRole(req.roleId());
        String currentUsername = CommonUtils.getCurrentUserName();


        if (!user.getRoles().add(role)) {
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY, "User đã có role này");
        }

        // Ghi log “gán role” qua repository
        UserRoleLogEntity logEntry = UserRoleLogEntity.builder()
                .userId(user.getId())
                .roleId(role.getId())
                .action("ADD")
                .changedAt(LocalDateTime.now())
                .changedBy(currentUsername)
                .build();
        userRoleLogRepo.save(logEntry);

        userRepo.save(user);
        permCache.clearPermissionsForUser(req.userId());
        eventPublisher.publishEvent(new UserContextChangedEvent(this, req.userId()));
        eventPublisher.publishEvent(new RoleAssignedEvent(this, req.userId(), req.roleId(), currentUsername));


    }
    @Transactional
    @Override
    public void revokeRole(AssignRoleRequest req) {
        UserEntity user = fetchUser(req.userId());
        RoleEntity role = fetchRole(req.roleId());
        Integer currentUserId = CommonUtils.getCurrentUserId();
        String currentUsername = CommonUtils.getCurrentUserName();

        if (user.getId().equals(currentUserId)) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED,
                    "Không thể thu hồi role khỏi chính mình");
        }

        if (!user.getRoles().contains(role)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "User không có role này");
        }

        // Ghi log “thu hồi role” qua repository
        UserRoleLogEntity logEntry = UserRoleLogEntity.builder()
                .userId(user.getId())
                .roleId(role.getId())
                .action("REMOVE")
                .changedAt(LocalDateTime.now())
                .changedBy(currentUsername)
                .build();
        userRoleLogRepo.save(logEntry);

        user.getRoles().remove(role);
        userRepo.save(user);
        permCache.clearPermissionsForUser(req.userId());
        eventPublisher.publishEvent(new UserContextChangedEvent(this, req.userId()));
        eventPublisher.publishEvent(new RoleRevokedEvent(this, req.userId(), req.roleId(), currentUsername));

    }


    @Override
    @Transactional
    public void assignPermission(AssignPermissionRequest request) {
        // 1. Lấy User và Permission
        UserEntity user = fetchUser(request.userId());
        PermissionEntity permission = permRepo.findByResourceIdAndOperation(
                request.resourceId(),
                request.operation()
        ).orElseThrow(() -> new APIException(
                ErrorEnum.RESOURCE_NOT_FOUND,
                "Không tìm thấy quyền " + request.resourceId() + ":" + request.operation()
        ));
        String currentUsername = CommonUtils.getCurrentUserName();

        // 2. Kiểm tra xem user đã có UserPermissionEntity với permission này chưa
        boolean alreadyHas = user.getUserPermissions()
                .stream()
                .anyMatch(up -> up.getPermission().getId().equals(permission.getId()));
        if (alreadyHas) {
            throw new APIException(
                    ErrorEnum.DUPLICATE_ENTRY,
                    "User đã được gán quyền này rồi"
            );
        }

        // 3. Tạo mới một UserPermissionEntity, thiết lập user và permission
        UserPermissionEntity up = new UserPermissionEntity();
        up.setUser(user);
        up.setPermission(permission);
        up.setExpiresAt(request.expirationDate());
        up.setCreatedAt(LocalDateTime.now());
        up.setCreatedBy(currentUsername);


        // 4. Thêm vào tập userPermissions của user (cascade = ALL nên khi save user sẽ tự động persist UP)
        user.getUserPermissions().add(up);

        // 5. Lưu lại user (với cascade ALL, Hibernate sẽ tự thêm record trong bảng user_permissions)
        userRepo.save(user);

        permCache.clearPermissionsForUser(request.userId());


        eventPublisher.publishEvent(new DirectPermissionAssignedEvent(this, request.userId(), permission.getId(), request.expirationDate(), currentUsername));



        log.info("Gán trực tiếp quyền {}:{} cho user {}",
                permission.getResource().getCode(),
                permission.getOperation(),
                user.getUsername()
        );
    }


    @Override
    @Transactional
    public void revokePermission(PermissionRequest request) {
        String currentUsername = CommonUtils.getCurrentUserName();
        // 1. Lấy User và Permission
        UserEntity user = fetchUser(request.userId());
        PermissionEntity permission = permRepo.findByResourceIdAndOperation(
                request.resourceId(),
                request.operation()
        ).orElseThrow(() -> new APIException(
                ErrorEnum.RESOURCE_NOT_FOUND,
                "Không tìm thấy quyền " + request.resourceId() + ":" + request.operation()
        ));

        UserPermissionEntity targetUP = user.getUserPermissions()
                .stream()
                .filter(up -> up.getPermission().getId().equals(permission.getId()))
                .findFirst()
                .orElseThrow(() -> new APIException(
                        ErrorEnum.RESOURCE_NOT_FOUND,
                        "User không có quyền này"
                ));

        // 3. Xóa targetUP khỏi collection; Hibernate sẽ xóa record trong DB khi save(user) do orphanRemoval=true
        user.getUserPermissions().remove(targetUP);

        // 4. Lưu lại user để Hibernate đẩy các thay đổi (delete UserPermissionEntity) vào DB
        userRepo.save(user);

        permCache.clearPermissionsForUser(request.userId());

        eventPublisher.publishEvent(new DirectPermissionRevokedEvent(this, request.userId(), permission.getId(), currentUsername));


        log.info("Đã thu hồi trực tiếp quyền {}:{} khỏi user {}",
                permission.getResource().getCode(),
                permission.getOperation(),
                user.getUsername()
        );
    }


    @Override
    @Transactional
    public void revokePermissionFromRole(RolePermissisonRequest request) {
        RoleEntity role = fetchRole(request.roleId());
        PermissionEntity permission = permRepo.findByResourceIdAndOperation(
                request.resourceId(), request.operation()
        ).orElseThrow(() -> new APIException(
                ErrorEnum.RESOURCE_NOT_FOUND,
                "Không tìm thấy quyền cho resourceId=" +
                        request.resourceId() + " và operation=" + request.operation()
        ));

        if (!role.getPermissions().remove(permission)) {
            throw new APIException(
                    ErrorEnum.RESOURCE_NOT_FOUND, "Role không có quyền này"
            );
        }

        // Ghi log “thu hồi permission khỏi role”
        RolePermissionLogEntity logEntry = RolePermissionLogEntity.builder()
                .roleId(role.getId())
                .permissionId(permission.getId())
                .action("REMOVE")
                .changedAt(LocalDateTime.now())
                .changedBy(CommonUtils.getCurrentUserName())
                .build();
        rolePermLogRepo.save(logEntry);

        permission.getRoles().remove(role);
        roleRepo.save(role);
        eventPublisher.publishEvent(new RolePermissionsChangedEvent(this, role.getId()));


    }


    @Override
    public List<PermissionDto> getUserPermissions(Integer uid) {
        UserEntity user = fetchUser(uid);
        Set<PermissionEntity> collected = new HashSet<>();
        user.getRoles().forEach(r -> collected.addAll(r.getPermissions()));
        return collected.stream().map(this::toDto).toList();
    }

    @Override
    public List<RoleDto> getUserRoles(Integer uid) {
        return fetchUser(uid).getRoles().stream().map(this::toDto).toList();
    }

    /* ------------------------------------------------------------------ */
    /*  Helper mapping & fetch                                             */
    /* ------------------------------------------------------------------ */
    private PermissionDto toDto(PermissionEntity p) {
        PermissionDto dto = mapper.map(p, PermissionDto.class);
        // custom mapping nếu ModelMapper chưa cấu hình
        return dto;
    }

    private RoleDto toDto(RoleEntity r) {
        return mapper.map(r, RoleDto.class);
    }

    private RoleDtoForList toDto2(RoleEntity r) {
        return mapper.map(r, RoleDtoForList.class);
    }

    private UserEntity fetchUser(Integer id) {
        return userRepo.findById(id).orElseThrow(() ->
                new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy user ID " + id));
    }

    private RoleEntity fetchRole(Integer id) {
        return roleRepo.findById(id).orElseThrow(() ->
                new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy role ID " + id));
    }

    private PermissionEntity fetchPerm(Integer id) {
        return permRepo.findById(id).orElseThrow(() ->
                new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy permission ID " + id));
    }

    private RoleEntity getOrCreatePersonalRole(UserEntity user) {
        return user.getRoles().stream()
                .filter(r -> r.getName().equals("USER_" + user.getId() + "_PERSONAL"))
                .findFirst()
                .orElseGet(() -> {
                    RoleEntity r = new RoleEntity();
                    r.setName("USER_" + user.getId() + "_PERSONAL");
                    r.setDescription("Personal role for user " + user.getUsername());
                    r = roleRepo.save(r);
                    user.getRoles().add(r);
                    return r;
                });
    }

    @Override
    public PaginatedResponse<PermissionDto> getPermissions(
            int page,
            int size,
            String sortBy,
            String sortDir,
            String resource,
            OpEnum operation,
            String keyword
    ) {
        // 1. Build Specification
        Specification<PermissionEntity> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();

            if (StringUtils.hasText(resource)) {
                // join vào resource và filter code
                Join<?, ?> resJoin = root.join("resource");
                preds.add(cb.equal(resJoin.get("code"), resource));
            }
            if (operation != null) {
                preds.add(cb.equal(root.get("operation"), operation));
            }
            if (StringUtils.hasText(keyword)) {
                String likePattern = "%" + keyword.trim().toLowerCase() + "%";
                Predicate pName = cb.like(cb.lower(root.get("name")), likePattern);
                Predicate pDesc = cb.like(cb.lower(root.get("description")), likePattern);
                preds.add(cb.or(pName, pDesc));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        // 2. Build Pageable + Sort
        Sort sort = Sort.by(sortBy);
        sort = "asc".equalsIgnoreCase(sortDir) ? sort.ascending() : sort.descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // 3. Query
        Page<PermissionEntity> pageRes = permRepo.findAll(spec, pageable);

        // 4. Map to DTO
        List<PermissionDto> dtos = pageRes.stream()
                .map(e -> new PermissionDto(
                        e.getResource().getCode(),
                        e.getOperation().name()
                ))
                .toList();

        // 5. Wrap into PaginatedResponse
        return PaginatedResponse.<PermissionDto>builder()
                .data(dtos)
                .currentPage(pageRes.getNumber())
                .pageSize(pageRes.getSize())
                .totalItems(pageRes.getTotalElements())
                .totalPages(pageRes.getTotalPages())
                .build();
    }

    @Override
    public List<ResourceEntity> getAllResources() {
        return resourceRepo.findAll();
    }

    @Override
    public List<ResourceWithPermDto> getResourcesByRole(Integer roleId) {
        // Đảm bảo vai trò tồn tại trước khi truy vấn
        if (!roleRepo.existsById(roleId)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy role ID " + roleId);
        }

        // [TỐI ƯU] Sử dụng phương thức mới để chỉ lấy các quyền cần thiết
        List<PermissionEntity> permissions = permRepo.findAllByRoleId(roleId);

        // Gom nhóm các quyền theo tài nguyên (resource) trong bộ nhớ
        Map<ResourceEntity, List<PermissionEntity>> grouped = permissions.stream()
                .collect(Collectors.groupingBy(PermissionEntity::getResource));

        // Ánh xạ sang DTO
        return grouped.entrySet().stream()
                .map(entry -> new ResourceWithPermDto(
                        entry.getKey().getId(),
                        entry.getKey().getCode(),
                        entry.getKey().getDescription(),
                        entry.getValue().stream()
                                .map(this::toDto)
                                .collect(Collectors.toSet())
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true) // Quan trọng: Đảm bảo các truy vấn diễn ra trong cùng một transaction
    public ResourceWithPermissionDto getResourcesByUser(Integer userId) {
        // [TỐI ƯU - Bước 1] Lấy User và các quyền trực tiếp
        UserEntity user = userRepo.findByIdWithDirectPermissions(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND, "Không tìm thấy user ID " + userId));

        // [TỐI ƯU - Bước 2] Lấy các vai trò cùng với quyền của chúng trong một truy vấn riêng
        Set<RoleEntity> userRolesWithPermissions = userRepo.findRolesWithPermissions(user.getRoles());
        user.setRoles(userRolesWithPermissions);

        Set<RoleWithResourceDto> roleWithResources = user.getRoles().stream()
                .map(role -> {
                    List<ResourceWithPermDto> roleResources = role.getPermissions().stream()
                            .collect(Collectors.groupingBy(PermissionEntity::getResource))
                            .entrySet().stream()
                            .map(entry -> {
                                ResourceEntity res = entry.getKey();
                                Set<PermissionDto> permsOfThisResource = entry.getValue().stream()
                                        .map(this::toDto)
                                        .collect(Collectors.toSet());
                                return new ResourceWithPermDto(
                                        res.getId(), res.getCode(), res.getDescription(), permsOfThisResource
                                );
                            })
                            .collect(Collectors.toList());
                    return new RoleWithResourceDto(role.getId(), role.getName(), roleResources);
                })
                .collect(Collectors.toSet());

        Set<ResourceWithPermDto2> directResourcePerms = user.getUserPermissions().stream()
                .collect(Collectors.groupingBy(up -> up.getPermission().getResource()))
                .entrySet().stream()
                .map(entry -> {
                    ResourceEntity res = entry.getKey();
                    Set<PermissionForUserDto> permsForUser = entry.getValue().stream()
                            .map(up -> {
                                PermissionEntity p = up.getPermission();
                                Long expirationMillis = (up.getExpiresAt() == null) ? null : CommonUtil.parseLocalDateTimeToLong(up.getExpiresAt());
                                Long createdAtMillis = CommonUtil.parseLocalDateTimeToLong(up.getCreatedAt());
                                return new PermissionForUserDto(
                                        p.getResource().getCode(), p.getResource().getDescription(),
                                        p.getOperation().name(), expirationMillis,
                                        up.getCreatedBy(), createdAtMillis
                                );
                            })
                            .collect(Collectors.toSet());
                    return new ResourceWithPermDto2(res.getId(), res.getCode(), res.getDescription(), permsForUser);
                })
                .collect(Collectors.toSet());

        return new ResourceWithPermissionDto(userId, user.getUsername(), roleWithResources, directResourcePerms);
    }

    @Override
    public List<RoleDtoForDropdown> getAllRolesForDropdown() {
        return roleRepo.findByIsDeletedFalse().stream()
                .map(role -> new RoleDtoForDropdown(role.getId(), role.getName()))
                .collect(Collectors.toList());
    }





}
