package com.chp.chpers.model.fptai;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import com.chp.chpers.common.deserializer.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class FptAIBackIDResponse {

    @JsonDeserialize(using = StringDeserializer.class)
    private String features;
    @JsonDeserialize(using = NullDoubleDeserialize.class)
    private Double featuresProb;
    @JsonDeserialize(using = CustomLocalDateDeserializer.class)
    @JsonFormat(pattern = "dd/MM/yyyy")
    private LocalDate issueDate;
    @JsonDeserialize(using = NullDoubleDeserialize.class)
    private Double issueDateProb;
    @JsonDeserialize(using = NullListDeserializer.class)
    private Object mrz;
    @JsonDeserialize(using = StringDeserializer.class)
    private String mrzProb;
    @JsonDeserialize(using = NullDoubleDeserialize.class)
    private Double overallScore;
    @JsonDeserialize(using = NullStringDeserialize.class)
    private String issueLoc;
    @JsonDeserialize(using = NullDoubleDeserialize.class)
    private Double issueLocProb;
    @JsonDeserialize(using = StringDeserializer.class)
    private String typeNew;
    @JsonDeserialize(using = StringDeserializer.class)
    private String type;
    @JsonDeserialize(using = NullMrzDetailDeserialize.class)
    private MrzDetails mrzDetails;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class MrzDetails {

        @JsonDeserialize(using = StringDeserializer.class)
        private String id;
        @JsonDeserialize(using = StringDeserializer.class)
        private String name;
        @JsonDeserialize(using = CustomLocalDateDeserializer.class)
        @JsonFormat(pattern = "dd/MM/yyyy")
        private LocalDate doe;
        @JsonDeserialize(using = CustomLocalDateDeserializer.class)
        @JsonFormat(pattern = "dd/MM/yyyy")
        private LocalDate dob;
        @JsonDeserialize(using = StringDeserializer.class)
        private String nationality;
        @JsonDeserialize(using = StringDeserializer.class)
        private String sex;
    }
}
