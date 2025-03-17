package com.chp.chpers.common.validator;

import com.chp.chpers.common.constant.ErrorEnum;
import com.chp.chpers.common.exception.APIException;

import java.util.regex.Pattern;

public class EmailValidator {

    private static final String REGEX = "^[\\w!#$%&'*+/=?`{|}~^-]+(?:\\.[\\w!#$%&'*+/=?`{|}~^-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,6}$";
    private static final Pattern pattern = Pattern.compile(REGEX);

    public static void validateEmail(String email) {
        if (email == null || !pattern.matcher(email).matches()) {
            throw new APIException(ErrorEnum.INVALID_EMAIL_FORMAT);
        }
    }

}
