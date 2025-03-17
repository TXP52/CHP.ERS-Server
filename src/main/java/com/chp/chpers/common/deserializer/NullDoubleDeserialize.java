package com.chp.chpers.common.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

public class NullDoubleDeserialize extends JsonDeserializer<Double> {

    @Override
    public Double deserialize(JsonParser jsonParser,
                              DeserializationContext deserializationContext) throws IOException {
        String value = jsonParser.getValueAsString();
        if (value == null || "N/A".equals(value) ||  !value.matches("\\d{1,13}(\\.\\d*)?")) {
            return null;
        }
        return Double.parseDouble(value);
    }
}