package com.chp.chpers.common.util;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

import com.chp.chpers.common.constant.UserTaskEnum;
import com.chp.chpers.entity.TaskEntity;
import com.chp.chpers.entity.UserTaskEntity;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.MDC;

import static com.chp.chpers.util.CommonUtils.MAPPER;

public class LogUtil {

    public static void generateCorrelationId() {
        SecureRandom secureRandom = new SecureRandom();
        byte[] randomBytes = new byte[20];
        secureRandom.nextBytes(randomBytes);
        String correlationId = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        MDC.put("correlationId", correlationId);
    }

}
