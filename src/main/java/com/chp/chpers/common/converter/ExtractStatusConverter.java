package com.chp.chpers.common.converter;


import com.chp.chpers.common.constant.ExtractStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ExtractStatusConverter implements AttributeConverter<ExtractStatus, String> {

    @Override
    public String convertToDatabaseColumn(ExtractStatus attribute) {
        return attribute.getValue();
    }

    @Override
    public ExtractStatus convertToEntityAttribute(String dbData) {
        return ExtractStatus.of(dbData);
    }
}
