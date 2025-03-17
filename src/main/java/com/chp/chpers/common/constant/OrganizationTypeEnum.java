package com.chp.chpers.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum OrganizationTypeEnum {
    BLOOD_RECEIVING_UNIT(1),
    BLOOD_DONATION_ORGANIZATION(2),
    OTHER(3);


    private final Integer type;
}