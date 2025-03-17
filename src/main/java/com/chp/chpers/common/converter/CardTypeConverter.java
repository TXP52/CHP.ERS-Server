package com.chp.chpers.common.converter;

import com.chp.chpers.common.constant.CardType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class CardTypeConverter implements AttributeConverter<CardType, String> {

    @Override
    public String convertToDatabaseColumn(CardType attribute) {
        return attribute.getValue();
    }

    @Override
    public CardType convertToEntityAttribute(String dbData) {
        return CardType.of(dbData);
    }
}