package com.bohoang.decision.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "academic_record")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AcademicRecord {

    @Id
    @Column(name = "student_id", length = 50, nullable = false)
    private String studentId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "student_id")
    private Student student;

    @Column(name = "admission_method", length = 100, nullable = false)
    private String admissionMethod;

    @Column(name = "admission_score", precision = 6, scale = 2, nullable = false)
    private BigDecimal admissionScore;

    @Column(name = "admission_max_score", precision = 6, scale = 2, nullable = false)
    private BigDecimal admissionMaxScore;

    @Column(name = "gpa", precision = 4, scale = 2)
    private BigDecimal gpa;

    @Column(name = "cpa", precision = 4, scale = 2)
    private BigDecimal cpa;

    @Column(name = "conduct_score")
    private Integer conductScore;
}
