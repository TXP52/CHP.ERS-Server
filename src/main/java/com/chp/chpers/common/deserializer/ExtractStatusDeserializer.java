package com.chp.chpers.common.deserializer;

import com.chp.chpers.common.constant.ExtractStatus;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

public class ExtractStatusDeserializer extends JsonDeserializer<ExtractStatus> {

    @Override
    public ExtractStatus deserialize(JsonParser jsonParser,
            DeserializationContext deserializationContext) throws IOException {
        String value = jsonParser.getValueAsString();
        return ExtractStatus.of(value);
    }
}
