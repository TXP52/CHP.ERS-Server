package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "DocumentFile")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentFileEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "document_id")
    private DocumentEntity document;
    
    @Column(name = "file_url")
    private String fileUrl;
    
    private Byte order;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
}