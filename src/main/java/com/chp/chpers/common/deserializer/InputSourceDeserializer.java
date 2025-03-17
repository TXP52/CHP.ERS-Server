package com.chp.chpers.common.deserializer;

import com.chp.chpers.common.constant.InputSource;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

public class InputSourceDeserializer extends JsonDeserializer<InputSource> {

    @Override
    public InputSource deserialize(JsonParser jsonParser,
                                   DeserializationContext deserializationContext) throws IOException {
        String value = jsonParser.getValueAsString();
        return InputSource.of(value);
    }
}