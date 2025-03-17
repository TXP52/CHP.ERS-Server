package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum CampaignStatusEnum {
    PENDING(0),
    REJECTED(1),
    APPROVED(2);

    private final Integer type;

    public static CampaignStatusEnum map(int value) {
        for (CampaignStatusEnum status : CampaignStatusEnum.values()) {
            if (status.getType() == value) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown campaign status type: " + value);
    }
}