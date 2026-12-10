package com.bohoang.decision.repository;

import com.bohoang.decision.domain.entity.Building;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BuildingRepository extends JpaRepository<Building, Integer> {

    Optional<Building> findByBuildingName(String buildingName);
}
