package com.chp.chpers.common.deserializer;

import com.chp.chpers.common.constant.CardType;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

public class CardTypeDeserializer extends JsonDeserializer<CardType> {

    @Override
    public CardType deserialize(JsonParser jsonParser,
            DeserializationContext deserializationContext) throws IOException {
        String value = jsonParser.getValueAsString();
        return CardType.of(value);
    }
}
