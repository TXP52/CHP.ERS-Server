package com.chp.chpers.common.constant;

import lombok.Getter;

@Getter
public enum ErrorEnum {
    INVALID_CREDENTIALS(400, "invalid_credentials", "Sai tên đăng nhập hoặc mật khẩu"),
    ACCESS_DENIED(403, "access_denied", "Bạn không có quyền truy cập tài nguyên này"),
    SESSION_EXPIRED(401, "session_expired", "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."),
    INVALID_INPUT_COMMON(400, "invalid_input", "%s"),
    INVALID_INPUT(400, "invalid_input", "Invalid input data"),
    NOT_FOUND_COMMON(404, "not_found", "%s"),
    DUPLICATE_ERROR(400, "duplicate_error", "Data duplication error"),
    SYSTEM_ERROR(500, "system_error", "Lỗi hệ thống"),
    INTERNAL_SERVER_ERROR(500, "internal_server_error",
            "An error occurred. Please try again later or contact the administrator for support."),
    INVALID_ACCESS_TOKEN(401, "invalid_access_token",
            "Session has expired. Please log in again."),
    USER_EXIST(400, "user_exist", "User already exists"),
    INVALID_MOBILE_FORMAT(400, "invalid_mobile_format", "Số điện thoại không hợp lệ"),
    INVALID_EMAIL_FORMAT(400, "invalid_email_format", "Email không hợp lệ"),
    EMAIL_EXIST(400, "email_exist", "Email đã được sử dụng"),
    PHONE_NUMBER_EXIST(400, "phone_number_exist", "Số điện thoại đã được sử dụng"),
    USERNAME_EXIST(400, "username_exist", "Username đã được sử dụng"),

    FPT_AI_ERROR_RESPONSE(400, "fpt_ai_error_response", "%s"),
    EXTRACT_FOUND_COMMON(404, "extract_not_found", "Không tìm thấy thông tin ekyc"),
    EXTRACT_ERROR_COMMON(400, "extract_error", "%s"),
    EXTRACT_ERROR_UPLOAD_FILE(400, "extract_error_upload", "Không thể upload hình ảnh"),
    EXTRACT_ERROR_RECOGNITION_ID(400, "extract_error_recognition_id", "Không thể xác thực hình ảnh"),
    UNAUTHORIZED(401, "unauthorized", "Unauthorized"),
    STORAGE_ERROR(400, "storage_error", "%s"),
    BAD_REQUEST(400, "bad_request", "Bad request"),
    PERMISSION_EXIST( 400, "permission_exist", "Permission already exists"),
    NOT_FOUND(404, "not_found", "%s"),
    ROLE_EXIST(400, "role_exist", "Role already exists"),
    RESOURCE_NOT_FOUND(404, "resource_not_found", "Resource not found"),
    DUPLICATE_ENTRY(400, "duplicate_entry", "Duplicate entry found"),
    INVALID_REQUEST(400, "invalid_request", "Invalid request format or parameters"),
    OPERATION_NOT_ALLOWED(403, "operation_not_allowed", "Operation not allowed for the current user or role");


    private final Integer httpStatus;
    private final String code;
    private final String message;

    ErrorEnum(Integer httpStatus, String code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }

}
