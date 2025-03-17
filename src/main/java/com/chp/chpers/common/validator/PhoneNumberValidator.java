package com.chp.chpers.common.validator;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.apache.commons.lang3.StringUtils;

public class PhoneNumberValidator implements ConstraintValidator<ValidPhoneNumber, String> {

    @Override
    public boolean isValid(String phoneNumber, ConstraintValidatorContext context) {
        boolean isValid = StringUtils.isNotBlank(phoneNumber);

        if (!isValid) {
            throw new APIException(ErrorEnum.INVALID_MOBILE_FORMAT);
        }

        if (!StringUtils.isNumeric(phoneNumber)) {
            isValid = false;
        }

        if (!phoneNumber.startsWith("0") && !phoneNumber.startsWith("84") && !phoneNumber.startsWith("+84")) {
            isValid = false;
        }

        if (phoneNumber.length() > 15 || phoneNumber.length() < 10) {
            isValid = false;
        }

        return isValid;
    }
}
