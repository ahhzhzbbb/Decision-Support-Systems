package com.bohoang.decision.service;

import com.bohoang.decision.domain.entity.Assignment;
import com.bohoang.decision.domain.entity.Plan;
import com.bohoang.decision.domain.enums.RoomStatus;
import com.bohoang.decision.domain.enums.SolverStatus;
import com.bohoang.decision.engine.AllocationSolver;
import com.bohoang.decision.engine.MetricsCalculator;
import com.bohoang.decision.engine.model.AssignmentOutcome;
import com.bohoang.decision.engine.model.PlanMetrics;
import com.bohoang.decision.engine.model.PolicyParameters;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.SolveResult;
import com.bohoang.decision.engine.model.WhatIfOverride;
import com.bohoang.decision.repository.AssignmentRepository;
import com.bohoang.decision.repository.PlanRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * In-memory What-if sensitivity analysis (Section 7.4).
 * Never mutates official room or application tables in PostgreSQL.
 */
@Service
@RequiredArgsConstructor
public class WhatIfService {

    private final ProblemLoaderService problemLoaderService;
    private final AllocationSolver allocationSolver;
    private final MetricsCalculator metricsCalculator;
    private final PlanRepository planRepository;
    private final AssignmentRepository assignmentRepository;

    @Value("${dss.solver.time-limit-seconds:30}")
    private int defaultTimeLimitSeconds = 30;

    public record RoomOverrideInput(
            int roomId,
            RoomStatus status,
            Integer reservedSlots,
            Double monthlyPrice
    ) {
    }

    public record WhatIfRequest(
            Integer baselinePlanId,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double academicWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double hardshipWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double distanceWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double freshmanWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double renewalWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double suitabilityWeight,
            @DecimalMin("0.0") @DecimalMax("1.0") Double minFreshmanRatio,
            @DecimalMin("0.0") @DecimalMax("1.0") Double minHardshipRatio,
            Double priceMultiplier,
            Set<Integer> additionalMaintenanceRoomIds,
            Map<Integer, Integer> additionalReservedSlotsByRoom,
            List<RoomOverrideInput> roomOverrides,
            Integer timeLimitSeconds
    ) {
    }

    public record WhatIfDeltaSummary(
            int baselinePlanId,
            String baselinePlanName,
            int allocatedCountDelta,
            int availableSlotsDelta,
            Double avgAcademicScoreDelta,
            Double hardshipSupportRateDelta,
            Double freshmanSupportRateDelta,
            Double avgSuitabilityScoreDelta,
            int gainedSeatCount,
            int lostSeatCount,
            int roomChangedCount
    ) {
    }

    public record WhatIfResponse(
            int periodId,
            boolean persistedToDatabase,
            SolverStatus solverStatus,
            int baselineCapacityK0,
            int allocatedCountK,
            int capacityLossDueToQuotas,
            Double objectiveValue,
            long solveTimeMs,
            String solverNote,
            PlanMetrics simulatedMetrics,
            PlanMetrics baselineMetrics,
            WhatIfDeltaSummary deltaSummary
    ) {
    }

    @Transactional(readOnly = true)
    public WhatIfResponse simulate(int periodId, WhatIfRequest request) {
        PolicyParameters policy = new PolicyParameters(
                request.academicWeight(),
                request.hardshipWeight(),
                request.distanceWeight(),
                request.freshmanWeight(),
                request.renewalWeight(),
                request.suitabilityWeight(),
                request.minFreshmanRatio() != null ? request.minFreshmanRatio() : 0.0,
                request.minHardshipRatio() != null ? request.minHardshipRatio() : 0.0,
                true,
                request.timeLimitSeconds() != null ? request.timeLimitSeconds() : defaultTimeLimitSeconds
        );
        policy.validate();

        List<WhatIfOverride.RoomOverride> roomOverrides = request.roomOverrides() == null
                ? List.of()
                : request.roomOverrides().stream()
                .map(ro -> new WhatIfOverride.RoomOverride(ro.roomId(), ro.status(), ro.reservedSlots(), ro.monthlyPrice()))
                .toList();

        WhatIfOverride override = new WhatIfOverride(
                request.priceMultiplier(),
                request.additionalMaintenanceRoomIds() != null ? request.additionalMaintenanceRoomIds() : Set.of(),
                request.additionalReservedSlotsByRoom() != null ? request.additionalReservedSlotsByRoom() : Map.of(),
                roomOverrides
        );

        ProblemInstance simulatedProblem = problemLoaderService.loadProblemInstance(periodId, override);
        SolveResult simResult = allocationSolver.solve(simulatedProblem, policy);
        PlanMetrics simMetrics = metricsCalculator.calculate(simulatedProblem, simResult.assignments());

        PlanMetrics baselineMetrics = null;
        WhatIfDeltaSummary deltaSummary = null;

        if (request.baselinePlanId() != null) {
            Plan basePlan = planRepository.findByIdWithPeriod(request.baselinePlanId())
                    .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phương án gốc planId=" + request.baselinePlanId()));
            if (!basePlan.getPeriod().getPeriodId().equals(periodId)) {
                throw new IllegalArgumentException("baselinePlanId không thuộc đợt periodId=" + periodId);
            }
            ProblemInstance baseProblem = problemLoaderService.loadProblemInstance(periodId, null);
            List<Assignment> baseAsgs = assignmentRepository.findAllByPlanIdWithDetails(basePlan.getPlanId());
            baselineMetrics = metricsCalculator.calculate(baseProblem, PlanService.toOutcomes(baseAsgs));

            Map<Integer, Integer> baseRoomByApp = baseAsgs.stream()
                    .collect(Collectors.toMap(
                            a -> a.getId().getApplicationId(),
                            a -> a.getRoom() != null ? a.getRoom().getRoomId() : -1,
                            (a, b) -> a
                    ));
            Map<Integer, Integer> simRoomByApp = simResult.assignments().stream()
                    .collect(Collectors.toMap(
                            AssignmentOutcome::applicationId,
                            a -> a.roomId() != null ? a.roomId() : -1,
                            (a, b) -> a
                    ));

            int gained = 0, lost = 0, changed = 0;
            for (Integer appId : baseRoomByApp.keySet()) {
                int bRoom = baseRoomByApp.getOrDefault(appId, -1);
                int sRoom = simRoomByApp.getOrDefault(appId, -1);
                if (bRoom == -1 && sRoom != -1) gained++;
                else if (bRoom != -1 && sRoom == -1) lost++;
                else if (bRoom != -1 && !Objects.equals(bRoom, sRoom)) changed++;
            }

            deltaSummary = new WhatIfDeltaSummary(
                    basePlan.getPlanId(),
                    basePlan.getPlanName(),
                    simMetrics.allocatedCount() - baselineMetrics.allocatedCount(),
                    simMetrics.totalAvailableSlots() - baselineMetrics.totalAvailableSlots(),
                    diffNullable(simMetrics.avgAcademicScore(), baselineMetrics.avgAcademicScore()),
                    diffNullable(simMetrics.hardshipSupportRate(), baselineMetrics.hardshipSupportRate()),
                    diffNullable(simMetrics.freshmanSupportRate(), baselineMetrics.freshmanSupportRate()),
                    diffNullable(simMetrics.avgSuitabilityScore(), baselineMetrics.avgSuitabilityScore()),
                    gained,
                    lost,
                    changed
            );
        }

        return new WhatIfResponse(
                periodId,
                false,
                simResult.solverStatus(),
                simResult.baselineCapacityK0(),
                simResult.allocatedCountK(),
                simResult.capacityLossDueToQuotas(),
                simResult.objectiveValue(),
                simResult.solveTimeMs(),
                simResult.solverNote(),
                simMetrics,
                baselineMetrics,
                deltaSummary
        );
    }

    private static Double diffNullable(Double a, Double b) {
        return (a != null && b != null) ? (a - b) : null;
    }
}
