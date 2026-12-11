package com.bohoang.decision.repository;

import com.bohoang.decision.domain.entity.Plan;
import com.bohoang.decision.domain.enums.PlanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PlanRepository extends JpaRepository<Plan, Integer> {

    List<Plan> findByPeriodPeriodIdOrderByCreatedAtDescPlanIdDesc(Integer periodId);

    Optional<Plan> findByPeriodPeriodIdAndStatus(Integer periodId, PlanStatus status);

    @Query("SELECT p FROM Plan p JOIN FETCH p.period WHERE p.planId = :planId")
    Optional<Plan> findByIdWithPeriod(Integer planId);
}
