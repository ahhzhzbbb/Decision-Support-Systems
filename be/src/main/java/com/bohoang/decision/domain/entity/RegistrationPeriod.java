package com.bohoang.decision.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "registration_period")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegistrationPeriod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "period_id")
    private Integer periodId;

    @Column(name = "academic_year", length = 20, nullable = false)
    private String academicYear;

    @Column(name = "semester", nullable = false)
    private Integer semester;

    @Column(name = "registration_start", nullable = false)
    private LocalDate registrationStart;

    @Column(name = "registration_end", nullable = false)
    private LocalDate registrationEnd;

    @Column(name = "stay_start", nullable = false)
    private LocalDate stayStart;

    @Column(name = "stay_end", nullable = false)
    private LocalDate stayEnd;

    /**
     * Parses the starting calendar year from academicYear (e.g. "2026-2027" -> 2026).
     */
    public int getAcademicStartYear() {
        String digits = academicYear.replaceAll("[^0-9].*$", "");
        return Integer.parseInt(digits);
    }
}
