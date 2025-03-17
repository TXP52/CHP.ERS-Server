package com.chp.chpers.model.fptai;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.chp.chpers.common.deserializer.CustomLocalDateDeserializer;
import com.chp.chpers.common.deserializer.NullDoubleDeserialize;
import com.chp.chpers.common.deserializer.NullStringDeserialize;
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
public class FptAIFrontIDResponse {
  @JsonDeserialize(using = NullStringDeserialize.class)
  private String id;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double idProb;
  @JsonDeserialize(using = NullStringDeserialize.class)
  private String name;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double nameProb;
  @JsonDeserialize(using = CustomLocalDateDeserializer.class)
  @JsonFormat(pattern = "dd/MM/yyyy")
  private LocalDate dob;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double dobProb;
  @JsonDeserialize(using = NullStringDeserialize.class)
  private String sex;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double sexProb;
  @JsonDeserialize(using = NullStringDeserialize.class)
  private String nationality;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double nationalityProb;
  @JsonDeserialize(using = NullStringDeserialize.class)
  private String home;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double homeProb;
  @JsonDeserialize(using = NullStringDeserialize.class)
  private String address;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double addressProb;
  @JsonDeserialize(using = CustomLocalDateDeserializer.class)
  @JsonFormat(pattern = "dd/MM/yyyy")
  private LocalDate doe;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double doeProb;
  @JsonDeserialize(using = NullDoubleDeserialize.class)
  private Double overallScore;
  private AddressEntities addressEntities;
  @JsonDeserialize(using = NullStringDeserialize.class)
  private String typeNew;
  @JsonDeserialize(using = NullStringDeserialize.class)
  private String type;

  @Getter
  @Setter
  @NoArgsConstructor
  @AllArgsConstructor
  @Builder
  @JsonIgnoreProperties(ignoreUnknown = true)
  @JsonInclude(JsonInclude.Include.NON_NULL)
  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  public static class AddressEntities {
    @JsonDeserialize(using = NullStringDeserialize.class)
    private String province;
    @JsonDeserialize(using = NullStringDeserialize.class)
    private String district;
    @JsonDeserialize(using = NullStringDeserialize.class)
    private String ward;
    @JsonDeserialize(using = NullStringDeserialize.class)
    private String street;
  }
}
