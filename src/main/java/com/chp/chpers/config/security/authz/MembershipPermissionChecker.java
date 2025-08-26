package com.chp.chpers.config.security.authz;

import com.chp.chpers.entity.UserEntity;
import com.chp.chpers.repository.EmployeeContractRepository;
import com.chp.chpers.repository.UserRepository;
import com.chp.chpers.util.CommonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.LocalDate;

@Component("membershipPerm")
@RequiredArgsConstructor
public class MembershipPermissionChecker {

    private final UserRepository userRepo;
    private final EmployeeContractRepository contractRepo;

    /**
     * Kiểm tra xem người dùng hiện tại có phải là nhân viên của công ty được chỉ định hay không.
     * Một nhân viên được xác định là người có hợp đồng còn hiệu lực với công ty.
     */
    public boolean canViewCompany(Integer companyId) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        if (currentUserId == null) {
            return false;
        }

        // Kiểm tra hợp đồng còn hiệu lực với công ty
        return contractRepo.findByUser_IdAndIsDeletedFalse(currentUserId).stream()
                .anyMatch(contract -> contract.getCompany().getId().equals(companyId) &&
                        (contract.getEffectiveDate() != null && !contract.getEffectiveDate().isAfter(LocalDate.now())) &&
                        (contract.getExpiryDate() == null || !contract.getExpiryDate().isBefore(LocalDate.now())));
    }

    /**
     * Kiểm tra xem người dùng hiện tại có phải là thành viên của phòng ban được chỉ định hay không.
     */
    public boolean canViewDepartment(Integer departmentId) {
        Integer currentUserId = CommonUtils.getCurrentUserId();
        if (currentUserId == null) {
            return false;
        }

        UserEntity user = userRepo.findById(currentUserId).orElse(null);
        return user != null && user.getDepartment() != null && user.getDepartment().getId().equals(departmentId);
    }
}