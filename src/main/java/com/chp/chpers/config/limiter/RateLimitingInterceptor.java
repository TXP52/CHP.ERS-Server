package com.chp.chpers.config.limiter;

import com.chp.chpers.common.dto.APIResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.beans.factory.annotation.Value; // Thêm import này



@Component
@RequiredArgsConstructor
public class RateLimitingInterceptor implements HandlerInterceptor {


    private final RateLimitingService rateLimitingService;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String ipAddress = getClientIp(request);
        String requestUri = request.getRequestURI();
        Bucket tokenBucket;

        //    @Value("${rate.limiting.enabled:true}")
        boolean enabled = true;
        if (!enabled) {
            return true;
        }

        if (requestUri.startsWith("/auth/login") || requestUri.startsWith("/auth/google")) {
            tokenBucket = rateLimitingService.resolveAuthBucket(ipAddress);
        } else {
            tokenBucket = rateLimitingService.resolveGeneralBucket(ipAddress);
        }

        ConsumptionProbe probe = tokenBucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            response.addHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));
            return true;

        } else {

            long waitForRefillSeconds = probe.getNanosToWaitForRefill() / 1_000_000_000;
            response.addHeader("X-Rate-Limit-Retry-After-Seconds", String.valueOf(waitForRefillSeconds));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            APIResponse<Object> apiResponse = new APIResponse<>();
            apiResponse.setSuccess(false);
            apiResponse.setHttpStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            apiResponse.setErrorCode("rate_limit_exceeded");
            apiResponse.setMessage("Bạn đã gửi quá nhiều yêu cầu. Vui lòng thử lại sau.");
            response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
            return false;
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip.split(",")[0];
    }
}
