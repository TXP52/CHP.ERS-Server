package com.chp.chpers.common.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

public class NullListDeserializer extends JsonDeserializer<List<String>> {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public List<String> deserialize(JsonParser jsonParser,
            DeserializationContext deserializationContext) throws IOException {
        Object value = jsonParser.readValueAs(Object.class);
        if (value == null || "N/A".equals(value)) {
            return Collections.emptyList();
        }
        return objectMapper.convertValue(value, new TypeReference<>() {
        });
    }
}