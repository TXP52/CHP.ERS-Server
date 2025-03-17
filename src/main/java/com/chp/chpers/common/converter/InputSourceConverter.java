package com.chp.chpers.common.converter;

import com.chp.chpers.common.constant.InputSource;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class InputSourceConverter implements AttributeConverter<InputSource, String> {

    @Override
    public String convertToDatabaseColumn(InputSource attribute) {
        return attribute.getValue();
    }

    @Override
    public InputSource convertToEntityAttribute(String dbData) {
        return InputSource.of(dbData);
    }
}
