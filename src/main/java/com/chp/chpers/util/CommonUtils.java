package com.chp.chpers.util;

import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.entity.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class CommonUtils {

    public static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    /* ------ Append snapshot vào lịch sử (JsonNode) ------ */
    public static ArrayNode appendHistory(JsonNode existing, ObjectNode snapshot) {
        ArrayNode arr;

        if (existing == null || existing.isNull()) {
            arr = MAPPER.createArrayNode();
        } else if (existing.isArray()) {
            arr = (ArrayNode) existing.deepCopy();   // clone để tránh mutate entity trước khi set
        } else {                                     // nếu lỡ lưu object đơn
            arr = MAPPER.createArrayNode();
            arr.add(existing);
        }
        arr.add(snapshot);
        return arr;
    }


    public static Integer getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;

        Object principal = auth.getPrincipal();

        if (principal instanceof UserDetailsImpl u) {
            return u.getId();
        }
        // Nếu principal chỉ là username (String)
        return null;
    }


    public static String getCurrentUserName() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;

        Object principal = auth.getPrincipal();

        if (principal instanceof UserDetailsImpl u) {
            return u.getUsername();
        } else if (principal instanceof String username) {
            return username;
        }
        // Nếu principal không phải là UserDetailsImpl hoặc String
        return null;

    }

    public static ObjectNode toUserInfoSnapshot(UserInfoEntity ui) {
        ObjectNode node = MAPPER.createObjectNode();
        if (ui == null) return node;

        node.put("firstName", ui.getFirstName());
        node.put("lastName", ui.getLastName());
        node.put("address", ui.getAddress());
        node.put("phone", ui.getPhone());
        if (ui.getDateOfBirth() != null) {
            node.put("dateOfBirth", ui.getDateOfBirth().toString());
        } else {
            node.putNull("dateOfBirth");
        }
        node.put("identification", ui.getIdentification());
        if (ui.getIdentificationIssueDate() != null) {
            node.put("identificationIssueDate", ui.getIdentificationIssueDate().toString());
        } else {
            node.putNull("identificationIssueDate");
        }
        node.put("identificationIssuePlace", ui.getIdentificationIssuePlace());
        if (ui.getIdentificationExpiryDate() != null) {
            node.put("identificationExpiryDate", ui.getIdentificationExpiryDate().toString());
        } else {
            node.putNull("identificationExpiryDate");
        }
        node.put("insuranceId", ui.getInsuranceId());
        node.put("taxId", ui.getTaxId());
        if (ui.getUpdatedAt() != null) {
            node.put("updatedAt", ui.getUpdatedAt().toString());
        } else {
            node.putNull("updatedAt");
        }
        node.put("updatedBy", ui.getUpdatedBy());
        node.put("gender", Boolean.TRUE.equals(ui.getGender()));
        node.put("version", ui.getVersion() != null ? ui.getVersion() : 0);
        return node;
    }

    public static ObjectNode toRoleSnapshot(RoleEntity role){
        ObjectNode n = MAPPER.createObjectNode();
        if (role == null) return n;
        n.put("name", role.getName());
        n.put("description", role.getDescription() != null ? role.getDescription() : "");
        n.put("createdAt", role.getCreatedAt() != null ? role.getCreatedAt().toString() : null);
        n.put("createdBy", role.getCreatedBy() != null ? role.getCreatedBy() : "");
        n.put("updatedAt", role.getUpdatedAt() != null ? role.getUpdatedAt().toString() : null);
        n.put("updatedBy", role.getUpdatedBy() != null ? role.getUpdatedBy() : "");
        n.put("isDeleted", Boolean.TRUE.equals(role.getIsDeleted()));
        n.put("version", role.getVersion() != null ? role.getVersion() : 0);

        return n;
    }


    public static ObjectNode toContractSnapshot(EmployeeContractEntity ec){
        ObjectNode n = MAPPER.createObjectNode();
        n.put("contractNo", ec.getContractNo());
        if (ec.getContractType() != null) {
            n.put("contractType", ec.getContractType());
        } else {
            n.putNull("contractType");
        }
        n.put("effectiveDate", ec.getEffectiveDate()!=null?ec.getEffectiveDate().toString():null);
        n.put("expiryDate",    ec.getExpiryDate()!=null?ec.getExpiryDate().toString():null);
        n.put("signDate",      ec.getSignDate()!=null?ec.getSignDate().toString():null);
        n.put("fileUrl", ec.getFileUrl());
        n.put("companyId", ec.getCompany()!=null?ec.getCompany().getId():null);
        n.put("updatedAt", LocalDateTime.now().toString());
        n.put("updatedBy", getCurrentUserName());
        n.put("version", ec.getVersion());
        return n;
    }

    public static ObjectNode toCompanySnapshot(CompanyEntity c) {
        ObjectNode n = MAPPER.createObjectNode();
        if (c == null) return n;
        n.put("name", c.getName());
        n.put("taxCode", c.getTaxCode());
        n.put("address", c.getAddress());
        n.put("phone", c.getPhone());
        n.put("email", c.getEmail());
        n.put("logo", c.getLogo());
        n.put("representativeName", c.getRepresentativeName());
        n.put("establishedDate", c.getEstablishedDate() != null ? c.getEstablishedDate().toString() : null);
        n.put("industry", c.getIndustry());
        n.put("website", c.getWebsite());
        n.put("directorId", c.getDirector() != null ? c.getDirector().getId() : null);
        n.put("updatedAt", LocalDateTime.now().toString());
        n.put("updatedBy", getCurrentUserName());
        n.put("version", c.getVersion());
        return n;
    }

    /**
     * Tạo snapshot JSON của DepartmentEntity (chỉ gồm field cơ bản)
     */
    public static ObjectNode toDepartmentSnapshot(DepartmentEntity d) {
        ObjectNode n = MAPPER.createObjectNode();
        if (d == null) return n;
        n.put("departmentCode", d.getDepartmentCode());
        n.put("name", d.getName());
        n.put("description", d.getDescription());
        n.put("establishedDate", d.getEstablishedDate() != null ? d.getEstablishedDate().toString() : null);
        n.put("departmentHeadId", d.getDepartmentHead() != null ? d.getDepartmentHead().getId() : null);
        n.put("updatedAt", LocalDateTime.now().toString());
        n.put("updatedBy", getCurrentUserName());
        n.put("version", d.getVersion());
        return n;
    }

    public static ObjectNode toSkillSnapshot(SkillEntity s) {
        ObjectNode n = MAPPER.createObjectNode();
        if (s == null) return n;

        n.put("name", s.getName());
        n.put("description", s.getDescription() != null ? s.getDescription() : "");
        n.put("updatedAt", s.getUpdatedAt() != null ? s.getUpdatedAt().toString() : null);
        n.put("updatedBy", s.getUpdatedBy());
        n.put("version", s.getVersion() != null ? s.getVersion() : 0);
        return n;
    }

    /**
     * Tạo snapshot JSON của UserSkillEntity (các field liên quan đến user, skill, mô tả và version)
     */
    public static ObjectNode toUserSkillSnapshot(UserSkillEntity u) {
        ObjectNode n = MAPPER.createObjectNode();
        if (u == null) return n;

        // ID của User
        n.put("userId", u.getUser() != null ? u.getUser().getId() : null);
        // ID của Skill
        n.put("skillId", u.getSkill() != null ? u.getSkill().getId() : null);
        // Mô tả (description)
        n.put("description", u.getDescription() != null ? u.getDescription() : "");
        n.put("isVerified", Boolean.TRUE.equals(u.getIsVerified()));
        n.put("updatedAt", u.getUpdatedAt() != null ? u.getUpdatedAt().toString() : null);
        n.put("updatedBy", u.getUpdatedBy());
        n.put("version", u.getVersion() != null ? u.getVersion() : 0);
        return n;
    }


    /**
     * Tạo snapshot JSON của CertificateEntity (các field liên quan đến chứng chỉ)
     */
    public static ObjectNode toCertificateSnapshot(CertificateEntity c) {
        ObjectNode n = MAPPER.createObjectNode();
        if (c == null) return n;

        n.put("certificateId", c.getId());
        n.put("userId", c.getUser() != null ? c.getUser().getId() : null);

        // <<< THAY ĐỔI: Sử dụng standard thay vì template
        if (c.getStandard() != null) {
            n.put("certificateStandardId", c.getStandard().getId());
            n.put("certificateStandardName", c.getStandard().getName());
        } else {
            n.putNull("certificateStandardId");
            n.putNull("certificateStandardName");
        }

        n.put("certificateType", c.getCertificateType() != null ? c.getCertificateType().name() : null);
        n.put("name", c.getName());
        n.put("institution", c.getInstitution() != null ? c.getInstitution() : "");

        // <<< THAY ĐỔI: Bổ sung các trường mới vào snapshot
        n.put("major", c.getMajor());
        n.put("rank", c.getRank());

        n.put("issueDate", c.getIssueDate() != null ? c.getIssueDate().toString() : null);
        n.put("expiryDate", c.getExpiryDate() != null ? c.getExpiryDate().toString() : null);

        // Snapshot tags (logic giữ nguyên)
        if (c.getTags() != null && !c.getTags().isEmpty()) {
            ArrayNode tagNodes = MAPPER.createArrayNode();
            c.getTags().forEach(tag -> {
                ObjectNode tagNode = MAPPER.createObjectNode();
                tagNode.put("id", tag.getId());
                tagNode.put("name", tag.getName());
                tagNodes.add(tagNode);
            });
            n.set("tags", tagNodes);
        }

        // Snapshot validatedUserSkills (logic giữ nguyên)
        if (c.getValidatedUserSkills() != null && !c.getValidatedUserSkills().isEmpty()) {
            ArrayNode validatedSkillNodes = MAPPER.createArrayNode();
            c.getValidatedUserSkills().forEach(link -> {
                if (link.getUserSkill() != null) {
                    ObjectNode skillLinkNode = MAPPER.createObjectNode();
                    skillLinkNode.put("userCertificateValidatesUserSkillId", link.getId());
                    skillLinkNode.put("userSkillId", link.getUserSkill().getId());
                    if (link.getUserSkill().getSkill() != null) {
                        skillLinkNode.put("skillName", link.getUserSkill().getSkill().getName());
                    }
                    skillLinkNode.put("validationDescription", link.getValidationDescription());
                    validatedSkillNodes.add(skillLinkNode);
                }
            });
            n.set("validatedUserSkills", validatedSkillNodes);
        }

        n.put("createdAt", c.getCreatedAt() != null ? c.getCreatedAt().toString() : null);
        n.put("createdBy", c.getCreatedBy());
        n.put("updatedAt", c.getUpdatedAt() != null ? c.getUpdatedAt().toString() : null);
        n.put("updatedBy", c.getUpdatedBy());
        n.put("version", c.getVersion() != null ? c.getVersion() : 0);
        n.put("isDeleted", Boolean.TRUE.equals(c.getIsDeleted()));
        return n;
    }

    public static ObjectNode toTaskSnapshot(TaskEntity task) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("id", task.getId());
        node.put("heading", task.getHeading());
        node.put("title", task.getTitle());
        node.put("content", task.getContent());
        node.put("status", task.getStatus());
        node.put("note", task.getNote());
        node.put("deadline", task.getDeadline() != null ? task.getDeadline().toString() : null);
        node.put("description", task.getDescription());
        node.put("updatedAt", task.getUpdatedAt() != null ? task.getUpdatedAt().toString() : null);
        node.put("updatedBy", task.getUpdatedBy());
        node.put("version", task.getVersion());
        return node;
    }

    // Chuyển đổi danh sách UserTaskEntity thành ObjectNode chứa thông tin người thực hiện, người giao, người duyệt và người quan sát
    public static ObjectNode toUserAssignmentsSnapshot(List<UserTaskEntity> userTasks) {
        ObjectNode assignmentsNode = MAPPER.createObjectNode();
        if (userTasks == null || userTasks.isEmpty()) {
            return assignmentsNode;
        }

        // Helper để lấy tên user, tránh lặp code
        java.util.function.Function<UserTaskEntity, String> getUserName = ut ->
                ut.getUsers() != null ? ut.getUsers().getUsername() : "N/A";

        // Gán người thực hiện (Assignee)
        userTasks.stream()
                .filter(ut -> UserTaskEnum.ASSIGNEE.getCode().equals(ut.getRole()))
                .findFirst()
                .ifPresent(ut -> assignmentsNode.put("assignee", getUserName.apply(ut)));

        // Gán người giao (Assigner)
        userTasks.stream()
                .filter(ut -> UserTaskEnum.ASSIGNER.getCode().equals(ut.getRole()))
                .findFirst()
                .ifPresent(ut -> assignmentsNode.put("assigner", getUserName.apply(ut)));

        // Gán người duyệt (Approver)
        userTasks.stream()
                .filter(ut -> UserTaskEnum.APPROVER.getCode().equals(ut.getRole()))
                .findFirst()
                .ifPresent(ut -> assignmentsNode.put("approver", getUserName.apply(ut)));

        // Gán người quan sát (Observers)
        List<String> observerNames = userTasks.stream()
                .filter(ut -> UserTaskEnum.OBSERVER.getCode().equals(ut.getRole()))
                .map(getUserName)
                .collect(Collectors.toList());

        if (!observerNames.isEmpty()) {
            assignmentsNode.putPOJO("observers", observerNames);
        }

        return assignmentsNode;
    }
        /**
         * Tạo snapshot JSON của ProjectEntity (các field liên quan đến dự án)
         */
        public static ObjectNode toProjectSnapshot (ProjectEntity p){
            ObjectNode node = MAPPER.createObjectNode();

            node.put("name", p.getName());
            node.put("code", p.getCode());
            node.put("description", p.getDescription());
            node.put("type", p.getType());
            node.put("fundingSource", p.getFundingSource());
            node.put("investorName", p.getInvestorName());
            node.put("departmentsId", p.getDepartments() != null ? p.getDepartments().getId() : null);
            node.put("companiesId", p.getCompanies() != null ? p.getCompanies().getId() : null);
            node.put("linkFolder", p.getLinkFolder());
            node.put("estimatedStartDate", p.getEstimatedStartDate() != null ? p.getEstimatedStartDate().toString() : null);
            node.put("startDate", p.getStartDate() != null ? p.getStartDate().toString() : null);
            node.put("estimatedEndDate", p.getEstimatedEndDate() != null ? p.getEstimatedEndDate().toString() : null);
            node.put("endDate", p.getEndDate() != null ? p.getEndDate().toString() : null);
            node.put("warrantyEndDate", p.getWarrantyEndDate() != null ? p.getWarrantyEndDate().toString() : null);
            node.put("updatedAt", LocalDateTime.now().toString());
            node.put("updatedBy", getCurrentUserName());
            node.put("version", p.getVersion());

            return node;
        }

}
