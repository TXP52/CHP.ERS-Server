package com.chp.chpers.util;

import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

@Component
public class FileLocationHelper {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final Pattern NON_LATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    /**
     * Sinh ra đường dẫn thư mục tường minh trên Google Drive.
     * Cấu trúc: [entity_type]/[entity_name_prefix]_[entity_id]/[sub_folder]
     * Ví dụ:    companies/CongTyA_101/logos
     * users/johndoe_55/certificates
     *
     * @param entityType     Loại entity (vd: "users", "companies")
     * @param entityId       ID của entity
     * @param entityName     Tên của entity để làm tiền tố thư mục (vd: "johndoe", "CongTyA")
     * @param subFolder      Thư mục con (vd: "avatars", "logos", "certificates")
     * @return Đường dẫn hoàn chỉnh.
     */
    public String generateDestinationPath(String entityType, Integer entityId, String entityName, String subFolder) {
        String sanitizedName = sanitize(entityName);
        return String.format("%s/%s_%d/%s", entityType, sanitizedName, entityId, subFolder);
    }

    /**
     * Sinh ra tên file mới theo một quy chuẩn tường minh và an toàn.
     * Cấu trúc: [entity_prefix]_[entity_id]_[context]_[timestamp]_[sanitized_original_name].[ext]
     * Ví dụ:    CERT_205_bang-tot-nghiep_20250617_113000_bang-dai-hoc-bach-khoa.pdf
     *
     * @param entityPrefix   Tiền tố loại entity (vd: "USER", "CERT", "COMPANY")
     * @param entityId       ID của entity
     * @param contextInfo    Thông tin ngữ cảnh (vd: "avatar", "bang-tot-nghiep")
     * @param originalFile   File gốc được upload
     * @return Tên file mới đã được chuẩn hóa.
     */
    public String generateNewFileName(String entityPrefix, Integer entityId, String contextInfo, MultipartFile originalFile) {
        String originalName = FilenameUtils.getBaseName(originalFile.getOriginalFilename());
        String extension = FilenameUtils.getExtension(originalFile.getOriginalFilename());
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMATTER);

        return String.format("%s_%d_%s_%s_%s.%s",
                entityPrefix.toUpperCase(),
                entityId,
                sanitize(contextInfo),
                timestamp,
                sanitize(originalName),
                extension
        ).toLowerCase();
    }

    /**
     * "Làm sạch" chuỗi để sử dụng trong tên file hoặc đường dẫn.
     * - Chuyển tiếng Việt có dấu thành không dấu.
     * - Thay thế khoảng trắng bằng gạch nối (-).
     * - Loại bỏ các ký tự không hợp lệ.
     */
    private String sanitize(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "no-name";
        }
        String noWhitespace = WHITESPACE.matcher(input.trim()).replaceAll("-");
        String normalized = Normalizer.normalize(noWhitespace, Normalizer.Form.NFD);
        String slug = NON_LATIN.matcher(normalized).replaceAll("");
        return slug.isEmpty() ? "invalid-name" : slug;
    }
}