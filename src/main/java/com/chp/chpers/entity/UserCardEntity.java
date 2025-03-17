package com.chp.chpers.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.chp.chpers.common.constant.InputSource;
import com.chp.chpers.common.converter.InputSourceConverter;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_card")
public class UserCardEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "id")
    private Long id;
    @Column(name = "extract_id")
    private String extractId;
    @Column(name = "card_id")
    private String cardId;
    @Column(name = "name")
    private String name;
    @Column(name = "dob")
    private LocalDate dob;
    @Column(name = "gender")
    private String gender;
    @Column(name = "national")
    private String national;
    @Column(name = "ethnicity")
    private String ethnicity;
    @Column(name = "home")
    private String home;
    @Column(name = "address")
    private String address;
    @Column(name = "doe")
    private LocalDate doe;
    @Column(name = "issue_loc")
    private String issueLoc;
    @Column(name = "issue_date")
    private LocalDate issueDate;
    @Column(name = "features")
    private String features;
    @Column(name = "data", columnDefinition = "LONGTEXT")
    private String data;
    @Column(name = "score_front")
    private Double scoreFront;
    @Column(name = "score_back")
    private Double scoreBack;
    @Column(name = "images")
    private String images;
    @Convert(converter = InputSourceConverter.class)
    @Column(name = "input_source")
    private InputSource inputSource;
    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "created_at")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS")
    private LocalDateTime updatedAt;
}