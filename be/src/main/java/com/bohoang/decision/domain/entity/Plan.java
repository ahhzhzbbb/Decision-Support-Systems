package com.bohoang.decision.domain.entity;

import com.bohoang.decision.domain.enums.PlanStatus;
import com.bohoang.decision.domain.enums.SolverStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "plan")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Plan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "plan_id")
    private Integer planId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "period_id", nullable = false)
    private RegistrationPeriod period;

    @Column(name = "plan_name", length = 200, nullable = false)
    private String planName;

    @Column(name = "academic_weight", precision = 6, scale = 4, nullable = false)
    private BigDecimal academicWeight;

    @Column(name = "hardship_weight", precision = 6, scale = 4, nullable = false)
    private BigDecimal hardshipWeight;

    @Column(name = "distance_weight", precision = 6, scale = 4, nullable = false)
    private BigDecimal distanceWeight;

    @Column(name = "freshman_weight", precision = 6, scale = 4, nullable = false)
    private BigDecimal freshmanWeight;

    @Column(name = "renewal_weight", precision = 6, scale = 4, nullable = false)
    private BigDecimal renewalWeight;

    @Column(name = "suitability_weight", precision = 6, scale = 4, nullable = false)
    private BigDecimal suitabilityWeight;

    @Column(name = "min_freshman_ratio", precision = 6, scale = 4, nullable = false)
    @Builder.Default
    private BigDecimal minFreshmanRatio = BigDecimal.ZERO;

    @Column(name = "min_hardship_ratio", precision = 6, scale = 4, nullable = false)
    @Builder.Default
    private BigDecimal minHardshipRatio = BigDecimal.ZERO;

    @Column(name = "objective_value", precision = 14, scale = 4)
    private BigDecimal objectiveValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "solver_status", length = 20, nullable = false)
    private SolverStatus solverStatus;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    @Builder.Default
    private PlanStatus status = PlanStatus.DRAFT;

    @Column(name = "baseline_capacity_k0")
    private Integer baselineCapacityK0;

    @Column(name = "allocated_count_k")
    private Integer allocatedCountK;

    @Column(name = "solve_time_ms")
    private Long solveTimeMs;

    @Column(name = "solver_note", columnDefinition = "TEXT")
    private String solverNote;
}
