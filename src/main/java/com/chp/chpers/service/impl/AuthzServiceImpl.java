package com.chp.chpers.service.impl;

import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.dto.authz.AuthzDTO.*;
import com.chp.chpers.entity.PermissionEntity;
import com.chp.chpers.entity.RoleEntity;
import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.PermissionEntityRepository;
import com.chp.chpers.repository.RoleEntityRepository;
import com.chp.chpers.repository.UserEntityRepository;
import com.chp.chpers.service.AuthzService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthzServiceImpl implements AuthzService {

    private final UserEntityRepository userRepository;
    private final RoleEntityRepository roleRepository;
    private final PermissionEntityRepository permissionRepository;
    private final ModelMapper modelMapper;

    // ----- Permission Management -----

    @Override
    @Transactional
    public PermissionDto createPermission(CreatePermissionRequest request) {
        // Kiểm tra tồn tại
        if (permissionRepository.findByName(request.name()).isPresent()) {
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY,
                    "Quyền với tên " + request.name() + " đã tồn tại");
        }

        PermissionEntity permission = new PermissionEntity();
        permission.setName(request.name());
        permission.setDescription(request.description());

        // Xử lý parentId nếu có
        if (request.parentId() != null) {
            PermissionEntity parent = permissionRepository.findById(request.parentId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                            "Không tìm thấy quyền cha với ID: " + request.parentId()));
            permission.setParentPermission(parent);
        }

        PermissionEntity saved = permissionRepository.save(permission);
        log.info("Đã tạo quyền mới: {}", saved.getName());

        return modelMapper.map(saved, PermissionDto.class);
    }

    @Override
    @Transactional
    public PermissionDto updatePermission(UpdatePermissionRequest request) {
        PermissionEntity permission = permissionRepository.findById(request.id())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy quyền với ID: " + request.id()));

        // Chỉ cập nhật mô tả và parentId, không đổi tên
        permission.setDescription(request.description());

        // Xử lý parentId nếu có thay đổi
        if (request.parentId() != null) {
            // Tránh tạo vòng lặp trong cây phân cấp quyền
            if (request.parentId().equals(permission.getId())) {
                throw new APIException(ErrorEnum.INVALID_REQUEST,
                        "Không thể đặt quyền làm cha của chính nó");
            }

            PermissionEntity parent = permissionRepository.findById(request.parentId())
                    .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                            "Không tìm thấy quyền cha với ID: " + request.parentId()));
            permission.setParentPermission(parent);
        } else {
            permission.setParentPermission(null);
        }

        PermissionEntity updated = permissionRepository.save(permission);
        log.info("Đã cập nhật quyền: {}", updated.getName());

        return modelMapper.map(updated, PermissionDto.class);
    }

    @Override
    @Transactional
    public void deletePermission(Integer id) {
        PermissionEntity permission = permissionRepository.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy quyền với ID: " + id));

        // Kiểm tra quyền có được sử dụng trong vai trò nào không
        if (!permission.getRoles().isEmpty()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED,
                    "Không thể xóa quyền này vì đang được sử dụng bởi một hoặc nhiều vai trò");
        }

        // Kiểm tra quyền có con không
        if (!permission.getChildPermissions().isEmpty()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED,
                    "Không thể xóa quyền này vì có quyền con phụ thuộc");
        }

        permissionRepository.delete(permission);
        log.info("Đã xóa quyền: {}", permission.getName());
    }

    @Override
    public PermissionDto getPermission(Integer id) {
        PermissionEntity permission = permissionRepository.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy quyền với ID: " + id));

        return modelMapper.map(permission, PermissionDto.class);
    }

    @Override
    public List<PermissionDto> getAllPermissions() {
        List<PermissionEntity> permissions = permissionRepository.findAll();
        return permissions.stream()
                .map(entity -> modelMapper.map(entity, PermissionDto.class))
                .collect(Collectors.toList());
    }

    // ----- Role Management -----

    @Override
    @Transactional
    public RoleDto createRole(CreateRoleRequest request) {
        // Kiểm tra tồn tại
        if (roleRepository.findByName(request.name()).isPresent()) {
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY,
                    "Vai trò với tên " + request.name() + " đã tồn tại");
        }

        RoleEntity role = new RoleEntity();
        role.setName(request.name());
        role.setDescription(request.description());

        // Thêm quyền nếu có
        if (request.permissionIds() != null && !request.permissionIds().isEmpty()) {
            List<PermissionEntity> permissions = permissionRepository.findAllById(request.permissionIds());
            if (permissions.size() != request.permissionIds().size()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Một hoặc nhiều quyền không tồn tại");
            }
            role.setPermissions(new HashSet<>(permissions));
        }

        RoleEntity saved = roleRepository.save(role);
        log.info("Đã tạo vai trò mới: {}", saved.getName());

        return modelMapper.map(saved, RoleDto.class);
    }

    @Override
    @Transactional
    public RoleDto updateRole(UpdateRoleRequest request) {
        RoleEntity role = roleRepository.findById(Math.toIntExact(request.id()))
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy vai trò với ID: " + request.id()));


        // Cập nhật danh sách quyền nếu có
        if (request.permissionIds() != null) {
            List<PermissionEntity> permissions = permissionRepository.findAllById(request.permissionIds());
            if (permissions.size() != request.permissionIds().size()) {
                throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Một hoặc nhiều quyền không tồn tại");
            }
            role.setPermissions(new HashSet<>(permissions));
        }

        RoleEntity updated = roleRepository.save(role);
        log.info("Đã cập nhật vai trò: {}", updated.getName());

        return modelMapper.map(updated, RoleDto.class);
    }

    @Override
    @Transactional
    public void deleteRole(Integer id) {
        RoleEntity role = roleRepository.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy vai trò với ID: " + id));

        // Kiểm tra vai trò có đang được gán cho người dùng nào không
        if (!role.getUsers().isEmpty()) {
            throw new APIException(ErrorEnum.OPERATION_NOT_ALLOWED,
                    "Không thể xóa vai trò này vì đang được gán cho một hoặc nhiều người dùng");
        }

        roleRepository.delete(role);
        log.info("Đã xóa vai trò: {}", role.getName());
    }

    @Override
    public RoleDto getRole(Integer id) {
        RoleEntity role = roleRepository.findById(id)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy vai trò với ID: " + id));

        return modelMapper.map(role, RoleDto.class);
    }

    @Override
    public List<RoleDto> getAllRoles() {
        List<RoleEntity> roles = roleRepository.findAll();
        return roles.stream()
                .map(entity -> modelMapper.map(entity, RoleDto.class))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void addPermissionsToRole(Integer roleId, List<Integer> permissionIds) {
        RoleEntity role = roleRepository.findById(roleId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy vai trò với ID: " + roleId));

        List<PermissionEntity> permissions = permissionRepository.findAllById(permissionIds);
        if (permissions.size() != permissionIds.size()) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Một hoặc nhiều quyền không tồn tại");
        }

        role.getPermissions().addAll(permissions);
        roleRepository.save(role);
        log.info("Đã thêm {} quyền vào vai trò {}", permissions.size(), role.getName());
    }

    // ----- User Authorization -----

    @Override
    @Transactional
    public void assignRole(AssignRoleRequest request) {
        UserEntity user = userRepository.findById(request.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với ID: " + request.userId()));

        RoleEntity role = roleRepository.findById(request.roleId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy vai trò với ID: " + request.roleId()));

        if (user.getRoles().contains(role)) {
            throw new APIException(ErrorEnum.DUPLICATE_ENTRY,
                    "Người dùng đã có vai trò này");
        }

        user.getRoles().add(role);
        userRepository.save(user);
        log.info("Đã gán vai trò {} cho người dùng {}", role.getName(), user.getUsername());
    }

    @Override
    @Transactional
    public void revokeRole(RevokeRoleRequest request) {
        UserEntity user = userRepository.findById(request.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với ID: " + request.userId()));

        RoleEntity role = roleRepository.findById(request.roleId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy vai trò với ID: " + request.roleId()));

        if (!user.getRoles().contains(role)) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Người dùng không có vai trò này");
        }

        user.getRoles().remove(role);
        userRepository.save(user);
        log.info("Đã thu hồi vai trò {} từ người dùng {}", role.getName(), user.getUsername());
    }

    @Override
    @Transactional
    public void assignPermission(AssignPermissionRequest request) {
        // Thay vì gán quyền trực tiếp cho user, tạo một vai trò tạm thời
        UserEntity user = userRepository.findById(request.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với ID: " + request.userId()));

        PermissionEntity permission = permissionRepository.findById(request.permissionId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy quyền với ID: " + request.permissionId()));

        // Tìm hoặc tạo vai trò đặc biệt cho người dùng
        RoleEntity userSpecificRole = user.getRoles().stream()
                .filter(role -> role.getName().equals("USER_" + user.getId() + "_SPECIFIC"))
                .findFirst()
                .orElseGet(() -> {
                    RoleEntity newRole = new RoleEntity();
                    newRole.setName("USER_" + user.getId() + "_SPECIFIC");
                    newRole.setDescription("Vai trò đặc biệt cho người dùng " + user.getUsername());
                    newRole = roleRepository.save(newRole);
                    user.getRoles().add(newRole);
                    return newRole;
                });

        // Gán quyền cho vai trò đặc biệt
        userSpecificRole.getPermissions().add(permission);
        roleRepository.save(userSpecificRole);
        userRepository.save(user);

        log.info("Đã gán quyền {} cho người dùng {} thông qua vai trò đặc biệt",
                permission.getName(), user.getUsername());
    }

    @Override
    @Transactional
    public void revokePermission(RevokePermissionRequest request) {
        UserEntity user = userRepository.findById(request.userId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với ID: " + request.userId()));

        PermissionEntity permission = permissionRepository.findById(request.permissionId())
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy quyền với ID: " + request.permissionId()));

        // Kiểm tra xem người dùng có quyền này thông qua bất kỳ vai trò nào không
        boolean hasPermission = false;
        RoleEntity roleWithPermission = null;

        for (RoleEntity role : user.getRoles()) {
            if (role.getPermissions().contains(permission)) {
                hasPermission = true;
                roleWithPermission = role;
                break;
            }
        }

        if (!hasPermission) {
            throw new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                    "Người dùng không có quyền này");
        }

        // Nếu đây là vai trò đặc biệt của người dùng, chỉ xóa quyền khỏi vai trò đó
        if (roleWithPermission.getName().startsWith("USER_" + user.getId() + "_")) {
            roleWithPermission.getPermissions().remove(permission);
            roleRepository.save(roleWithPermission);

            // Nếu vai trò không còn quyền nào, có thể xóa luôn vai trò
            if (roleWithPermission.getPermissions().isEmpty()) {
                user.getRoles().remove(roleWithPermission);
                userRepository.save(user);
                roleRepository.delete(roleWithPermission);
            }
        } else {
            // Nếu là vai trò chung, tạo một vai trò mới không có quyền này
            RoleEntity userSpecificRole = user.getRoles().stream()
                    .filter(role -> role.getName().equals("USER_" + user.getId() + "_SPECIFIC"))
                    .findFirst()
                    .orElseGet(() -> {
                        RoleEntity newRole = new RoleEntity();
                        newRole.setName("USER_" + user.getId() + "_SPECIFIC");
                        newRole.setDescription("Vai trò đặc biệt cho người dùng " + user.getUsername());
                        newRole = roleRepository.save(newRole);
                        return newRole;
                    });

            // Thêm tất cả quyền từ các vai trò trừ quyền cần thu hồi
            Set<PermissionEntity> allUserPermissions = new HashSet<>();
            user.getRoles().forEach(role -> allUserPermissions.addAll(role.getPermissions()));
            allUserPermissions.remove(permission);

            userSpecificRole.setPermissions(allUserPermissions);
            roleRepository.save(userSpecificRole);

            // Xóa tất cả vai trò khác và chỉ giữ vai trò đặc biệt
            Set<RoleEntity> oldRoles = new HashSet<>(user.getRoles());
            user.getRoles().clear();
            user.getRoles().add(userSpecificRole);
            userRepository.save(user);
        }

        log.info("Đã thu hồi quyền {} từ người dùng {}", permission.getName(), user.getUsername());
    }

    @Override
    public List<PermissionDto> getUserPermissions(Integer userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với ID: " + userId));

        Set<PermissionDto> uniquePermissions = new HashSet<>();

        // Chỉ lấy quyền từ vai trò của người dùng
        user.getRoles().forEach(role -> {
            role.getPermissions().forEach(p ->
                    uniquePermissions.add(modelMapper.map(p, PermissionDto.class)));
        });

        return new ArrayList<>(uniquePermissions);
    }

    @Override
    public List<RoleDto> getUserRoles(Integer userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new APIException(ErrorEnum.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với ID: " + userId));

        return user.getRoles().stream()
                .map(role -> modelMapper.map(role, RoleDto.class))
                .collect(Collectors.toList());
    }
}