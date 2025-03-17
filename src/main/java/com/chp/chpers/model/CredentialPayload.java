package com.chp.chpers.model;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CredentialPayload {
    private Long userId;
    private String username;
}
