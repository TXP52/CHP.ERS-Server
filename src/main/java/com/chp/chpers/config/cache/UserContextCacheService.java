package com.chp.chpers.config.cache;

import com.chp.chpers.dto.UserContextDTO;
import com.chp.chpers.entity.*;
import com.chp.chpers.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserContextCacheService {

    private final UserRepository userRepo;
    private final EmployeeContractRepository contractRepo;
    private final ProjectPermissionRepository projectPermissionRepo;

    /**
     * Lấy ngữ cảnh của user.
     * Nếu có trong cache "userContext" thì trả về ngay.
     * Nếu không, sẽ thực thi hàm này, query DB và đưa kết quả vào cache.
     */
    @Cacheable(value = "userContext", key = "#userId")
    @Transactional(readOnly = true)
    public UserContextDTO getUserContext(Integer userId) {
        log.info("CACHE MISS: Building context for user ID: {}", userId);
        return buildUserContextFromDB(userId);
    }

    /**
     * Cập nhật/ghi đè ngữ cảnh của user trong cache.
     * Hàm này LUÔN LUÔN thực thi và ghi kết quả vào cache.
     * Dùng để làm mới cache một cách chủ động.
     */
    @CachePut(value = "userContext", key = "#userId")
    @Transactional(readOnly = true)
    public UserContextDTO reloadUserContext(Integer userId) {
        log.info("CACHE REFRESH: Reloading context for user ID: {}", userId);
        return buildUserContextFromDB(userId);
    }

    private UserContextDTO buildUserContextFromDB(Integer userId) {
        final LocalDate today = LocalDate.now();

        UserEntity user = userRepo.findById(userId).orElse(null);
        if (user == null) {
            return null; // Hoặc ném Exception tùy logic
        }

        // Lấy phòng ban
        Integer departmentId = (user.getDepartment() != null) ? user.getDepartment().getId() : null;

        // Lấy các công ty từ hợp đồng
        Set<Integer> companyIds = contractRepo.findByUser_IdAndIsDeletedFalse(userId).stream()
                .filter(contract -> {
                    // Hợp đồng phải có ngày bắt đầu và ngày đó phải là hôm nay hoặc trong quá khứ
                    boolean hasStarted = contract.getEffectiveDate() != null && !contract.getEffectiveDate().isAfter(today);
                    // Hợp đồng hoặc không có ngày hết hạn (vô thời hạn), hoặc ngày hết hạn là hôm nay hoặc trong tương lai
                    boolean notExpired = contract.getExpiryDate() == null || !contract.getExpiryDate().isBefore(today);
                    return hasStarted && notExpired;
                })
                .map(contract -> contract.getCompany().getId())
                .collect(Collectors.toSet());

        // Lấy các dự án từ ProjectPermission
        Set<Integer> projectIds = projectPermissionRepo.findByUsers_IdAndIsDeletedFalse(userId).stream()
                .map(p -> p.getProjects().getId())
                .collect(Collectors.toSet());

        // Lấy các vai trò
        Set<String> roles = user.getRoles().stream()
                .map(RoleEntity::getName)
                .collect(Collectors.toSet());

        return new UserContextDTO(userId, user.getUsername(), departmentId, companyIds, projectIds, roles);
    }
}
