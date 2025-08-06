package com.chp.chpers.common.constant;

import lombok.Getter;

@Getter
public enum ErrorEnum {
    // ✅ Authentication errors với status codes chuẩn
    INVALID_CREDENTIALS(401, "invalid_credentials", "Sai tên đăng nhập hoặc mật khẩu"),
    ACCESS_DENIED(403, "access_denied", "Bạn không có quyền truy cập tài nguyên này"),
    SESSION_EXPIRED(401, "session_expired", "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."),
    UNAUTHORIZED(401, "unauthorized", "Không có quyền truy cập"),

    // ✅ Input validation với 400
    INVALID_INPUT_COMMON(400, "invalid_input", "%s"),
    INVALID_INPUT(400, "invalid_input", "Dữ liệu đầu vào không hợp lệ"),
    BAD_REQUEST(400, "bad_request", "Yêu cầu không hợp lệ"),

    // ✅ Not found với 404
    NOT_FOUND_COMMON(404, "not_found", "%s"),
    NOT_FOUND(404, "not_found", "Không tìm thấy tài nguyên"),
    RESOURCE_NOT_FOUND(404, "resource_not_found", "Tài nguyên không tồn tại"),

    // ✅ Business logic errors với 400
    DUPLICATE_ERROR(400, "duplicate_error", "Dữ liệu bị trùng lặp"),
    USER_EXIST(400, "user_exist", "Người dùng đã tồn tại"),
    EMAIL_EXIST(400, "email_exist", "Email đã được sử dụng"),
    PHONE_NUMBER_EXIST(400, "phone_number_exist", "Số điện thoại đã được sử dụng"),
    USERNAME_EXIST(400, "username_exist", "Tên đăng nhập đã được sử dụng"),
    OPERATION_NOT_ALLOWED(403, "operation_not_allowed", "Thao tác không được phép"),

    // ✅ Server errors với 500
    SYSTEM_ERROR(500, "system_error", "Lỗi hệ thống"),
    INTERNAL_SERVER_ERROR(500, "internal_server_error",
            "Đã xảy ra lỗi nội bộ. Vui lòng thử lại sau hoặc liên hệ quản trị viên."),
    STORAGE_ERROR(500, "storage_error", "%s"),

    // ✅ External service errors
    FPT_AI_ERROR_RESPONSE(400, "fpt_ai_error_response", "%s"),
    EXTRACT_FOUND_COMMON(404, "extract_not_found", "Không tìm thấy thông tin ekyc"),
    EXTRACT_ERROR_COMMON(400, "extract_error", "%s"),
    EXTRACT_ERROR_UPLOAD_FILE(400, "extract_error_upload", "Không thể upload hình ảnh"),
    EXTRACT_ERROR_RECOGNITION_ID(400, "extract_error_recognition_id", "Không thể xác thực hình ảnh"),

    // ✅ Format validation
    INVALID_MOBILE_FORMAT(400, "invalid_mobile_format", "Số điện thoại không hợp lệ"),
    INVALID_EMAIL_FORMAT(400, "invalid_email_format", "Email không hợp lệ"),
    INVALID_REQUEST(400, "invalid_request", "Định dạng yêu cầu không hợp lệ"),

    // ✅ Permission/Role errors
    PERMISSION_EXIST(400, "permission_exist", "Quyền đã tồn tại"),
    ROLE_EXIST(400, "role_exist", "Vai trò đã tồn tại"),
    DUPLICATE_ENTRY(400, "duplicate_entry", "Bản ghi trùng lặp"),

    // ✅ Task-specific errors
    USER_ALREADY_ASSIGNED_ROLE(400, "user_already_assigned_role", "Người dùng đã được phân công với vai trò này"),
    TASK_ALREADY_DELETED(400, "task_already_deleted", "Công việc này đã được xóa trước đó."),
    TASK_NOT_BEEN_DELETED(400, "task_not_been_deleted", "Công việc này không ở trạng thái đã xóa."),
    TASK_DEADLINE_BEFORE_START_DATE(400, "task_deadline_before_start_date", "Thời hạn công việc không thể trước ngày bắt đầu."),
    TASK_DEADLINE_IN_THE_PAST(400, "task_deadline_in_the_past", "Thời hạn công việc không thể trong quá khứ."),

    // ✅ Project-specific errors
    ENDDATE_GREATER_THAN_STARTDATE(400, "enddate_greater_than_startdate", "Ngày kết thúc phải lớn hơn ngày bắt đầu"),
    PARENT_PROJECT_NOT_FOUND(404, "parent_project_not_found", "Không tìm thấy dự án cha"),
    PROJECT_NOT_FOUND(404, "project_not_found", "Không tìm thấy dự án"),
    PROJECT_MANAGER_NOT_FOUND(404, "project_manager_not_found", "Không tìm thấy quản lý dự án"),

    // ✅ Department-specific errors
    DEPARTMENT_NOT_FOUND(404, "department_not_found", "Không tìm thấy phòng ban"),
    DEPARTMENT_EXIST(400, "department_exist", "Phòng ban đã tồn tại"),
    USER_NOT_FOUND_IN_DEPARTMENT(404, "user_not_found", "Một hoặc nhiều UserID không tìm thấy trong phòng ban"),

    // ✅ Skill-specific errors
    SKILL_NOT_FOUND(404, "skill_not_found", "Không tìm thấy kỹ năng"),
    SKILL_EXIST(400, "skill_exist", "Kỹ năng đã tồn tại"),

    // ✅ Company-specific errors
    COMPANY_NOT_FOUND(404, "department_not_found", "Không tìm thấy công ty"),
    COMPANY_EXIST(400, "department_exist", "Công ty đã tồn tại");

    private final Integer httpStatus;
    private final String code;
    private final String message;

    ErrorEnum(Integer httpStatus, String code, String message) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.message = message;
    }
}