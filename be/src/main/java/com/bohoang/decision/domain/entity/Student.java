package com.bohoang.decision.domain.entity;

import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "student")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student {

    @Id
    @Column(name = "student_id", length = 50, nullable = false)
    private String studentId;

    @Column(name = "full_name", length = 200, nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 10, nullable = false)
    private Gender gender;

    @Column(name = "enrollment_year", nullable = false)
    private Integer enrollmentYear;

    @Column(name = "major", length = 150, nullable = false)
    private String major;

    @Column(name = "hometown", length = 150, nullable = false)
    private String hometown;

    @Column(name = "distance_km", precision = 10, scale = 2, nullable = false)
    private BigDecimal distanceKm;

    @Enumerated(EnumType.STRING)
    @Column(name = "economic_status", length = 20, nullable = false)
    private EconomicStatus economicStatus;

    @Column(name = "policy_priority", nullable = false)
    @Builder.Default
    private Boolean policyPriority = false;

    @Column(name = "needs_accessible_room", nullable = false)
    @Builder.Default
    private Boolean needsAccessibleRoom = false;

    @OneToOne(mappedBy = "student", fetch = FetchType.LAZY)
    private AcademicRecord academicRecord;
}
