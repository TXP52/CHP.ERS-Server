package com.chp.chpers.dto.notification;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationListResponse {
    private Long id;
    private String title;
    private String content;
    private boolean status;
    private Integer type;
    private String link;
    @JsonFormat(pattern = "HH:mm:ss dd/MM/yyyy")
    private LocalDateTime created;

    public NotificationListResponse(Long id, String title, String content, String link, boolean status, Integer type, LocalDateTime created) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.link = link;
        this.status = status;
        this.type = type;
        this.created = created;
    }
}


