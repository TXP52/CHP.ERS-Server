package com.chp.chpers.service;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.constant.OpEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.dto.AuthzDTO.*;
import com.chp.chpers.entity.*;
import com.chp.chpers.repository.*;
import com.chp.chpers.config.security.authz.PermissionCacheService;
import com.chp.chpers.service.impl.AuthzServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.modelmapper.ModelMapper;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthzServiceImplTest {

    @InjectMocks
    private AuthzServiceImpl authzService;

    @Mock
    private UserRepository userRepo;
    @Mock
    private RoleRepository roleRepo;
    @Mock
    private PermissionRepository permRepo;
    @Mock
    private ResourceRepository resourceRepo;
    @Mock
    private ModelMapper mapper;
    @Mock
    private PermissionCacheService permCache;
    @Mock
    private UserRoleLogRepository userRoleLogRepo;
    @Mock
    private RolePermissionLogRepository rolePermLogRepo;

    // Common entities for reuse
    private PermissionEntity permissionEntity;
    private RoleEntity roleEntity;
    private UserEntity userEntity;

    @BeforeEach
    void setup() {
        // ResourceEntity
        ResourceEntity resourceEntity = new ResourceEntity();
        resourceEntity.setId(1);
        resourceEntity.setCode("resourceCode");
        resourceEntity.setDescription("Resource Description");

        // PermissionEntity
        permissionEntity = new PermissionEntity();
        permissionEntity.setId(1);
        permissionEntity.setOperation(OpEnum.READ);
        permissionEntity.setResource(resourceEntity);

        // RoleEntity
        roleEntity = new RoleEntity();
        roleEntity.setId(1);
        roleEntity.setName("ROLE_USER");
        roleEntity.setDescription("Role Description");
        roleEntity.setPermissions(new HashSet<>());
        roleEntity.getPermissions().add(permissionEntity);
        roleEntity.setUsers(new HashSet<>());

        // UserEntity
        userEntity = new UserEntity();
        userEntity.setId(1);
        userEntity.setUsername("user1");
        userEntity.setRoles(new HashSet<>());
        userEntity.setUserPermissions(new HashSet<>());

        UserPermissionEntity userPermissionEntity = new UserPermissionEntity();
        userPermissionEntity.setUser(userEntity);
        userPermissionEntity.setPermission(permissionEntity);
    }
    // ================== createPermission ==================
    // Trường hợp permission đã tồn tại => ném lỗi
    @Test
    void createPermission_whenDuplicate_thenThrowException() {
        CreatePermissionRequest req = new CreatePermissionRequest("resourceCode", OpEnum.READ, "desc");
        when(permRepo.existsByResourceAndOp("resourceCode", OpEnum.READ)).thenReturn(true);

        APIException ex = assertThrows(APIException.class,
                () -> authzService.createPermission(req));
        assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
    }

    // Tạo permission khi resource chưa tồn tại => tạo mới resource
    @Test
    void createPermission_whenResourceNotExist_thenCreateNewResource() {
        CreatePermissionRequest req = new CreatePermissionRequest("resourceCode", OpEnum.READ, "desc");

        when(permRepo.existsByResourceAndOp("resourceCode", OpEnum.READ)).thenReturn(false);
        when(resourceRepo.findByCode("resourceCode")).thenReturn(Optional.empty());

        ResourceEntity newResource = new ResourceEntity();
        newResource.setCode("resourceCode");
        newResource.setDescription("resourceCode");
        when(resourceRepo.save(any(ResourceEntity.class))).thenReturn(newResource);

        PermissionEntity savedPermission = new PermissionEntity();
        savedPermission.setId(1);
        savedPermission.setResource(newResource);
        savedPermission.setOperation(OpEnum.READ);

        when(permRepo.save(any(PermissionEntity.class))).thenReturn(savedPermission);
        when(mapper.map(any(PermissionEntity.class), eq(PermissionDto.class)))
                .thenReturn(new PermissionDto("resourceCode", "READ"));
        PermissionDto dto = authzService.createPermission(req);

        assertNotNull(dto);
        verify(permRepo).save(any(PermissionEntity.class));
    }

    // ================== updatePermission ==================
    // Khi cập nhật permission không tồn tại => ném lỗi
    @Test
    void updatePermission_whenPermissionNotFound_thenThrow() {
        UpdatePermissionRequest req = new UpdatePermissionRequest(1, "desc");
        when(permRepo.findById(1)).thenReturn(Optional.empty());

        APIException ex = assertThrows(APIException.class,
                () -> authzService.updatePermission(req));
        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
    }

    // Khi tồn tại permission => cập nhật mô tả
    @Test
    void updatePermission_whenPermissionExists_thenUpdate() {
        UpdatePermissionRequest req = new UpdatePermissionRequest(1, "new desc");
        when(permRepo.findById(1)).thenReturn(Optional.of(permissionEntity));
        when(mapper.map(permissionEntity, PermissionDto.class)).thenReturn(new PermissionDto("resourceCode", "READ"));
        when(permRepo.save(permissionEntity)).thenReturn(permissionEntity);

        PermissionDto dto = authzService.updatePermission(req);

        assertNotNull(dto);
        assertEquals(OpEnum.READ, permissionEntity.getOperation());
        verify(permRepo).save(permissionEntity);
    }

    // ================== deletePermission ==================
    // Nếu không tìm thấy permission => lỗi
    @Test
    void deletePermission_whenPermissionNotFound_thenThrow() {
        when(permRepo.findById(1)).thenReturn(Optional.empty());
        APIException ex = assertThrows(APIException.class,
                () -> authzService.deletePermission(1));
        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
    }

    // Trường hợp permission theo role => ném lỗi
    @Test
    void deletePermission_whenPermissionHasRoles_thenThrow() {
        permissionEntity.getRoles().add(roleEntity);
        when(permRepo.findById(1)).thenReturn(Optional.of(permissionEntity));

        APIException ex = assertThrows(APIException.class,
                () -> authzService.deletePermission(1));
        assertEquals(ErrorEnum.OPERATION_NOT_ALLOWED.getCode(), ex.getErrorCode());
    }


    @Test
    void deletePermission_whenValid_thenDelete() {
        when(permRepo.findById(1)).thenReturn(Optional.of(permissionEntity));

        authzService.deletePermission(1);

        verify(permRepo).delete(permissionEntity);
    }


    // ================== assignPermission ==================
    // Trường hợp role đã tồn tại => ném lỗi
    @Test
    void assignRole_whenUserAlreadyHasRole_thenThrow() {
        AssignRoleRequest req = new AssignRoleRequest(1, 1);

        userEntity.getRoles().add(roleEntity);

        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));

        APIException ex = assertThrows(APIException.class,
                () -> authzService.assignRole(req));
        assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
    }

    // Trường hợp role chưa tồn tại => thêm
    @Test
    void assignRole_whenValid_thenAssignAndCache() {
        AssignRoleRequest req = new AssignRoleRequest(1, 1);

        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
        when(userRepo.save(userEntity)).thenReturn(userEntity);

        authzService.assignRole(req);

        assertTrue(userEntity.getRoles().contains(roleEntity));
        verify(userRepo).save(userEntity);
        verify(permCache).loadPermissionsForUser(1);
    }

    // Trường hợp role đã tồn tại => ném lỗi
    @Test
    void assignRole_whenRoleAlreadyExists_thenThrowException() {
        userEntity.getRoles().add(roleEntity); // Đã có role rồi

        AssignRoleRequest req = new AssignRoleRequest(1, 1);

        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));

        APIException ex = assertThrows(APIException.class, () -> authzService.assignRole(req));

        assertEquals("Bản ghi trùng lặp", ex.getMessage());
    }

    // ================== revokePermission =================
    // Thu hồi permission khi user có đúng quyền đó
    @Test
    void revokePermission_whenUserDoesNotHavePermission_thenThrow() {
        PermissionRequest req = new PermissionRequest(1, 1, OpEnum.READ);
        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
        when(permRepo.findByResourceIdAndOperation(req.resourceId(), req.operation()))
                .thenReturn(Optional.of(permissionEntity));
        APIException ex = assertThrows(APIException.class,
                () -> authzService.revokePermission(req));
        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
    }

    // Thu hồi permission khi user có đúng quyền đó
    @Test
    void revokePermission_whenValid_thenRevoke() {
        PermissionRequest req = new PermissionRequest(1, 1, OpEnum.READ);
        UserPermissionEntity up = new UserPermissionEntity();
        up.setPermission(permissionEntity);
        userEntity.getUserPermissions().add(up);

        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
        when(permRepo.findByResourceIdAndOperation(req.resourceId(), req.operation()))
                .thenReturn(Optional.of(permissionEntity));
        when(userRepo.save(userEntity)).thenReturn(userEntity);

        authzService.revokePermission(req);

        assertEquals(0, userEntity.getUserPermissions().size());
        verify(userRepo).save(userEntity);
    }
    @Test
    void revokePermission_whenPermissionNotFound_thenThrowWithCorrectMessage() {
        PermissionRequest req = new PermissionRequest(1, 1, OpEnum.READ);
        when(userRepo.findById(1)).thenReturn(Optional.of(userEntity));
        when(permRepo.findByResourceIdAndOperation(req.resourceId(), req.operation()))
                .thenReturn(Optional.empty());

        APIException ex = assertThrows(APIException.class,
                () -> authzService.revokePermission(req));
        assertEquals("Tài nguyên không tồn tại", ex.getMessage());
    }


    // ================== deleteRole =================
    @Test
    void deleteRole_whenNotFound_thenThrow() {
        when(roleRepo.findById(99)).thenReturn(Optional.empty());
        assertThrows(APIException.class, () -> authzService.deleteRole(99));
    }

    @Test
    void deleteRole_whenRoleHasUsers_thenThrow() {
        roleEntity.getUsers().add(new UserEntity());
        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));

        assertThrows(APIException.class, () -> authzService.deleteRole(1));
    }

    @Test
    void deleteRole_success() {
        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
        authzService.deleteRole(1);
        verify(roleRepo).save(roleEntity);
    }

    // ================== getPermission ==================
    // Permission tồn tại
    @Test
    void getPermission_whenExists_thenReturnDto() {
        when(permRepo.findById(1)).thenReturn(Optional.of(permissionEntity));
        when(mapper.map(permissionEntity, PermissionDto.class))
                .thenReturn(new PermissionDto("resourceCode", "READ")); // <-- Add this line
        PermissionDto dto = authzService.getPermission(1);
        assertNotNull(dto);
        verify(permRepo).findById(1);
    }

    // Permission không tồn tại
    @Test
    void getPermission_whenNotFound_thenThrowException() {
        when(permRepo.findById(99)).thenReturn(Optional.empty());
        APIException ex = assertThrows(APIException.class, () -> authzService.getPermission(99));
        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
    }

    // ================== createRole ==================
    // Role đã tồn tại
    @Test
    void createRole_whenDuplicate_thenThrowException() {
        CreateRoleRequest req = new CreateRoleRequest("ROLE_USER", "desc");
        when(roleRepo.findByName("ROLE_USER")).thenReturn(Optional.of(new RoleEntity()));

        APIException ex = assertThrows(APIException.class, () -> authzService.createRole(req));
        assertEquals(ErrorEnum.DUPLICATE_ENTRY.getCode(), ex.getErrorCode());
    }

    // Role chưa tồn tại => tạo mới
    @Test
    void createRole_whenValid_thenCreateAndReturnDto() {
        CreateRoleRequest req = new CreateRoleRequest("ROLE_USER", "desc");
        when(roleRepo.findByName("ROLE_USER")).thenReturn(Optional.empty());

        RoleEntity savedRole = new RoleEntity();
        savedRole.setId(1);
        savedRole.setName("ROLE_USER");
        savedRole.setDescription("desc");
        when(roleRepo.save(any(RoleEntity.class))).thenReturn(savedRole);

        RoleDto roleDto = new RoleDto(1, "ROLE_USER", "desc");
        when(mapper.map(savedRole, RoleDto.class)).thenReturn(roleDto);

        RoleDto dto = authzService.createRole(req);

        assertNotNull(dto);
        verify(roleRepo).save(any(RoleEntity.class));
    }

    // ================== updateRole ==================
    //Role không tồn tại
    @Test
    void updateRole_whenRoleNotFound_thenThrowException() {
        UpdateRoleRequest req = new UpdateRoleRequest(99, "NEW_ROLE", "new desc");
        when(roleRepo.findById(99)).thenReturn(Optional.empty());

        APIException ex = assertThrows(APIException.class, () -> authzService.updateRole(req));
        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
    }

    // Role tồn tại => cập nhật
    @Test
    void updateRole_whenRoleExists_thenUpdateAndReturnDto() {
        UpdateRoleRequest req = new UpdateRoleRequest(1, "NEW_ROLE", "new desc");
        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
        when(roleRepo.save(roleEntity)).thenReturn(roleEntity);

        RoleDto roleDto = new RoleDto(1, "NEW_ROLE", "new desc");
        when(mapper.map(roleEntity, RoleDto.class)).thenReturn(roleDto);

        RoleDto dto = authzService.updateRole(req);

        assertNotNull(dto);
        assertEquals("NEW_ROLE", roleEntity.getName());
        assertEquals("new desc", roleEntity.getDescription());
        verify(roleRepo).save(roleEntity);
    }

    // ================== getRole ==================
    // Role tồn tại
    @Test
    void getRole_whenExists_thenReturnDto() {
        when(roleRepo.findById(1)).thenReturn(Optional.of(roleEntity));
        RoleDto roleDto = new RoleDto(1, "ROLE_USER", "desc");
        when(mapper.map(roleEntity, RoleDto.class)).thenReturn(roleDto);

        RoleDto dto = authzService.getRole(1);

        assertNotNull(dto);
        verify(roleRepo).findById(1);
    }

    // Role không tồn tại
    @Test
    void getRole_whenNotFound_thenThrowException() {
        when(roleRepo.findById(99)).thenReturn(Optional.empty());

        APIException ex = assertThrows(APIException.class, () -> authzService.getRole(99));
        assertEquals(ErrorEnum.RESOURCE_NOT_FOUND.getCode(), ex.getErrorCode());
    }

    // ================== getAllRoles ==================
}
