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

import java.math.BigDecimal;

@Entity
@Table(name = "building")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Building {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "building_id")
    private Integer buildingId;

    @Column(name = "building_name", length = 150, nullable = false, unique = true)
    private String buildingName;

    @Column(name = "distance_to_campus", precision = 8, scale = 2, nullable = false)
    private BigDecimal distanceToCampus;

    @Column(name = "has_elevator", nullable = false)
    @Builder.Default
    private Boolean hasElevator = false;
}
