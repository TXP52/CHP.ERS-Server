package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
@AllArgsConstructor
public enum ExtractStatus {
    INITIAL("initial"),
    CARD_PENDING("card_pending"),
    CARD_MATCHED("card_matched"),
    CONFIRM_MATCHED("confirm_matched"),
    CARD_REJECT("card_rejected"),
    CONFIRM_REJECTED("confirm_rejected");

    private final String value;
    private static final Map<String, ExtractStatus> extractStatusMap = new HashMap<>();

    static {
        for (ExtractStatus extractStatus : ExtractStatus.values()) {
            extractStatusMap.put(extractStatus.value, extractStatus);
        }
    }

    public static ExtractStatus of(String s) {
        return extractStatusMap.get(s);
    }
}