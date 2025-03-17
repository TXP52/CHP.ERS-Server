package com.chp.chpers.dto.user;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.chp.chpers.common.constant.ExtractStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UserFullInfoResponse {
    // User info
    private Long userId;
    private String username;
    private String email;
    private String mobile;
    private Boolean enable;
    private Integer status;
    private Long organizationId;
    private String organizationName;
    
    // User Detail info
    private String jobName;
    private String studentId;
    private String militaryId;
    private String addressContact;
    private Integer timeDonation;
    private String bloodGroup;
    
    // Extract info
    private String extractId;
    private Boolean isActive;
    private ExtractStatus extractStatus;
    
    // User Card info 
    private String cardId;
    private String fullName;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dob;
    private String gender;
    private String national;
    private String ethnicity;
    private String home;
    private String address;
    private LocalDate doe;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private String issueLoc;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate issueDate;
}
