package com.bohoang.decision.service;

import com.bohoang.decision.domain.entity.Assignment;
import com.bohoang.decision.domain.entity.Plan;
import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.CandidatePair;
import com.bohoang.decision.engine.model.PolicyParameters;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import com.bohoang.decision.engine.model.SuitabilityBreakdown;
import com.bohoang.decision.repository.AssignmentRepository;
import com.bohoang.decision.repository.PlanRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/**
 * Provides transparent per-application decision explanations (Section 7.5).
 */
@Service
@RequiredArgsConstructor
public class ExplanationService {

    private final PlanRepository planRepository;
    private final AssignmentRepository assignmentRepository;
    private final ProblemLoaderService problemLoaderService;

    public record CriterionContribution(
            String criterion,
            double rawScore,
            double weight,
            double weightedContribution
    ) {
    }

    public record AssignedRoomExplanation(
            int roomId,
            String buildingName,
            String roomNumber,
            int capacity,
            double monthlyPrice,
            boolean hasAirConditioner,
            boolean isAccessible,
            boolean keptOldRoom,
            SuitabilityBreakdown suitabilityBreakdown
    ) {
    }

    public record WaitlistAnalysis(
            String category, // NO_FEASIBLE_ROOM | RESOURCE_COMPETITION
            String summary,
            int feasibleRoomCount,
            Map<String, Integer> hardConstraintRejectionCounts,
            Double minAllocatedPriorityInFeasibleRooms,
            Double avgAllocatedPriorityInFeasibleRooms
    ) {
    }

    public record ApplicationExplanationResponse(
            int planId,
            String planName,
            int applicationId,
            String studentId,
            String fullName,
            Gender gender,
            boolean freshman,
            ApplicationType applicationType,
            EconomicStatus economicStatus,
            boolean policyPriority,
            boolean needsAccessibleRoom,
            double distanceKm,
            double maxBudget,
            boolean allocated,
            double qiScore,
            Double displayPriorityScore,
            Double suitabilityScore,
            double totalObjectiveContribution,
            List<CriterionContribution> criteriaBreakdown,
            AssignedRoomExplanation assignedRoom,
            WaitlistAnalysis waitlistAnalysis
    ) {
    }

    @Transactional(readOnly = true)
    public ApplicationExplanationResponse explain(int planId, int applicationId) {
        Plan plan = planRepository.findByIdWithPeriod(planId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phương án planId=" + planId));
        ProblemInstance problem = problemLoaderService.loadProblemInstance(plan.getPeriod().getPeriodId(), null);
        ScoredApplication scored = problem.validAppsById().get(applicationId);
        if (scored == null) {
            throw new EntityNotFoundException("Hồ sơ applicationId=" + applicationId + " không nằm trong tập hợp lệ của đợt này.");
        }

        List<Assignment> allAssignments = assignmentRepository.findAllByPlanIdWithDetails(planId);
        Assignment targetAsg = allAssignments.stream()
                .filter(a -> a.getId().getApplicationId().equals(applicationId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy kết quả phân bổ cho applicationId=" + applicationId));

        PolicyParameters policy = PlanService.toPolicyParameters(plan);
        ApplicationData app = scored.application();
        double qi = policy.computeQi(scored);
        Double displayPriority = policy.computeDisplayPriorityScore(scored);

        List<CriterionContribution> breakdown = List.of(
                new CriterionContribution("ACADEMIC", scored.academicScore(), policy.academicWeight(), policy.academicWeight() * scored.academicScore()),
                new CriterionContribution("HARDSHIP", scored.hardshipScore(), policy.hardshipWeight(), policy.hardshipWeight() * scored.hardshipScore()),
                new CriterionContribution("DISTANCE", scored.distanceScore(), policy.distanceWeight(), policy.distanceWeight() * scored.distanceScore()),
                new CriterionContribution("FRESHMAN", scored.freshmanScore(), policy.freshmanWeight(), policy.freshmanWeight() * scored.freshmanScore()),
                new CriterionContribution("RENEWAL", scored.renewalScore(), policy.renewalWeight(), policy.renewalWeight() * scored.renewalScore())
        );

        Integer assignedRoomId = targetAsg.getRoom() != null ? targetAsg.getRoom().getRoomId() : null;
        if (assignedRoomId != null) {
            RoomData room = problem.roomsById().get(assignedRoomId);
            CandidatePair pair = problem.pairByAppAndRoom().getOrDefault(applicationId, Map.of()).get(assignedRoomId);
            double suitScore = pair != null ? pair.suitabilityScore()
                    : (targetAsg.getSuitabilityScore() != null ? targetAsg.getSuitabilityScore().doubleValue() : 0.0);
            boolean keptOld = app.currentRoomId() != null && app.currentRoomId().equals(assignedRoomId);

            return new ApplicationExplanationResponse(
                    plan.getPlanId(), plan.getPlanName(), applicationId,
                    app.studentId(), app.fullName(), app.gender(), scored.freshman(),
                    app.applicationType(), app.economicStatus(), app.policyPriority(),
                    app.needsAccessibleRoom(), app.distanceKm(), app.maxBudget(),
                    true, qi, displayPriority, suitScore,
                    qi + policy.suitabilityWeight() * suitScore,
                    breakdown,
                    new AssignedRoomExplanation(
                            room.roomId(), room.buildingName(), room.roomNumber(),
                            room.capacity(), room.monthlyPrice(), room.hasAirConditioner(),
                            room.isAccessible(), keptOld,
                            pair != null ? pair.breakdown() : null
                    ),
                    null
            );
        }

        // Waitlisted explanation: distinguish NO_FEASIBLE_ROOM vs RESOURCE_COMPETITION
        WaitlistAnalysis waitlist;
        if (!scored.hasFeasibleRooms()) {
            waitlist = new WaitlistAnalysis(
                    "NO_FEASIBLE_ROOM",
                    "Hồ sơ không có phòng nào thỏa mãn đồng thời các ràng buộc cứng (giới tính, phòng hoạt động còn chỗ, ngân sách, nhu cầu tiếp cận, quy tắc chuyển phòng).",
                    0,
                    scored.rejectionReasonCounts(),
                    null,
                    null
            );
        } else {
            List<Integer> feasibleIds = scored.feasibleRoomIds();
            List<Double> occupantPriorities = allAssignments.stream()
                    .filter(a -> a.getRoom() != null && feasibleIds.contains(a.getRoom().getRoomId()))
                    .filter(a -> a.getPriorityScore() != null)
                    .map(a -> a.getPriorityScore().doubleValue())
                    .toList();

            OptionalDouble minOpt = occupantPriorities.stream().mapToDouble(Double::doubleValue).min();
            OptionalDouble avgOpt = occupantPriorities.stream().mapToDouble(Double::doubleValue).average();

            String quotaNote = policy.hasQuotas()
                    ? " Kết quả còn chịu tác động của chỉ tiêu tỷ lệ nhóm đang bật."
                    : "";
            String summary = String.format(
                    "Hồ sơ có %d phòng phù hợp điều kiện cứng nhưng vào danh sách chờ do cạnh tranh nguồn lực trong tối ưu tổng thể (xét đồng thời sức chứa, điểm ưu tiên và mức phù hợp phòng).%s",
                    feasibleIds.size(), quotaNote);

            waitlist = new WaitlistAnalysis(
                    "RESOURCE_COMPETITION",
                    summary,
                    feasibleIds.size(),
                    scored.rejectionReasonCounts(),
                    minOpt.isPresent() ? minOpt.getAsDouble() : null,
                    avgOpt.isPresent() ? avgOpt.getAsDouble() : null
            );
        }

        return new ApplicationExplanationResponse(
                plan.getPlanId(), plan.getPlanName(), applicationId,
                app.studentId(), app.fullName(), app.gender(), scored.freshman(),
                app.applicationType(), app.economicStatus(), app.policyPriority(),
                app.needsAccessibleRoom(), app.distanceKm(), app.maxBudget(),
                false, qi, displayPriority, null, 0.0,
                breakdown,
                null,
                waitlist
        );
    }
}
