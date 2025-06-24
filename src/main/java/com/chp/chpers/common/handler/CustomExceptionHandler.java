package com.chp.chpers.common.handler;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.ApprovalPendingException;
import com.chp.chpers.common.exception.ErrorResponse;
import com.chp.chpers.common.exception.InputValidationException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.http.HttpStatus;

import java.nio.file.AccessDeniedException;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@ControllerAdvice
public class CustomExceptionHandler extends ResponseEntityExceptionHandler {

    // ✅ HIGHEST PRIORITY - APIException phải được handle đầu tiên
    @ExceptionHandler(value = APIException.class)
    public ResponseEntity<?> handleAPIException(APIException ex) {
        log.info("APIException caught: {} | ErrorCode: {} | HttpStatus: {}",
                ex.getMessage(), ex.getErrorCode(), ex.getHttpStatus());
        return createResponse(ex, ex.getMessage());
    }

    // ✅ AUTHENTICATION EXCEPTIONS - handle riêng cho login
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<?> handleBadCredentialsException(BadCredentialsException ex) {
        log.warn("Bad credentials: {}", ex.getMessage());
        APIException apiException = new APIException(ErrorEnum.INVALID_CREDENTIALS);
        return createResponse(apiException, "Sai tên đăng nhập hoặc mật khẩu");
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<?> handleDisabledException(DisabledException ex) {
        log.warn("Account disabled: {}", ex.getMessage());
        APIException apiException = new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Tài khoản đã bị vô hiệu hóa");
        return createResponse(apiException, apiException.getMessage());
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<?> handleLockedException(LockedException ex) {
        log.warn("Account locked: {}", ex.getMessage());
        APIException apiException = new APIException(ErrorEnum.INVALID_INPUT_COMMON, "Tài khoản đã bị khóa");
        return createResponse(apiException, apiException.getMessage());
    }

    // ✅ GENERIC AUTHENTICATION EXCEPTION
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<?> handleAuthenticationException(AuthenticationException ex) {
        log.warn("Authentication failed: {}", ex.getMessage());
        APIException apiException = new APIException(ErrorEnum.INVALID_CREDENTIALS);
        return createResponse(apiException, "Đăng nhập thất bại");
    }

    // ✅ ACCESS DENIED
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDeniedException(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        APIException apiException = new APIException(ErrorEnum.ACCESS_DENIED);
        return createResponse(apiException, apiException.getMessage());
    }

    // ✅ INPUT VALIDATION
    @ExceptionHandler(value = InputValidationException.class)
    public ResponseEntity<?> handleInputValidation(InputValidationException ex) {
        log.warn("Input validation error: {}", ex.getError());
        APIException apiException = new APIException(ErrorEnum.INVALID_INPUT);
        return createResponse(apiException, "Dữ liệu đầu vào không hợp lệ", ex.getError());
    }

    // ✅ METHOD ARGUMENT NOT VALID
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        log.warn("Method argument not valid: {}", ex.getMessage());

        InputValidationException inputValidationException = new InputValidationException(
                ex.getBindingResult());
        APIException apiException = new APIException(ErrorEnum.INVALID_INPUT);

        return (ResponseEntity<Object>) createResponse(apiException,
                "Dữ liệu đầu vào không hợp lệ", inputValidationException.getError());
    }

    // ✅ RUNTIME EXCEPTIONS - Specific types
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> handleIllegalArgumentException(IllegalArgumentException ex) {
        log.warn("Illegal argument: {}", ex.getMessage());
        APIException apiException = new APIException(ErrorEnum.INVALID_INPUT_COMMON, ex.getMessage());
        return createResponse(apiException, apiException.getMessage());
    }

    @ExceptionHandler(NullPointerException.class)
    public ResponseEntity<?> handleNullPointerException(NullPointerException ex) {
        log.error("Null pointer exception", ex);
        APIException apiException = new APIException(ErrorEnum.INTERNAL_SERVER_ERROR);
        return createResponse(apiException, "Lỗi hệ thống - tham chiếu null");
    }

    // ✅ LOWEST PRIORITY - Generic Exception Handler
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleAllException(Exception ex) {
        log.error("Unhandled exception of type: {} | Message: {}",
                ex.getClass().getSimpleName(), ex.getMessage(), ex);
        APIException apiException = new APIException(ErrorEnum.INTERNAL_SERVER_ERROR);
        return createResponse(apiException, "Đã xảy ra lỗi không mong muốn");
    }

    /**
     * Bắt ApprovalPendingException và trả về HTTP 202 Accepted.
     * Đây là một luồng thành công, không phải lỗi.
     */
    @ExceptionHandler(value = ApprovalPendingException.class)
    public ResponseEntity<APIResponse<Object>> handleApprovalPendingException(ApprovalPendingException ex) {
        log.info("Approval Pending: {}", ex.getMessage());

        // Tạo một body response tùy chỉnh để trả về ID của yêu cầu
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("approvalRequestId", ex.getApprovalRequestId());

        APIResponse<Object> apiResponse = new APIResponse<>();
        apiResponse.setSuccess(true); // Gửi yêu cầu thành công
        apiResponse.setHttpStatus(HttpStatus.ACCEPTED.value());
        apiResponse.setMessage("Yêu cầu của bạn đã được gửi và đang chờ phê duyệt.");
        apiResponse.setData(responseData);

        return new ResponseEntity<>(apiResponse, HttpStatus.ACCEPTED);
    }



    // ============= HELPER METHODS =============

    private ResponseEntity<?> createResponse(APIException apiException, String message) {
        return createResponse(apiException, message, null);
    }

    private <T> ResponseEntity<?> createResponse(APIException apiException, String message, T data) {
        APIResponse<T> responseObject = new APIResponse<>();

        try {
            // Set error code
            responseObject.setErrorCode(apiException.getErrorCode());
            responseObject.setSuccess(false);

            // Set message
            if (!StringUtils.isBlank(message)) {
                responseObject.setMessage(message);
            } else {
                responseObject.setMessage(apiException.getMessage());
            }

            // Set data if available
            if (data != null) {
                responseObject.setData(data);
            }

            // Set traceId safely
            responseObject.setTraceId(getTraceId());

            // Set HTTP status
            Integer httpStatus = apiException.getHttpStatus();
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json; charset=utf-8");

            return new ResponseEntity<>(responseObject, headers,
                    HttpStatus.valueOf(httpStatus != null ? httpStatus : 500));

        } catch (Exception ex) {
            log.error("Critical error in createResponse", ex);
            return createFallbackResponse(apiException);
        }
    }

    private ResponseEntity<?> createFallbackResponse(APIException apiException) {
        APIResponse<Object> fallbackResponse = new APIResponse<>();
        fallbackResponse.setErrorCode(apiException.getErrorCode());
        fallbackResponse.setMessage(apiException.getMessage());
        fallbackResponse.setTraceId(generateTraceId());
        fallbackResponse.setSuccess(false);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", "application/json; charset=utf-8");

        return new ResponseEntity<>(fallbackResponse, headers,
                HttpStatus.valueOf(apiException.getHttpStatus() != null ? apiException.getHttpStatus() : 500));
    }

    private String getTraceId() {
        try {
            String traceId = MDC.get("traceId");
            return traceId != null ? traceId : generateTraceId();
        } catch (Exception ex) {
            log.debug("Failed to get traceId from MDC: {}", ex.getMessage());
            return generateTraceId();
        }
    }

    private String generateTraceId() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }
}