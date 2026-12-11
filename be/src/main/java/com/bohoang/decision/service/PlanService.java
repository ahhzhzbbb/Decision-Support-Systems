package com.bohoang.decision.service;

import com.bohoang.decision.domain.entity.Assignment;
import com.bohoang.decision.domain.entity.Plan;
import com.bohoang.decision.domain.entity.RegistrationPeriod;
import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.domain.enums.PlanStatus;
import com.bohoang.decision.domain.enums.SolverStatus;
import com.bohoang.decision.engine.AllocationSolver;
import com.bohoang.decision.engine.MetricsCalculator;
import com.bohoang.decision.engine.SolutionVerifier;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.AssignmentOutcome;
import com.bohoang.decision.engine.model.PlanMetrics;
import com.bohoang.decision.engine.model.PolicyParameters;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import com.bohoang.decision.engine.model.SolveResult;
import com.bohoang.decision.engine.model.VerificationResult;
import com.bohoang.decision.repository.AssignmentRepository;
import com.bohoang.decision.repository.PlanRepository;
import com.bohoang.decision.repository.RegistrationPeriodRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlanService {

    private final RegistrationPeriodRepository periodRepository;
    private final PlanRepository planRepository;
    private final AssignmentRepository assignmentRepository;
    private final ProblemLoaderService problemLoaderService;
    private final AllocationSolver allocationSolver;
    private final SolutionVerifier solutionVerifier;
    private final MetricsCalculator metricsCalculator;
    private final JdbcTemplate jdbcTemplate;

    @Value("${dss.solver.time-limit-seconds:30}")
    private int defaultTimeLimitSeconds = 30;

    // -------------------------------------------------------------------------
    // DTOs
    // -------------------------------------------------------------------------
    public record SolvePlanRequest(
            @NotBlank String planName,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double academicWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double hardshipWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double distanceWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double freshmanWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double renewalWeight,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double suitabilityWeight,
            @DecimalMin("0.0") @DecimalMax("1.0") Double minFreshmanRatio,
            @DecimalMin("0.0") @DecimalMax("1.0") Double minHardshipRatio,
            Boolean enableSuitabilityTieBreaker,
            Integer timeLimitSeconds
    ) {
        public PolicyParameters toPolicyParameters(int fallbackTimeLimit) {
            return new PolicyParameters(
                    academicWeight,
                    hardshipWeight,
                    distanceWeight,
                    freshmanWeight,
                    renewalWeight,
                    suitabilityWeight,
                    minFreshmanRatio != null ? minFreshmanRatio : 0.0,
                    minHardshipRatio != null ? minHardshipRatio : 0.0,
                    enableSuitabilityTieBreaker == null || enableSuitabilityTieBreaker,
                    timeLimitSeconds != null ? timeLimitSeconds : fallbackTimeLimit
            );
        }
    }

    public record PlanSummaryResponse(
            int planId,
            int periodId,
            String academicYear,
            String planName,
            double academicWeight,
            double hardshipWeight,
            double distanceWeight,
            double freshmanWeight,
            double renewalWeight,
            double suitabilityWeight,
            double minFreshmanRatio,
            double minHardshipRatio,
            Double objectiveValue,
            Double avgCompositeScore,
            SolverStatus solverStatus,
            PlanStatus status,
            LocalDateTime createdAt,
            Integer baselineCapacityK0,
            Integer allocatedCountK,
            Integer capacityLossDueToQuotas,
            Long solveTimeMs,
            String solverNote,
            PlanMetrics metrics
    ) {
    }

    public record AssignmentRowResponse(
            int applicationId,
            String studentId,
            String fullName,
            Gender gender,
            boolean freshman,
            ApplicationType applicationType,
            EconomicStatus economicStatus,
            boolean policyPriority,
            boolean needsAccessibleRoom,
            double maxBudget,
            double academicScore,
            double hardshipScore,
            double distanceScore,
            double freshmanScore,
            double renewalScore,
            Double priorityScore,
            Double suitabilityScore,
            boolean allocated,
            Integer roomId,
            String buildingName,
            String roomNumber,
            Double roomMonthlyPrice,
            Integer roomCapacity,
            boolean keptOldRoom,
            boolean hasFeasibleRooms
    ) {
    }

    public record RoomAllocationGroup(
            int roomId,
            int buildingId,
            String buildingName,
            String roomNumber,
            Gender genderType,
            int capacity,
            int reservedSlots,
            int availableSlots,
            int allocatedCount,
            double monthlyPrice,
            boolean hasAirConditioner,
            boolean isAccessible,
            List<AssignmentRowResponse> occupants
    ) {
    }

    public record PlanAssignmentsResponse(
            int planId,
            String planName,
            int totalRows,
            int allocatedCount,
            int waitlistedCount,
            List<AssignmentRowResponse> assignments,
            List<RoomAllocationGroup> roomGroups
    ) {
    }

    public enum ExportScope {
        PUBLIC,
        INTERNAL
    }

    // -------------------------------------------------------------------------
    // Solve & Persist
    // -------------------------------------------------------------------------
    @Transactional
    public PlanSummaryResponse solveAndSavePlan(int periodId, SolvePlanRequest request) {
        RegistrationPeriod period = periodRepository.findById(periodId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đợt đăng ký periodId=" + periodId));

        PolicyParameters policy = request.toPolicyParameters(defaultTimeLimitSeconds);
        policy.validate();

        ProblemInstance problem = problemLoaderService.loadProblemInstance(periodId, null);
        SolveResult result = allocationSolver.solve(problem, policy);

        if (!result.verification().valid()) {
            throw new IllegalStateException("Nghiệm từ bộ giải không vượt qua kiểm tra độc lập R1-R10: "
                    + String.join("; ", result.verification().violations()));
        }

        Plan plan = planRepository.save(Plan.builder()
                .period(period)
                .planName(request.planName().trim())
                .academicWeight(bd4(policy.academicWeight()))
                .hardshipWeight(bd4(policy.hardshipWeight()))
                .distanceWeight(bd4(policy.distanceWeight()))
                .freshmanWeight(bd4(policy.freshmanWeight()))
                .renewalWeight(bd4(policy.renewalWeight()))
                .suitabilityWeight(bd4(policy.suitabilityWeight()))
                .minFreshmanRatio(bd4(policy.minFreshmanRatio()))
                .minHardshipRatio(bd4(policy.minHardshipRatio()))
                .objectiveValue(result.objectiveValue() != null ? bd4(result.objectiveValue()) : null)
                .solverStatus(result.solverStatus())
                .createdAt(LocalDateTime.now())
                .status(PlanStatus.DRAFT)
                .baselineCapacityK0(result.baselineCapacityK0())
                .allocatedCountK(result.allocatedCountK())
                .solveTimeMs(result.solveTimeMs())
                .solverNote(result.solverNote())
                .build());

        // High-speed JDBC batch insert for all Assignment rows (up to 1,200+ rows in 1 batch)
        batchInsertAssignments(plan.getPlanId(), result.assignments());

        PlanMetrics metrics = metricsCalculator.calculate(problem, result.assignments());
        return toSummaryResponse(plan, metrics);
    }

    private void batchInsertAssignments(int planId, List<AssignmentOutcome> outcomes) {
        String sql = """
                INSERT INTO assignment (plan_id, application_id, room_id, priority_score, suitability_score)
                VALUES (?, ?, ?, ?, ?)
                """;
        jdbcTemplate.batchUpdate(sql, outcomes, 500, (ps, o) -> {
            ps.setInt(1, planId);
            ps.setInt(2, o.applicationId());
            if (o.roomId() != null) {
                ps.setInt(3, o.roomId());
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            if (o.priorityScore() != null) {
                ps.setBigDecimal(4, bd4(o.priorityScore()));
            } else {
                ps.setNull(4, Types.NUMERIC);
            }
            if (o.suitabilityScore() != null) {
                ps.setBigDecimal(5, bd4(o.suitabilityScore()));
            } else {
                ps.setNull(5, Types.NUMERIC);
            }
        });
    }

    // -------------------------------------------------------------------------
    // Read Plans & Assignments
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<PlanSummaryResponse> listPlans(int periodId) {
        ProblemInstance problem = problemLoaderService.loadProblemInstance(periodId, null);
        List<Plan> plans = planRepository.findByPeriodPeriodIdOrderByCreatedAtDescPlanIdDesc(periodId);
        if (plans.isEmpty()) {
            return List.of();
        }
        List<Integer> planIds = plans.stream().map(Plan::getPlanId).toList();
        Map<Integer, List<Assignment>> assignmentsByPlan = assignmentRepository.findAllByPlanIdInWithDetails(planIds)
                .stream()
                .collect(Collectors.groupingBy(a -> a.getId().getPlanId()));

        List<PlanSummaryResponse> responses = new ArrayList<>(plans.size());
        for (Plan plan : plans) {
            List<AssignmentOutcome> outcomes = toOutcomes(assignmentsByPlan.getOrDefault(plan.getPlanId(), List.of()));
            PlanMetrics metrics = metricsCalculator.calculate(problem, outcomes);
            responses.add(toSummaryResponse(plan, metrics));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public PlanSummaryResponse getPlanDetail(int planId) {
        Plan plan = planRepository.findByIdWithPeriod(planId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phương án planId=" + planId));
        ProblemInstance problem = problemLoaderService.loadProblemInstance(plan.getPeriod().getPeriodId(), null);
        List<Assignment> assignments = assignmentRepository.findAllByPlanIdWithDetails(planId);
        PlanMetrics metrics = metricsCalculator.calculate(problem, toOutcomes(assignments));
        return toSummaryResponse(plan, metrics);
    }

    @Transactional(readOnly = true)
    public PlanAssignmentsResponse getPlanAssignments(
            int planId,
            Boolean allocatedOnly,
            Integer roomId,
            Integer buildingId,
            Gender gender,
            ApplicationType applicationType,
            String search
    ) {
        Plan plan = planRepository.findByIdWithPeriod(planId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phương án planId=" + planId));
        ProblemInstance problem = problemLoaderService.loadProblemInstance(plan.getPeriod().getPeriodId(), null);
        List<Assignment> rawAssignments = assignmentRepository.findAllByPlanIdWithDetails(planId);

        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        List<AssignmentRowResponse> allRows = new ArrayList<>(rawAssignments.size());
        Map<Integer, List<AssignmentRowResponse>> rowsByRoom = new LinkedHashMap<>();

        int totalAllocated = 0;
        for (Assignment asg : rawAssignments) {
            int appId = asg.getId().getApplicationId();
            ScoredApplication scored = problem.validAppsById().get(appId);
            if (scored == null) continue;
            ApplicationData app = scored.application();

            Integer assignedRoomId = asg.getRoom() != null ? asg.getRoom().getRoomId() : null;
            RoomData room = assignedRoomId != null ? problem.roomsById().get(assignedRoomId) : null;
            boolean isAlloc = room != null;
            if (isAlloc) totalAllocated++;

            boolean keptOldRoom = isAlloc && app.currentRoomId() != null && app.currentRoomId().equals(assignedRoomId);

            AssignmentRowResponse row = new AssignmentRowResponse(
                    appId,
                    app.studentId(),
                    app.fullName(),
                    app.gender(),
                    scored.freshman(),
                    app.applicationType(),
                    app.economicStatus(),
                    app.policyPriority(),
                    app.needsAccessibleRoom(),
                    app.maxBudget(),
                    scored.academicScore(),
                    scored.hardshipScore(),
                    scored.distanceScore(),
                    scored.freshmanScore(),
                    scored.renewalScore(),
                    asg.getPriorityScore() != null ? asg.getPriorityScore().doubleValue() : null,
                    asg.getSuitabilityScore() != null ? asg.getSuitabilityScore().doubleValue() : null,
                    isAlloc,
                    assignedRoomId,
                    room != null ? room.buildingName() : null,
                    room != null ? room.roomNumber() : null,
                    room != null ? room.monthlyPrice() : null,
                    room != null ? room.capacity() : null,
                    keptOldRoom,
                    scored.hasFeasibleRooms()
            );

            if (isAlloc) {
                rowsByRoom.computeIfAbsent(assignedRoomId, k -> new ArrayList<>()).add(row);
            }
            allRows.add(row);
        }

        List<AssignmentRowResponse> filtered = allRows.stream()
                .filter(r -> allocatedOnly == null || r.allocated() == allocatedOnly)
                .filter(r -> roomId == null || (r.roomId() != null && r.roomId().equals(roomId)))
                .filter(r -> buildingId == null || (r.roomId() != null
                        && problem.roomsById().get(r.roomId()).buildingId() == buildingId))
                .filter(r -> gender == null || r.gender() == gender)
                .filter(r -> applicationType == null || r.applicationType() == applicationType)
                .filter(r -> q.isEmpty()
                        || r.studentId().toLowerCase(Locale.ROOT).contains(q)
                        || r.fullName().toLowerCase(Locale.ROOT).contains(q)
                        || (r.roomNumber() != null && r.roomNumber().toLowerCase(Locale.ROOT).contains(q)))
                .toList();

        List<RoomAllocationGroup> groups = problem.rooms().stream()
                .filter(r -> buildingId == null || r.buildingId() == buildingId)
                .filter(r -> roomId == null || r.roomId() == roomId)
                .filter(r -> gender == null || r.genderType() == gender)
                .map(r -> {
                    List<AssignmentRowResponse> occ = rowsByRoom.getOrDefault(r.roomId(), List.of());
                    return new RoomAllocationGroup(
                            r.roomId(), r.buildingId(), r.buildingName(), r.roomNumber(),
                            r.genderType(), r.capacity(), r.reservedSlots(), r.availableSlots(),
                            occ.size(), r.monthlyPrice(), r.hasAirConditioner(), r.isAccessible(), occ
                    );
                })
                .sorted(Comparator.comparing(RoomAllocationGroup::buildingName).thenComparing(RoomAllocationGroup::roomNumber))
                .toList();

        return new PlanAssignmentsResponse(
                plan.getPlanId(),
                plan.getPlanName(),
                filtered.size(),
                totalAllocated,
                allRows.size() - totalAllocated,
                filtered,
                groups
        );
    }

    // -------------------------------------------------------------------------
    // Approve & Delete
    // -------------------------------------------------------------------------
    @Transactional
    public PlanSummaryResponse approvePlan(int planId, boolean confirmFeasible) {
        Plan plan = planRepository.findByIdWithPeriod(planId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phương án planId=" + planId));

        if (plan.getSolverStatus() == SolverStatus.INFEASIBLE || plan.getSolverStatus() == SolverStatus.UNKNOWN) {
            throw new IllegalStateException("Không thể phê duyệt phương án có trạng thái bộ giải " + plan.getSolverStatus());
        }
        if (plan.getSolverStatus() == SolverStatus.FEASIBLE && !confirmFeasible) {
            throw new IllegalArgumentException(
                    "Phương án này chỉ ở trạng thái FEASIBLE (chưa chứng minh tối ưu tuyệt đối). "
                            + "Vui lòng xác nhận rõ (confirmFeasible=true) nếu muốn phê duyệt.");
        }

        // Section 5.3 step 8: Re-verify plan against current DB resources before approval
        ProblemInstance currentProblem = problemLoaderService.loadProblemInstance(plan.getPeriod().getPeriodId(), null);
        List<Assignment> assignments = assignmentRepository.findAllByPlanIdWithDetails(planId);
        List<AssignmentOutcome> outcomes = toOutcomes(assignments);
        PolicyParameters policy = toPolicyParameters(plan);

        VerificationResult verification = solutionVerifier.verify(currentProblem, policy, outcomes);
        if (!verification.valid()) {
            throw new IllegalStateException(
                    "Không thể phê duyệt vì dữ liệu phòng/hồ sơ hiện tại không còn thỏa mãn ràng buộc với phương án này: "
                            + String.join("; ", verification.violations().stream().limit(5).toList()));
        }

        // Supersede any previously approved plan in the same period
        planRepository.findByPeriodPeriodIdAndStatus(plan.getPeriod().getPeriodId(), PlanStatus.APPROVED)
                .ifPresent(prev -> {
                    if (!prev.getPlanId().equals(plan.getPlanId())) {
                        prev.setStatus(PlanStatus.SUPERSEDED);
                        planRepository.saveAndFlush(prev);
                    }
                });

        plan.setStatus(PlanStatus.APPROVED);
        Plan saved = planRepository.save(plan);
        PlanMetrics metrics = metricsCalculator.calculate(currentProblem, outcomes);
        return toSummaryResponse(saved, metrics);
    }

    @Transactional
    public void deletePlan(int planId) {
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phương án planId=" + planId));
        if (plan.getStatus() == PlanStatus.APPROVED) {
            throw new IllegalStateException("Không thể xóa phương án đang ở trạng thái APPROVED.");
        }
        planRepository.delete(plan);
    }

    // -------------------------------------------------------------------------
    // Export CSV (Section 7.5: PUBLIC hides sensitive socio-economic/accessibility data)
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public String exportPlanCsv(int planId, ExportScope scope) {
        PlanAssignmentsResponse data = getPlanAssignments(planId, null, null, null, null, null, null);
        StringBuilder sb = new StringBuilder("\uFEFF"); // UTF-8 BOM for Excel

        if (scope == ExportScope.PUBLIC) {
            sb.append("application_id,student_id,full_name,gender,application_type,result_status,building_name,room_number,monthly_price\n");
            for (AssignmentRowResponse r : data.assignments()) {
                sb.append(r.applicationId()).append(',')
                        .append(csv(r.studentId())).append(',')
                        .append(csv(r.fullName())).append(',')
                        .append(r.gender()).append(',')
                        .append(r.applicationType()).append(',')
                        .append(r.allocated() ? "ALLOCATED" : "WAITLISTED").append(',')
                        .append(csv(r.buildingName())).append(',')
                        .append(csv(r.roomNumber())).append(',')
                        .append(r.roomMonthlyPrice() != null ? String.format(Locale.US, "%.0f", r.roomMonthlyPrice()) : "")
                        .append('\n');
            }
        } else {
            sb.append("application_id,student_id,full_name,gender,freshman,application_type,economic_status,policy_priority,needs_accessible,max_budget,A,H,D,N,C,priority_score,suitability_score,result_status,building_name,room_number,monthly_price\n");
            for (AssignmentRowResponse r : data.assignments()) {
                sb.append(r.applicationId()).append(',')
                        .append(csv(r.studentId())).append(',')
                        .append(csv(r.fullName())).append(',')
                        .append(r.gender()).append(',')
                        .append(r.freshman()).append(',')
                        .append(r.applicationType()).append(',')
                        .append(r.economicStatus()).append(',')
                        .append(r.policyPriority()).append(',')
                        .append(r.needsAccessibleRoom()).append(',')
                        .append(String.format(Locale.US, "%.0f", r.maxBudget())).append(',')
                        .append(fmt2(r.academicScore())).append(',')
                        .append(fmt2(r.hardshipScore())).append(',')
                        .append(fmt2(r.distanceScore())).append(',')
                        .append(fmt2(r.freshmanScore())).append(',')
                        .append(fmt2(r.renewalScore())).append(',')
                        .append(r.priorityScore() != null ? fmt2(r.priorityScore()) : "").append(',')
                        .append(r.suitabilityScore() != null ? fmt2(r.suitabilityScore()) : "").append(',')
                        .append(r.allocated() ? "ALLOCATED" : "WAITLISTED").append(',')
                        .append(csv(r.buildingName())).append(',')
                        .append(csv(r.roomNumber())).append(',')
                        .append(r.roomMonthlyPrice() != null ? String.format(Locale.US, "%.0f", r.roomMonthlyPrice()) : "")
                        .append('\n');
            }
        }
        return sb.toString();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    public static PolicyParameters toPolicyParameters(Plan plan) {
        return new PolicyParameters(
                plan.getAcademicWeight().doubleValue(),
                plan.getHardshipWeight().doubleValue(),
                plan.getDistanceWeight().doubleValue(),
                plan.getFreshmanWeight().doubleValue(),
                plan.getRenewalWeight().doubleValue(),
                plan.getSuitabilityWeight().doubleValue(),
                plan.getMinFreshmanRatio().doubleValue(),
                plan.getMinHardshipRatio().doubleValue()
        );
    }

    public static List<AssignmentOutcome> toOutcomes(List<Assignment> assignments) {
        return assignments.stream()
                .map(a -> new AssignmentOutcome(
                        a.getId().getApplicationId(),
                        a.getRoom() != null ? a.getRoom().getRoomId() : null,
                        a.getPriorityScore() != null ? a.getPriorityScore().doubleValue() : null,
                        a.getSuitabilityScore() != null ? a.getSuitabilityScore().doubleValue() : null,
                        0.0
                ))
                .toList();
    }

    public static PlanSummaryResponse toSummaryResponse(Plan plan, PlanMetrics metrics) {
        Double objVal = plan.getObjectiveValue() != null ? plan.getObjectiveValue().doubleValue() : null;
        int kAlloc = metrics.allocatedCount();
        Double avgComposite = (objVal != null && kAlloc > 0) ? (objVal / kAlloc) : null;
        Integer k0 = plan.getBaselineCapacityK0();
        Integer loss = (k0 != null) ? Math.max(0, k0 - kAlloc) : null;

        return new PlanSummaryResponse(
                plan.getPlanId(),
                plan.getPeriod().getPeriodId(),
                plan.getPeriod().getAcademicYear(),
                plan.getPlanName(),
                plan.getAcademicWeight().doubleValue(),
                plan.getHardshipWeight().doubleValue(),
                plan.getDistanceWeight().doubleValue(),
                plan.getFreshmanWeight().doubleValue(),
                plan.getRenewalWeight().doubleValue(),
                plan.getSuitabilityWeight().doubleValue(),
                plan.getMinFreshmanRatio().doubleValue(),
                plan.getMinHardshipRatio().doubleValue(),
                objVal,
                avgComposite,
                plan.getSolverStatus(),
                plan.getStatus(),
                plan.getCreatedAt(),
                k0,
                plan.getAllocatedCountK() != null ? plan.getAllocatedCountK() : kAlloc,
                loss,
                plan.getSolveTimeMs(),
                plan.getSolverNote(),
                metrics
        );
    }

    private static BigDecimal bd4(double v) {
        return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP);
    }

    private static String fmt2(double v) {
        return String.format(Locale.US, "%.2f", v);
    }

    private static String csv(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
