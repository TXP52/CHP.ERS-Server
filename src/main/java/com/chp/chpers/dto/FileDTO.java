package com.chp.chpers.dto;

public class FileDTO {
    public record FileResponse(
            String id,
            String name,
            String url,
            Long size
    ) {}
}