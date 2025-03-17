package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
@AllArgsConstructor
public enum InputSource {
    IMAGE("image"),
    FORM("form");

    private final String value;
    private static final Map<String, InputSource> map = new HashMap<>();

    static {
        for (InputSource data : InputSource.values()) {
            map.put(data.value, data);
        }
    }

    public static InputSource of(String s) {
        return map.get(s);
    }
}
