package com.bohoang.decision.service;

import com.bohoang.decision.domain.entity.Assignment;
import com.bohoang.decision.domain.entity.Plan;
import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.engine.MetricsCalculator;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.PlanMetrics;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import com.bohoang.decision.repository.AssignmentRepository;
import com.bohoang.decision.repository.PlanRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Compares 2 or more Plans on the same registration period (Section 7.3 & 10.4).
 */
@Service
@RequiredArgsConstructor
public class ComparisonService {

    private final PlanRepository planRepository;
    private final AssignmentRepository assignmentRepository;
    private final ProblemLoaderService problemLoaderService;
    private final MetricsCalculator metricsCalculator;

    public record StatusChangeRow(
            int applicationId,
            String studentId,
            String fullName,
            Gender gender,
            boolean freshman,
            boolean hardshipGroup,
            EconomicStatus economicStatus,
            ApplicationType applicationType,
            double academicScore,
            String transitionType, // GAINED_SEAT | LOST_SEAT | ROOM_CHANGED
            String baselineRoomLabel,
            String targetRoomLabel,
            Double baselinePriorityScore,
            Double targetPriorityScore
    ) {
    }

    public record PlanDiffAgainstBaseline(
            int baselinePlanId,
            String baselinePlanName,
            int targetPlanId,
            String targetPlanName,
            int gainedSeatCount,
            int lostSeatCount,
            int roomChangedCount,
            int unchangedAllocatedCount,
            int unchangedWaitlistedCount,
            List<StatusChangeRow> changedApplications
    ) {
    }

    public record PlanComparisonResponse(
            int periodId,
            String academicYear,
            int baselinePlanId,
            List<PlanService.PlanSummaryResponse> plans,
            List<PlanDiffAgainstBaseline> diffsAgainstBaseline
    ) {
    }

    @Transactional(readOnly = true)
    public PlanComparisonResponse comparePlans(int periodId, List<Integer> planIds, Integer explicitBaselinePlanId) {
        if (planIds == null || planIds.size() < 2) {
            throw new IllegalArgumentException("Cần chọn ít nhất 2 phương án để so sánh.");
        }
        List<Integer> distinctIds = planIds.stream().distinct().toList();
        List<Plan> plans = new ArrayList<>();
        for (int pid : distinctIds) {
            Plan p = planRepository.findByIdWithPeriod(pid)
                    .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phương án planId=" + pid));
            if (!p.getPeriod().getPeriodId().equals(periodId)) {
                throw new IllegalArgumentException("Phương án planId=" + pid + " không thuộc đợt periodId=" + periodId);
            }
            plans.add(p);
        }

        ProblemInstance problem = problemLoaderService.loadProblemInstance(periodId, null);
        Map<Integer, List<Assignment>> assignmentsByPlan = assignmentRepository.findAllByPlanIdInWithDetails(distinctIds)
                .stream()
                .collect(Collectors.groupingBy(a -> a.getId().getPlanId()));

        Map<Integer, Map<Integer, Assignment>> asgMapByPlan = new LinkedHashMap<>();
        List<PlanService.PlanSummaryResponse> summaries = new ArrayList<>();

        for (Plan p : plans) {
            List<Assignment> asgs = assignmentsByPlan.getOrDefault(p.getPlanId(), List.of());
            PlanMetrics metrics = metricsCalculator.calculate(problem, PlanService.toOutcomes(asgs));
            summaries.add(PlanService.toSummaryResponse(p, metrics));
            asgMapByPlan.put(p.getPlanId(), asgs.stream()
                    .collect(Collectors.toMap(a -> a.getId().getApplicationId(), Function.identity(), (a, b) -> a)));
        }

        int baselineId = (explicitBaselinePlanId != null && distinctIds.contains(explicitBaselinePlanId))
                ? explicitBaselinePlanId
                : distinctIds.get(0);
        Plan baselinePlan = plans.stream().filter(p -> p.getPlanId().equals(baselineId)).findFirst().orElseThrow();
        Map<Integer, Assignment> baselineMap = asgMapByPlan.get(baselineId);

        List<PlanDiffAgainstBaseline> diffs = new ArrayList<>();
        for (Plan target : plans) {
            if (target.getPlanId().equals(baselineId)) continue;
            Map<Integer, Assignment> targetMap = asgMapByPlan.get(target.getPlanId());

            int gained = 0, lost = 0, roomChanged = 0, unchangedAlloc = 0, unchangedWait = 0;
            List<StatusChangeRow> changes = new ArrayList<>();

            for (ScoredApplication scored : problem.validApplications()) {
                int appId = scored.applicationId();
                Assignment bAsg = baselineMap.get(appId);
                Assignment tAsg = targetMap.get(appId);
                Integer bRoomId = (bAsg != null && bAsg.getRoom() != null) ? bAsg.getRoom().getRoomId() : null;
                Integer tRoomId = (tAsg != null && tAsg.getRoom() != null) ? tAsg.getRoom().getRoomId() : null;

                if (bRoomId == null && tRoomId == null) {
                    unchangedWait++;
                } else if (Objects.equals(bRoomId, tRoomId)) {
                    unchangedAlloc++;
                } else {
                    String transition;
                    if (bRoomId == null) {
                        transition = "GAINED_SEAT";
                        gained++;
                    } else if (tRoomId == null) {
                        transition = "LOST_SEAT";
                        lost++;
                    } else {
                        transition = "ROOM_CHANGED";
                        roomChanged++;
                    }
                    ApplicationData app = scored.application();
                    changes.add(new StatusChangeRow(
                            appId,
                            app.studentId(),
                            app.fullName(),
                            app.gender(),
                            scored.freshman(),
                            scored.hardshipGroup(),
                            app.economicStatus(),
                            app.applicationType(),
                            scored.academicScore(),
                            transition,
                            roomLabel(problem, bRoomId),
                            roomLabel(problem, tRoomId),
                            bAsg != null && bAsg.getPriorityScore() != null ? bAsg.getPriorityScore().doubleValue() : null,
                            tAsg != null && tAsg.getPriorityScore() != null ? tAsg.getPriorityScore().doubleValue() : null
                    ));
                }
            }

            diffs.add(new PlanDiffAgainstBaseline(
                    baselinePlan.getPlanId(),
                    baselinePlan.getPlanName(),
                    target.getPlanId(),
                    target.getPlanName(),
                    gained,
                    lost,
                    roomChanged,
                    unchangedAlloc,
                    unchangedWait,
                    changes
            ));
        }

        return new PlanComparisonResponse(
                periodId,
                problem.academicYear(),
                baselineId,
                summaries,
                diffs
        );
    }

    private static String roomLabel(ProblemInstance problem, Integer roomId) {
        if (roomId == null) return null;
        RoomData r = problem.roomsById().get(roomId);
        return r != null ? (r.buildingName() + " - " + r.roomNumber()) : ("Room #" + roomId);
    }
}
