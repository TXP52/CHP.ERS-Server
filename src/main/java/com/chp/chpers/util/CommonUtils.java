package com.chp.chpers.util;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.config.security.user.UserDetailsImpl;
import com.chp.chpers.entity.EmployeeContractEntity;
import com.chp.chpers.entity.UserInfoEntity;
import com.chp.chpers.model.CredentialPayload;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;

public class CommonUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    static {
        // Đăng ký module để Jackson hiểu các kiểu LocalDate/LocalDateTime
        MAPPER.registerModule(new JavaTimeModule());
        // Không serialize date thành timestamp, mà serialize dạng chuỗi ISO
        MAPPER.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * Append một snapshot của objectToSnapshot vào mảng JSON existingHistory.
     */
    public static String appendHistory(String existingHistory, Object objectToSnapshot) {
        try {
            JsonNode snapshotNode = MAPPER.valueToTree(objectToSnapshot);

            if (existingHistory == null || existingHistory.isBlank()) {
                ArrayNode newArray = MAPPER.createArrayNode();
                newArray.add(snapshotNode);
                return MAPPER.writeValueAsString(newArray);
            }

            JsonNode rootNode = MAPPER.readTree(existingHistory);
            if (!rootNode.isArray()) {
                ArrayNode newArray = MAPPER.createArrayNode();
                newArray.add(rootNode);
                newArray.add(snapshotNode);
                return MAPPER.writeValueAsString(newArray);
            }

            ArrayNode arrayNode = (ArrayNode) rootNode;
            arrayNode.add(snapshotNode);
            return MAPPER.writeValueAsString(arrayNode);

        } catch (JsonProcessingException e) {
            throw new RuntimeException("Lỗi khi xử lý JSON History", e);
        }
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


    public static ObjectNode toContractSnapshot(EmployeeContractEntity ec){
        ObjectNode n = MAPPER.createObjectNode();
        n.put("contractNo", ec.getContractNo());
        n.put("contractType", ec.getContractType());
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




}
