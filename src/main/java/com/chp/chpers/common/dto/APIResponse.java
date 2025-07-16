package com.chp.chpers.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.http.ResponseEntity;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class APIResponse<T> {

    private String errorCode;
    private String errorType;
    private Integer httpStatus;
    private String code;
    private String message;
    private String traceId;
    private @Builder.Default Boolean success = Boolean.FALSE;

    private T data;

    public static <V> ResponseEntity<APIResponse<V>> build(V model) {
        APIResponse<V> response = new APIResponse<>();
        response.success = true;
        response.data = model;

        return ResponseEntity.ok(response);
    }

    public static <V> ResponseEntity<APIResponse<V>> build(V model, String message) {
        APIResponse<V> response = new APIResponse<>();
        response.setSuccess(true);
        response.setMessage(message);
        response.setData(model);
        return ResponseEntity.ok(response);
    }
}