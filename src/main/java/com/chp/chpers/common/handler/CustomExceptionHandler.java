package com.chp.chpers.common.handler;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.dto.APIResponse;
import com.chp.chpers.common.exception.APIException;
import com.chp.chpers.common.exception.InputValidationException;
import java.nio.file.AccessDeniedException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@ControllerAdvice
public class CustomExceptionHandler extends ResponseEntityExceptionHandler {

    @SuppressWarnings("java:S1452")
    @ExceptionHandler(value = APIException.class)
    public ResponseEntity<?> handleAPIException(APIException ex) {
        log.debug("APIException caught: {}", ex.getMessage(), ex);
        return createResponse(ex, ex.getMessage());
    }

    @SuppressWarnings("java:S1452")
    @ExceptionHandler(value = InputValidationException.class)
    public ResponseEntity<?> handleInputValidation(InputValidationException ex) {
        log.error("InputValidation", ex);
        APIException apiException = new APIException(ErrorEnum.INVALID_INPUT);
        apiException.initCause(ex.getCause());
        return createResponse(apiException, null, ex.getError());
    }

    @SuppressWarnings("java:S1452")
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleAllException(Exception exc) {
        log.error("Unhandled exception caught", exc);
        APIException ge = new APIException(ErrorEnum.INTERNAL_SERVER_ERROR);
        ge.initCause(exc.getCause());
        return createResponse(ge, ge.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDeniedException(AccessDeniedException exc) {
        log.error("AccessDeniedException", exc);
        APIException ge = new APIException(ErrorEnum.ACCESS_DENIED);
        ge.initCause(exc.getCause());
        return createResponse(ge, exc.getMessage());
    }

    @SuppressWarnings("all")
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        log.error("ArgumentNotValidException", ex);
        InputValidationException inputValidationException = new InputValidationException(
                ex.getBindingResult());
        APIException ge = new APIException(ErrorEnum.INVALID_INPUT);
        ge.initCause(ex.getCause());
        return (ResponseEntity<Object>) createResponse(ge, ge.getMessage(),
                inputValidationException.getError());
    }

    private ResponseEntity<?> createResponse(APIException ge, String message) {
        return createResponse(ge, message, null);
    }

    private <T> ResponseEntity<?> createResponse(APIException ge, String message, T data) {
        APIResponse<T> responseObject = new APIResponse<>();
        
        try {
            // ✅ Safe setting của error code
            responseObject.setErrorCode(ge.getErrorCode());
            
            // ✅ Safe setting của message
            if (!StringUtils.isBlank(message)) {
                responseObject.setMessage(message);
            } else {
                responseObject.setMessage(ge.getMessage());
            }
            
            // ✅ Safe setting của data
            if (data != null) {
                responseObject.setData(data);
            }
            
            // ✅ Safe setting của traceId với fallback
            try {
                String traceId = MDC.get("traceId");
                responseObject.setTraceId(traceId != null ? traceId : generateTraceId());
            } catch (Exception traceEx) {
                log.warn("Failed to get traceId from MDC, using generated one", traceEx);
                responseObject.setTraceId(generateTraceId());
            }
            
            // ✅ Safe setting của httpStatus
            Integer httpStatus = ge.getHttpStatus();
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json; charset=utf-8");
            
            return new ResponseEntity<>(responseObject, headers,
                    HttpStatus.valueOf(httpStatus != null ? httpStatus : 400));
                    
        } catch (Exception ex) {
            log.error("Error creating error response, falling back to basic response", ex);
            
            // ✅ Fallback response nếu có lỗi trong createResponse
            APIResponse<T> fallbackResponse = new APIResponse<>();
            fallbackResponse.setErrorCode(ge.getErrorCode());
            fallbackResponse.setMessage(ge.getMessage());
            fallbackResponse.setTraceId(generateTraceId());
            fallbackResponse.setSuccess(false);
            
            HttpHeaders headers = new HttpHeaders();
            headers.set("Content-Type", "application/json; charset=utf-8");
            
            return new ResponseEntity<>(fallbackResponse, headers, HttpStatus.BAD_REQUEST);
        }
    }
    
    /**
     * ✅ Generate traceId nếu MDC không available
     */
    private String generateTraceId() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }
}