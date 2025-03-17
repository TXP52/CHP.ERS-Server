package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
@AllArgsConstructor
public enum CardType {
    CCCD_CHIP("cccd_chip"),
    CMND_09("cmnd_09"),
    CMND_12("cmnd_12"),
    CCCD_12("cccd_12");

    private final String value;
    private static final Map<String, CardType> cardTypeMap = new HashMap<>();

    static {
        for (CardType cardType : CardType.values()) {
            cardTypeMap.put(cardType.value, cardType);
        }
    }

    public static CardType of(String s) {
        return cardTypeMap.get(s);
    }
}
