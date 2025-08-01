//package com.chp.chpers.service;
//
//import com.chp.chpers.common.constant.ErrorEnum;
//import com.chp.chpers.common.constant.OpEnum;
//import com.chp.chpers.common.event.cache.RolePermissionsChangedEvent;
//import com.chp.chpers.common.exception.APIException;
//import com.chp.chpers.dto.AuthzDTO.*;
//import com.chp.chpers.entity.*;
//import com.chp.chpers.model.PaginatedResponse;
//import com.chp.chpers.repository.*;
//import com.chp.chpers.config.cache.PermissionCacheService;
//import com.chp.chpers.service.impl.AuthzServiceImpl;
//import com.chp.chpers.util.CommonUtils;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.modelmapper.ModelMapper;
//import org.mockito.*;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.context.ApplicationEventPublisher;
//import org.springframework.data.domain.PageRequest;
//import org.springframework.data.jpa.domain.Specification;
//
//import java.util.*;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//@ExtendWith(MockitoExtension.class)
//class AuthzServiceImplTest {
//
//    @InjectMocks
//    private AuthzServiceImpl authzService;
//
//    @Mock
//    private UserRepository userRepo;
//    @Mock
//    private RoleRepository roleRepo;
//    @Mock
//    private PermissionRepository permRepo;
//    @Mock
//    private ResourceRepository resourceRepo;
//    @Mock
//    private ModelMapper mapper;
//    @Mock
//    private PermissionCacheService permCache;
//    @Mock
//    private UserRoleLogRepository userRoleLogRepo;
//    @Mock
//    private RolePermissionLogRepository rolePermLogRepo;
//    @Mock
//    private ApplicationEventPublisher eventPublisher;
//    // Common entities for reuse
//    private PermissionEntity permissionEntity;
//    private RoleEntity roleEntity;
//    private UserEntity userEntity;
//
//    @BeforeEach
//    void setup() {
//        // ResourceEntity
//        ResourceEntity resourceEntity = new ResourceEntity();
//        resourceEntity.setId(1);
//        resourceEntity.setCode("resourceCode");
//        resourceEntity.setDescription("Resource Description");
//
//        // PermissionEntity
//        permissionEntity = new PermissionEntity();
//        permissionEntity.setId(1);
//        permissionEntity.setOperation(OpEnum.READ);
//        permissionEntity.setResource(resourceEntity);
//
//        // RoleEntity
//        roleEntity = new RoleEntity();
//        roleEntity.setId(1);
//        roleEntity.setName("ROLE_USER");
//        roleEntity.setDescription("Role Description");
//        roleEntity.setPermissions(new HashSet<>());
//        roleEntity.getPermissions().add(permissionEntity);
//        roleEntity.setUsers(new HashSet<>());
//
//        // UserEntity
//        userEntity = new UserEntity();
//        userEntity.setId(1);
//        userEntity.setUsername("user1");
//        userEntity.setRoles(new HashSet<>());
//        userEntity.setUserPermissions(new HashSet<>());
//
//        UserPermissionEntity userPermissionEntity = new UserPermissionEntity();
//        userPermissionEntity.setUser(userEntity);
//        userPermissionEntity.setPermission(permissionEntity);
//    }
//    // ================== createPermission ==================
//    // Trường hợp permission đã tồn tại => ném lỗi
//    @Test
//    void createPermission_whenDuplicate_thenThrowException() {
//        CreatePermissionRequest req = new CreatePermissionRequest("resourceCode", OpEnum.READ, "desc");
//        when(permRepo.existsByResourceAndOp("resourceCode", OpEnum.READ)).thenReturn(true);
//
//        APIException ex = assertThrows(APIException.class,
//                () -> authzService.createPermission(req));
//        assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
//    }
//
//    // Tạo permission khi resource chưa tồn tại => tạo mới resource
//    @Test
//    void createPermission_whenResourceNotExist_thenCreateNewResource() {
//        CreatePermissionRequest req = new CreatePermissionRequest("resourceCode", OpEnum.READ, "desc");
//
//        when(permRepo.existsByResourceAndOp("resourceCode", OpEnum.READ)).thenReturn(false);
//        when(resourceRepo.findByCode("resourceCode")).thenReturn(Optional.empty());
//
//        ResourceEntity newResource = new ResourceEntity();
//        newResource.setCode("resourceCode");
//        newResource.setDescription("resourceCode");
//        when(resourceRepo.save(any(ResourceEntity.class))).thenReturn(newResource);
//
//        PermissionEntity savedPermission = new PermissionEntity();
//        savedPermission.setId(1);
//        savedPermission.setResource(newResource);
//        savedPermission.setOperation(OpEnum.READ);
//
//        when(permRepo.save(any(PermissionEntity.class))).thenReturn(savedPermission);
//        when(mapper.map(any(PermissionEntity.class), eq(PermissionDto.class)))
//                .thenReturn(new PermissionDto("resourceCode", "READ"));
//        PermissionDto dto = authzService.createPermission(req);
//
//        assertNotNull(dto);
//        verify(permRepo).save(any(PermissionEntity.class));
//    }
//
//    // ================== updatePermission ==================
//    // Khi cập nhật permission không tồn tại => ném lỗi
//    @Test
//    void updatePermission_whenPermissionNotFound_thenThrow() {
//        UpdatePermissionRequest req = new UpdatePermissionRequest(1, "desc");
//        when(permRepo.findById(1)).thenReturn(Optional.empty());
//
//        APIException ex = assertThrows(APIException.class,
//                () -> authzService.updatePermission(req));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Khi tồn tại permission => cập nhật mô tả
//    @Test
//    void updatePermission_whenPermissionExists_thenUpdate() {
//        UpdatePermissionRequest req = new UpdatePermissionRequest(1, "new desc");
//        when(permRepo.findById(1)).thenReturn(Optional.of(permissionEntity));
//        when(mapper.map(permissionEntity, PermissionDto.class)).thenReturn(new PermissionDto("resourceCode", "READ"));
//        when(permRepo.save(permissionEntity)).thenReturn(permissionEntity);
//
//        PermissionDto dto = authzService.updatePermission(req);
//
//        assertNotNull(dto);
//        assertEquals(OpEnum.READ, permissionEntity.getOperation());
//        verify(permRepo).save(permissionEntity);
//    }
//
//    // ================== deletePermission ==================
//    // Nếu không tìm thấy permission => lỗi
//    @Test
//    void deletePermission_whenPermissionNotFound_thenThrow() {
//        when(permRepo.findById(1)).thenReturn(Optional.empty());
//        APIException ex = assertThrows(APIException.class,
//                () -> authzService.deletePermission(1));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Trường hợp permission theo role => ném lỗi
//    @Test
//    void deletePermission_whenPermissionHasRoles_thenThrow() {
//        permissionEntity.getRoles().add(roleEntity);
//        when(permRepo.findById(1)).thenReturn(Optional.of(permissionEntity));
//
//        APIException ex = assertThrows(APIException.class,
//                () -> authzService.deletePermission(1));
//        assertEquals(ErrorEnum.OPERATION_NOT_ALLOWED.getCode(), ex.getErrorCode());
//    }
//
//
//    @Test
//    void deletePermission_whenValid_thenDelete() {
//        when(permRepo.findById(1)).thenReturn(Optional.of(permissionEntity));
//
//        authzService.deletePermission(1);
//
//        verify(permRepo).delete(permissionEntity);
//    }
//
//
//    // ================== assignRole ==================
//    // Trường hợp role đã tồn tại => ném lỗi
//    @Test
//    void assignRole_whenUserAlreadyHasRole_thenThrow() {
//        AssignRoleRequest req = new AssignRoleRequest(1, 1);
//
//        userEntity.getRoles().add(roleEntity);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//
//        APIException ex = assertThrows(APIException.class,
//                () -> authzService.assignRole(req));
//        assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
//    }
//
//    // Trường hợp role chưa tồn tại => thêm
//    @Test
//    void assignRole_whenValid_thenAssignAndCache() {
//        AssignRoleRequest req = new AssignRoleRequest(1, 1);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        when(userRepo.save(userEntity)).thenReturn(userEntity);
//
//        authzService.assignRole(req);
//
//        assertTrue(userEntity.getRoles().contains(roleEntity));
//        verify(userRepo).save(userEntity);
//        verify(permCache).clearPermissionsForUser(1);
//    }
//
//    // Trường hợp role đã tồn tại => ném lỗi
//    @Test
//    void assignRole_whenRoleAlreadyExists_thenThrowException() {
//        userEntity.getRoles().add(roleEntity); // Đã có role rồi
//
//        AssignRoleRequest req = new AssignRoleRequest(1, 1);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.assignRole(req));
//
//        assertEquals("Bản ghi trùng lặp", ex.getMessage());
//    }
//
//    // =================== assignPermission =================
//    // Gán permission cho user
//    @Test
//    void assignPermission_whenUserAlreadyHasPermission_thenThrow() {
//        AssignPermissionRequest req = new AssignPermissionRequest(1, 1, OpEnum.READ, null);
//
//        // User already has this permission
//        UserPermissionEntity up = new UserPermissionEntity();
//        up.setPermission(permissionEntity);
//        userEntity.getUserPermissions().add(up);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(permRepo.findByResourceIdAndOperation(1, OpEnum.READ)).thenReturn(Optional.of(permissionEntity));
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.assignPermission(req));
//        assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
//    }
//
//    // Gán permission cho user khi chưa có
//    @Test
//    void assignPermission_whenValid_thenAssign() {
//        AssignPermissionRequest req = new AssignPermissionRequest(1, 1, OpEnum.READ, null);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(permRepo.findByResourceIdAndOperation(1, OpEnum.READ)).thenReturn(Optional.of(permissionEntity));
//        when(userRepo.save(userEntity)).thenReturn(userEntity);
//
//        authzService.assignPermission(req);
//
//        assertTrue(userEntity.getUserPermissions().stream()
//                .anyMatch(up -> up.getPermission().equals(permissionEntity)));
//        verify(userRepo).save(userEntity);
//    }
//
//    // ================== revokePermission =================
//    // Thu hồi permission khi user có đúng quyền đó
//    @Test
//    void revokePermission_whenUserDoesNotHavePermission_thenThrow() {
//        PermissionRequest req = new PermissionRequest(1, 1, OpEnum.READ);
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(permRepo.findByResourceIdAndOperation(req.resourceId(), req.operation()))
//                .thenReturn(Optional.of(permissionEntity));
//        APIException ex = assertThrows(APIException.class,
//                () -> authzService.revokePermission(req));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Thu hồi permission khi user có đúng quyền đó
//    @Test
//    void revokePermission_whenValid_thenRevoke() {
//        PermissionRequest req = new PermissionRequest(1, 1, OpEnum.READ);
//        UserPermissionEntity up = new UserPermissionEntity();
//        up.setPermission(permissionEntity);
//        userEntity.getUserPermissions().add(up);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(permRepo.findByResourceIdAndOperation(req.resourceId(), req.operation()))
//                .thenReturn(Optional.of(permissionEntity));
//        when(userRepo.save(userEntity)).thenReturn(userEntity);
//
//        authzService.revokePermission(req);
//
//        assertEquals(0, userEntity.getUserPermissions().size());
//        verify(userRepo).save(userEntity);
//    }
//    @Test
//    void revokePermission_whenPermissionNotFound_thenThrowWithCorrectMessage() {
//        PermissionRequest req = new PermissionRequest(1, 1, OpEnum.READ);
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(permRepo.findByResourceIdAndOperation(req.resourceId(), req.operation()))
//                .thenReturn(Optional.empty());
//
//        APIException ex = assertThrows(APIException.class,
//                () -> authzService.revokePermission(req));
//        assertEquals("Tài nguyên không tồn tại", ex.getMessage());
//    }
//
//
//    // ================== deleteRole =================
//    @Test
//    void deleteRole_whenNotFound_thenThrow() {
//        when(roleRepo.findById(99)).thenReturn(Optional.empty());
//        assertThrows(APIException.class, () -> authzService.deleteRole(99));
//    }
//    @Test
//    void deleteRole_whenRoleIsAlreadyDeleted_thenRestore() {
//        roleEntity.setIsDeleted(true);
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//
//        authzService.deleteRole(1);
//
//        assertFalse(roleEntity.getIsDeleted());
//        verify(roleRepo).save(roleEntity);
//    }
//
//    @Test
//    void deleteRole_whenRoleHasUsers_thenThrow() {
//        roleEntity.getUsers().add(new UserEntity());
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//
//        assertThrows(APIException.class, () -> authzService.deleteRole(1));
//    }
//
//    @Test
//    void deleteRole_success() {
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        authzService.deleteRole(1);
//        verify(roleRepo).save(roleEntity);
//    }
//
//    // ================== getPermission ==================
//    // Permission tồn tại
//    @Test
//    void getPermission_whenExists_thenReturnDto() {
//        when(permRepo.findById(1)).thenReturn(Optional.of(permissionEntity));
//        when(mapper.map(permissionEntity, PermissionDto.class))
//                .thenReturn(new PermissionDto("resourceCode", "READ")); // <-- Add this line
//        PermissionDto dto = authzService.getPermission(1);
//        assertNotNull(dto);
//        verify(permRepo).findById(1);
//    }
//
//    // Permission không tồn tại
//    @Test
//    void getPermission_whenNotFound_thenThrowException() {
//        when(permRepo.findById(99)).thenReturn(Optional.empty());
//        APIException ex = assertThrows(APIException.class, () -> authzService.getPermission(99));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // ================== createRole ==================
//    // Role đã tồn tại
//    @Test
//    void createRole_whenDuplicate_thenThrowException() {
//        CreateRoleRequest req = new CreateRoleRequest("ROLE_USER", "desc");
//        when(roleRepo.findByName("ROLE_USER")).thenReturn(Optional.of(new RoleEntity()));
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.createRole(req));
//        assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
//    }
//
//    // Role chưa tồn tại => tạo mới
//    @Test
//    void createRole_whenValid_thenCreateAndReturnDto() {
//        CreateRoleRequest req = new CreateRoleRequest("ROLE_USER", "desc");
//        when(roleRepo.findByName("ROLE_USER")).thenReturn(Optional.empty());
//
//        RoleEntity savedRole = new RoleEntity();
//        savedRole.setId(1);
//        savedRole.setName("ROLE_USER");
//        savedRole.setDescription("desc");
//        when(roleRepo.save(any(RoleEntity.class))).thenReturn(savedRole);
//
//        RoleDto roleDto = new RoleDto(1, "ROLE_USER", "desc");
//        when(mapper.map(savedRole, RoleDto.class)).thenReturn(roleDto);
//
//        RoleDto dto = authzService.createRole(req);
//
//        assertNotNull(dto);
//        verify(roleRepo).save(any(RoleEntity.class));
//    }
//
//    // ================== updateRole ==================
//    //Role không tồn tại
//    @Test
//    void updateRole_whenRoleNotFound_thenThrowException() {
//        UpdateRoleRequest req = new UpdateRoleRequest(99, "NEW_ROLE", "new desc");
//        when(roleRepo.findById(99)).thenReturn(Optional.empty());
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.updateRole(req));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Role tồn tại => cập nhật
//    @Test
//    void updateRole_whenRoleExists_thenUpdateAndReturnDto() {
//        UpdateRoleRequest req = new UpdateRoleRequest(1, "NEW_ROLE", "new desc");
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        when(roleRepo.save(roleEntity)).thenReturn(roleEntity);
//
//        RoleDto roleDto = new RoleDto(1, "NEW_ROLE", "new desc");
//        when(mapper.map(roleEntity, RoleDto.class)).thenReturn(roleDto);
//
//        RoleDto dto = authzService.updateRole(req);
//
//        assertNotNull(dto);
//        assertEquals("NEW_ROLE", roleEntity.getName());
//        assertEquals("new desc", roleEntity.getDescription());
//        verify(roleRepo).save(roleEntity);
//    }
//
//    // ================== getRole ==================
//    // Role tồn tại
//    @Test
//    void getRole_whenExists_thenReturnDto() {
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        RoleDto roleDto = new RoleDto(1, "ROLE_USER", "desc");
//        when(mapper.map(roleEntity, RoleDto.class)).thenReturn(roleDto);
//
//        RoleDto dto = authzService.getRole(1);
//
//        assertNotNull(dto);
//        verify(roleRepo).findById(1);
//    }
//
//    // Role không tồn tại
//    @Test
//    void getRole_whenNotFound_thenThrowException() {
//        when(roleRepo.findById(99)).thenReturn(Optional.empty());
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.getRole(99));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // ================== getAllRoles ==================
//    @Test
//    void getAllRoles_whenRolesExist_thenReturnDtoList() {
//        RoleEntity role1 = new RoleEntity();
//        role1.setId(1);
//        role1.setName("ROLE_USER");
//        role1.setDescription("desc");
//        role1.setIsDeleted(false);
//
//        List<RoleEntity> roles = List.of(role1);
//        when(roleRepo.findByIsDeletedFalse()).thenReturn(roles);
//
//        RoleDtoForList dto = new RoleDtoForList(1, "ROLE_USER", "desc", null, null, null);
//        when(mapper.map(role1, RoleDtoForList.class)).thenReturn(dto);
//
//        List<RoleDtoForList> result = authzService.getAllRoles();
//
//        assertEquals(1, result.size());
//        assertEquals("ROLE_USER", result.get(0).name());
//        verify(roleRepo).findByIsDeletedFalse();
//    }
//
//    //=================== getAllRoles2 ==================
//    @Test
//    void getAllRoles2_whenRolesExist_thenReturnDtoList() {
//        RoleEntity role1 = new RoleEntity();
//        role1.setId(1);
//        role1.setName("ROLE_USER");
//        role1.setDescription("desc");
//
//        List<RoleEntity> roles = List.of(role1);
//        when(roleRepo.findAll()).thenReturn(roles);
//
//        RoleDtoForList dto = new RoleDtoForList(1, "ROLE_USER", "desc", null, null, null);
//        when(mapper.map(role1, RoleDtoForList.class)).thenReturn(dto);
//
//        List<RoleDtoForList> result = authzService.getAllRoles2();
//
//        assertEquals(1, result.size());
//        assertEquals("ROLE_USER", result.get(0).name());
//        verify(roleRepo).findAll();
//    }
//
//    // =================== addPermissionsToRole ==================
//    // Role không tồn tại
//    @Test
//    void addPermissionsToRole_whenRoleNotFound_thenThrowException() {
//        RolePermissisonRequest req = new RolePermissisonRequest(99, 1, OpEnum.READ);
//        when(roleRepo.findById(99)).thenReturn(Optional.empty());
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.addPermissionsToRole(req));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Permission không tồn tại
//    @Test
//    void addPermissionsToRole_whenPermissionNotFound_thenThrowException() {
//        RolePermissisonRequest req = new RolePermissisonRequest(1, 99, OpEnum.READ);
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        when(permRepo.findByResourceIdAndOperation(99, OpEnum.READ)).thenReturn(Optional.empty());
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.addPermissionsToRole(req));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Thêm permission vào role thành công
//    @Test
//    void addPermissionsToRole_whenValid_thenAddAndLog() {
//        RolePermissisonRequest req = new RolePermissisonRequest(1, 1, OpEnum.READ);
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        when(permRepo.findByResourceIdAndOperation(1, OpEnum.READ)).thenReturn(Optional.of(permissionEntity));
//        when(rolePermLogRepo.save(any())).thenReturn(null);
//        when(roleRepo.save(roleEntity)).thenReturn(roleEntity);
//
//        authzService.addPermissionsToRole(req);
//
//        assertTrue(roleEntity.getPermissions().contains(permissionEntity));
//        verify(rolePermLogRepo).save(any());
//        verify(roleRepo).save(roleEntity);
//        verify(eventPublisher).publishEvent(any(RolePermissionsChangedEvent.class));
//    }
//
//    // ================== revokeRole ==================
//    // User đang cố gắng thu hồi vai trò của chính mình
//    @Test
//    void revokeRole_whenUserIsCurrentUser_thenThrowException() {
//        AssignRoleRequest req = new AssignRoleRequest(1, 1);
//        userEntity.getRoles().add(roleEntity);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        // Mock CommonUtils.getCurrentUserId() to return 1
//        try (MockedStatic<CommonUtils> utils = mockStatic(CommonUtils.class)) {
//            utils.when(CommonUtils::getCurrentUserId).thenReturn(1);
//
//            APIException ex = assertThrows(APIException.class, () -> authzService.revokeRole(req));
//            assertEquals(ErrorEnum.OPERATION_NOT_ALLOWED.getCode(), ex.getErrorCode());
//        }
//    }
//
//    // User không có vai trò cần thu hồi
//    @Test
//    void revokeRole_whenUserDoesNotHaveRole_thenThrowException() {
//        AssignRoleRequest req = new AssignRoleRequest(1, 1);
//        // userEntity.getRoles() is empty
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        try (MockedStatic<CommonUtils> utils = mockStatic(CommonUtils.class)) {
//            utils.when(CommonUtils::getCurrentUserId).thenReturn(2);
//
//            APIException ex = assertThrows(APIException.class, () -> authzService.revokeRole(req));
//            assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//        }
//    }
//
//    // Thu hồi vai trò thành công
//    @Test
//    void revokeRole_whenValid_thenRevokeAndLog() {
//        AssignRoleRequest req = new AssignRoleRequest(1, 1);
//        userEntity.getRoles().add(roleEntity);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        when(userRepo.save(userEntity)).thenReturn(userEntity);
//        try (MockedStatic<CommonUtils> utils = mockStatic(CommonUtils.class)) {
//            utils.when(CommonUtils::getCurrentUserId).thenReturn(2);
//            utils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
//
//            authzService.revokeRole(req);
//
//            assertFalse(userEntity.getRoles().contains(roleEntity));
//            verify(userRoleLogRepo).save(any());
//            verify(userRepo).save(userEntity);
//            verify(permCache).clearPermissionsForUser(1);
//        }
//    }
//
//    // ================== revokePermissionFromRole ==================
//    // Role không tồn tại
//    @Test
//    void revokePermissionFromRole_whenRoleNotFound_thenThrowException() {
//        RolePermissisonRequest req = new RolePermissisonRequest(99, 1, OpEnum.READ);
//        when(roleRepo.findById(99)).thenReturn(Optional.empty());
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.revokePermissionFromRole(req));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Permission không tồn tại
//    @Test
//    void revokePermissionFromRole_whenPermissionNotFound_thenThrowException() {
//        RolePermissisonRequest req = new RolePermissisonRequest(1, 99, OpEnum.READ);
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        when(permRepo.findByResourceIdAndOperation(99, OpEnum.READ)).thenReturn(Optional.empty());
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.revokePermissionFromRole(req));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Role không có permission cần thu hồi
//    @Test
//    void revokePermissionFromRole_whenRoleDoesNotHavePermission_thenThrowException() {
//        RolePermissisonRequest req = new RolePermissisonRequest(1, 1, OpEnum.READ);
//        roleEntity.getPermissions().clear(); // Remove all permissions
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        when(permRepo.findByResourceIdAndOperation(1, OpEnum.READ)).thenReturn(Optional.of(permissionEntity));
//
//        APIException ex = assertThrows(APIException.class, () -> authzService.revokePermissionFromRole(req));
//        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
//    }
//
//    // Thu hồi permission thành công
//    @Test
//    void revokePermissionFromRole_whenValid_thenRevokeAndLog() {
//        RolePermissisonRequest req = new RolePermissisonRequest(1, 1, OpEnum.READ);
//        roleEntity.getPermissions().add(permissionEntity);
//        permissionEntity.getRoles().add(roleEntity);
//
//        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
//        when(permRepo.findByResourceIdAndOperation(1, OpEnum.READ)).thenReturn(Optional.of(permissionEntity));
//        when(rolePermLogRepo.save(any())).thenReturn(null);
//        when(roleRepo.save(roleEntity)).thenReturn(roleEntity);
//
//        try (MockedStatic<CommonUtils> utils = mockStatic(CommonUtils.class)) {
//            utils.when(CommonUtils::getCurrentUserName).thenReturn("admin");
//
//            authzService.revokePermissionFromRole(req);
//
//            assertFalse(roleEntity.getPermissions().contains(permissionEntity));
//            verify(rolePermLogRepo).save(any());
//            verify(roleRepo).save(roleEntity);
//            verify(eventPublisher).publishEvent(any(RolePermissionsChangedEvent.class));
//
//        }
//    }
//
//    // ================== getUserPermissions ==================
//    @Test
//    void getUserPermissions_whenUserHasRolesWithPermissions_thenReturnPermissionDtos() {
//        userEntity = new UserEntity();
//        userEntity.setId(1);
//        roleEntity = new RoleEntity();
//        permissionEntity = new PermissionEntity();
//        permissionEntity.setId(1);
//
//        // Link permission to role
//        roleEntity.getPermissions().add(permissionEntity);
//        // Link role to user
//        userEntity.getRoles().add(roleEntity);
//        // userEntity already has roleEntity with permissionEntity in setup()
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(mapper.map(permissionEntity, PermissionDto.class))
//                .thenReturn(new PermissionDto("resourceCode", "READ"));
//
//        List<PermissionDto> result = authzService.getUserPermissions(1);
//
//        assertEquals(1, result.size());
//        assertEquals("resourceCode", result.get(0).resource());
//        verify(userRepo).findById(1);
//    }
//
//    // ================== getUserRoles ===================
//    // Trường hợp user không có role nào
//    @Test
//    void getUserRoles_whenUserHasRoles_thenReturnRoleDtos() {
//        // Setup: user has a role
//        userEntity.getRoles().add(roleEntity);
//
//        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
//        when(mapper.map(roleEntity, RoleDto.class))
//                .thenReturn(new RoleDto(1, "ROLE_USER", "desc"));
//
//        List<RoleDto> result = authzService.getUserRoles(1);
//
//        assertEquals(1, result.size());
//        assertEquals("ROLE_USER", result.get(0).name());
//        verify(userRepo).findById(1);
//    }
//
//    // ===================== getPermissions =====================
//    // Trường hợp không có permission nào
//    @Test
//    void getPermissions_withFiltersAndSorting_shouldReturnPaginatedResponse() {
//        // Arrange
//        ResourceEntity resource = new ResourceEntity();
//        resource.setId(1);
//        resource.setCode("USER");
//        resource.setDescription("User Resource");
//
//        PermissionEntity perm = new PermissionEntity();
//        perm.setId(1);
//        perm.setResource(resource);
//        perm.setOperation(OpEnum.READ);
//        perm.setName("USER:READ");
//
//        org.springframework.data.domain.Page<PermissionEntity> page =
//                new org.springframework.data.domain.PageImpl<>(List.of(perm), PageRequest.of(0, 10), 1);
//
//        when(permRepo.findAll(any(Specification.class), any(org.springframework.data.domain.Pageable.class)))
//                .thenReturn(page);
//
//        // Act
//        PaginatedResponse<PermissionDto> result = authzService.getPermissions(
//                0, 10, "name", "asc", "USER", OpEnum.READ, "user"
//        );
//
//        // Assert
//        assertEquals(1, result.getData().size());
//        assertEquals("USER", result.getData().get(0).resource());
//        assertEquals("READ", result.getData().get(0).operation());
//        assertEquals(1, result.getTotalItems());
//        assertEquals(1, result.getTotalPages());
//        assertEquals(0, result.getCurrentPage());
//        assertEquals(10, result.getPageSize());
//        verify(permRepo).findAll(any(Specification.class), any(org.springframework.data.domain.Pageable.class));
//    }
//
//    // Trường hợp không có permission nào với null filters và sort
//    @Test
//    void getPermissions_withNullFiltersAndDescSort_shouldReturnPaginatedResponse() {
//        // Arrange
//        ResourceEntity resource = new ResourceEntity();
//        resource.setId(2);
//        resource.setCode("PROJECT");
//        resource.setDescription("Project Resource");
//
//        PermissionEntity perm = new PermissionEntity();
//        perm.setId(2);
//        perm.setResource(resource);
//        perm.setOperation(OpEnum.CREATE);
//        perm.setName("PROJECT:CREATE");
//
//        // Use page index 0 for first page (Spring Data is zero-based)
//        org.springframework.data.domain.Page<PermissionEntity> page =
//                new org.springframework.data.domain.PageImpl<>(List.of(perm), PageRequest.of(0, 5), 1);
//
//        when(permRepo.findAll(any(Specification.class), any(org.springframework.data.domain.Pageable.class)))
//                .thenReturn(page);
//
//        // Act
//        PaginatedResponse<PermissionDto> result = authzService.getPermissions(
//                0, 5, "id", "desc", null, null, null
//        );
//
//        // Assert
//        assertEquals(1, result.getData().size());
//        assertEquals("PROJECT", result.getData().get(0).resource());
//        assertEquals("CREATE", result.getData().get(0).operation());
//        assertEquals(1, result.getTotalItems());
//        assertEquals(1, result.getTotalPages());
//        assertEquals(0, result.getCurrentPage());
//        assertEquals(5, result.getPageSize());
//        verify(permRepo).findAll(any(Specification.class), any(org.springframework.data.domain.Pageable.class));
//    }
//
//    // ===================== getAllResources =====================
//    // Trường hợp có resources
//    @Test
//    void getAllResources_whenResourcesExist_thenReturnResourceList() {
//        // Arrange
//        ResourceEntity resource1 = new ResourceEntity();
//        resource1.setId(1);
//        resource1.setCode("USER");
//        resource1.setDescription("User Resource");
//
//        ResourceEntity resource2 = new ResourceEntity();
//        resource2.setId(2);
//        resource2.setCode("PROJECT");
//        resource2.setDescription("Project Resource");
//
//        List<ResourceEntity> resources = List.of(resource1, resource2);
//        when(resourceRepo.findAll()).thenReturn(resources);
//
//        // Act
//        List<ResourceEntity> result = authzService.getAllResources();
//
//        // Assert
//        assertEquals(2, result.size());
//        assertEquals("USER", result.get(0).getCode());
//        assertEquals("PROJECT", result.get(1).getCode());
//        verify(resourceRepo).findAll();
//    }
//
//    // ======================= getResourcesByRole =====================
//    // Trường hợp role có permissions => trả về danh sách resources với permissions
//    @Test
//    void getResourcesByRole_whenRoleHasPermissions_thenReturnGroupedResourcesWithPerms() {
//        // Arrange
//        int roleId = 1;
//
//        ResourceEntity resource1 = new ResourceEntity();
//        resource1.setId(10);
//        resource1.setCode("USER");
//        resource1.setDescription("User Resource");
//
//        ResourceEntity resource2 = new ResourceEntity();
//        resource2.setId(20);
//        resource2.setCode("PROJECT");
//        resource2.setDescription("Project Resource");
//
//        PermissionEntity perm1 = new PermissionEntity();
//        perm1.setId(100);
//        perm1.setResource(resource1);
//        perm1.setOperation(OpEnum.READ);
//
//        PermissionEntity perm2 = new PermissionEntity();
//        perm2.setId(101);
//        perm2.setResource(resource1);
//        perm2.setOperation(OpEnum.UPDATE);
//
//        PermissionEntity perm3 = new PermissionEntity();
//        perm3.setId(102);
//        perm3.setResource(resource2);
//        perm3.setOperation(OpEnum.CREATE);
//
//        RoleEntity role = new RoleEntity();
//        role.setId(roleId);
//        role.getPermissions().addAll(Set.of(perm1, perm2, perm3));
//
//        when(roleRepo.findById(roleId)).thenReturn(Optional.of(role));
//        // Mock toDto for each permission
//        when(mapper.map(eq(perm1), eq(PermissionDto.class))).thenReturn(new PermissionDto("USER", "READ"));
//        when(mapper.map(eq(perm2), eq(PermissionDto.class))).thenReturn(new PermissionDto("USER", "UPDATE"));
//        when(mapper.map(eq(perm3), eq(PermissionDto.class))).thenReturn(new PermissionDto("PROJECT", "CREATE"));
//
//        // Act
//        List<ResourceWithPermDto> result = authzService.getResourcesByRole(roleId);
//
//        // Assert
//        assertEquals(2, result.size());
//        // Check resource1 group
//        ResourceWithPermDto userRes = result.stream().filter(r -> r.code().equals("USER")).findFirst().orElse(null);
//        assertNotNull(userRes);
//        assertEquals(2, userRes.permissions().size());
//        assertTrue(userRes.permissions().stream().anyMatch(p -> p.operation().equals("READ")));
//        assertTrue(userRes.permissions().stream().anyMatch(p -> p.operation().equals("UPDATE")));
//        // Check resource2 group
//        ResourceWithPermDto projRes = result.stream().filter(r -> r.code().equals("PROJECT")).findFirst().orElse(null);
//        assertNotNull(projRes);
//        assertEquals(1, projRes.permissions().size());
//        assertTrue(projRes.permissions().stream().anyMatch(p -> p.operation().equals("CREATE")));
//        verify(roleRepo).findById(roleId);
//    }
//
//    //=================== getResourcesByUser ==================
//    // Trường hợp user có roles với permissions => trả về danh sách resources với permissions
//    @Test
//    void getResourcesByUser_whenUserHasRolesWithPermissions_thenReturnGroupedResourcesWithPerms() {
//        // Arrange
//        int userId = 1;
//
//        ResourceEntity resource1 = new ResourceEntity();
//        resource1.setId(10);
//        resource1.setCode("USER");
//        resource1.setDescription("User Resource");
//
//        ResourceEntity resource2 = new ResourceEntity();
//        resource2.setId(20);
//        resource2.setCode("PROJECT");
//        resource2.setDescription("Project Resource");
//
//        PermissionEntity perm1 = new PermissionEntity();
//        perm1.setId(100);
//        perm1.setResource(resource1);
//        perm1.setOperation(OpEnum.READ);
//
//        PermissionEntity perm2 = new PermissionEntity();
//        perm2.setId(101);
//        perm2.setResource(resource1);
//        perm2.setOperation(OpEnum.UPDATE);
//
//        PermissionEntity perm3 = new PermissionEntity();
//        perm3.setId(102);
//        perm3.setResource(resource2);
//        perm3.setOperation(OpEnum.CREATE);
//
//        RoleEntity role = new RoleEntity();
//        role.setId(1);
//        role.getPermissions().addAll(Set.of(perm1, perm2, perm3));
//
//        UserEntity user = new UserEntity();
//        user.setId(userId);
//        user.getRoles().add(role);
//
//        when(userRepo.findById(userId)).thenReturn(Optional.of(user));
//        when(mapper.map(eq(perm1), eq(PermissionDto.class))).thenReturn(new PermissionDto("USER", "READ"));
//        when(mapper.map(eq(perm2), eq(PermissionDto.class))).thenReturn(new PermissionDto("USER", "UPDATE"));
//        when(mapper.map(eq(perm3), eq(PermissionDto.class))).thenReturn(new PermissionDto("PROJECT", "CREATE"));
//
//        // Act
//        ResourceWithPermissionDto result = authzService.getResourcesByUser(userId);
//
//        // Assert
//        assertNotNull(result);
//        assertEquals(1, result.roles().size()); // Only 1 role assigned
//        RoleWithResourceDto roleDto = result.roles().iterator().next();
//        assertEquals(1, roleDto.roleId());
//        assertEquals(2, roleDto.resources().size()); // 2 resources under the role
//
//        ResourceWithPermDto userRes = roleDto.resources().stream().filter(r -> r.code().equals("USER")).findFirst().orElse(null);
//        assertNotNull(userRes);
//        assertEquals(2, userRes.permissions().size());
//
//        ResourceWithPermDto projRes = roleDto.resources().stream().filter(r -> r.code().equals("PROJECT")).findFirst().orElse(null);
//        assertNotNull(projRes);
//        assertEquals(1, projRes.permissions().size());
//
//        assertTrue(result.permissions().isEmpty());
//    }
//}
