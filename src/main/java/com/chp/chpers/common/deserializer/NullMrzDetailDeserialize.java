package com.chp.chpers.common.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.chp.chpers.common.util.CommonUtil;
import com.chp.chpers.model.fptai.FptAIBackIDResponse.MrzDetails;

import java.io.IOException;

public class NullMrzDetailDeserialize extends JsonDeserializer<MrzDetails> {

    @Override
    public MrzDetails deserialize(JsonParser jsonParser,
                                  DeserializationContext deserializationContext) throws IOException {
        ObjectCodec oc = jsonParser.getCodec();
        if (oc == null) return null;
        JsonNode node = oc.readTree(jsonParser);
        if (node == null) return null;
        String value = node.toString();

        if (value == null || "N/A".equals(value)) {
            return null;
        }
        return CommonUtil.fromJson(value, MrzDetails.class);
    }
}