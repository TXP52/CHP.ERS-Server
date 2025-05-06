package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "Task")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "parent_id")
    private TaskEntity parent;
    
    @ManyToOne
    @JoinColumn(name = "project_id")
    private ProjectEntity project;
    
    private Integer heading;
    private String title;
    private String content;
    private String status;
    private LocalDateTime deadline;
    private String note;
    
    @Column(name = "new_deadline")
    private LocalDate newDeadline;
    
    @Column(name = "request_status")
    private Byte requestStatus;
    
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
    private Boolean isDeleted;
    
    @Version
    private Integer version;
    
    private String history;
    
    @OneToMany(mappedBy = "parent")
    private Set<TaskEntity> childTasks = new HashSet<>();
    
    @OneToMany(mappedBy = "task")
    private Set<CommentEntity> comments = new HashSet<>();
    
    @OneToMany(mappedBy = "task")
    private Set<UserTaskEntity> userTasks = new HashSet<>();
}