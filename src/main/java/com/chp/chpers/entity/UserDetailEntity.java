package com.chp.chpers.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_detail")
public class UserDetailEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "job_name")
    private String jobName;

    @Column(name = "student_id")
    private String studentId;

    @Column(name = "military_id")
    private String militaryId;

    @Column(name = "address_contact")
    private String addressContact;

    @Column(name = "time_donation")
    private Integer timeDonation;

    @Column(name = "blood_group")
    private String bloodGroup;

    @Column(name = "last_donation_date")
    private LocalDateTime lastDonationDate;

    @Column(name = "has_active_appointment")
    private Boolean hasActiveAppointment;
}