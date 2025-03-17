package com.chp.chpers.dto.user;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS) // Thay đổi từ NON_NULL thành ALWAYS
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UserDetailResponse {
    private String mobile;
    private String email;
    private String jobName;
    private String studentId;
    private String militaryId;
    private String addressContact;
    private Integer timeDonation;
    private String bloodGroup;
    private Long organizationId;
}
