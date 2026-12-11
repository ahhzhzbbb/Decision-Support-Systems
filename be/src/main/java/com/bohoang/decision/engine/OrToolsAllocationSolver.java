package com.bohoang.decision.engine;

import com.bohoang.decision.domain.enums.SolverStatus;
import com.bohoang.decision.engine.model.AssignmentOutcome;
import com.bohoang.decision.engine.model.CandidatePair;
import com.bohoang.decision.engine.model.PolicyParameters;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import com.bohoang.decision.engine.model.SolveResult;
import com.bohoang.decision.engine.model.VerificationResult;
import com.google.ortools.Loader;
import com.google.ortools.linearsolver.MPConstraint;
import com.google.ortools.linearsolver.MPObjective;
import com.google.ortools.linearsolver.MPSolver;
import com.google.ortools.linearsolver.MPVariable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 2-Stage 0-1 ILP solver using Google OR-Tools (HiGHS / SCIP / CBC):
 * - Stage 1: Maximize total allocated students F0 = sum(y_i) (run twice if quotas enabled to measure K0 -> K*).
 * - Stage 2: Lock sum(y_i) = K* and maximize weighted objective Z = sum((q_i + w6 * P_ij) * x_ij).
 * - Optional tie-breaker when w6 == 0: maximize F6 = sum(P_ij * x_ij) while preserving Z >= Z* - eps.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrToolsAllocationSolver implements AllocationSolver {

    private static final AtomicBoolean NATIVE_LOADED = new AtomicBoolean(false);
    private static final double EPS = 1e-5;

    private final SolutionVerifier solutionVerifier;

    @Value("${dss.solver.engine:HIGHS}")
    private String preferredEngine = "HIGHS";

    private static void ensureNativeLoaded() {
        if (NATIVE_LOADED.compareAndSet(false, true)) {
            Loader.loadNativeLibraries();
        }
    }

    private MPSolver createSolver() {
        ensureNativeLoaded();
        List<String> candidates = List.of(preferredEngine, "HIGHS", "SCIP", "CBC");
        for (String name : candidates) {
            if (name == null || name.isBlank()) continue;
            MPSolver s = MPSolver.createSolver(name.trim().toUpperCase());
            if (s != null) {
                return s;
            }
        }
        throw new IllegalStateException("No compatible OR-Tools MILP solver (HIGHS/SCIP/CBC) is available.");
    }

    @Override
    public SolveResult solve(ProblemInstance problem, PolicyParameters policy) {
        policy.validate();
        long startNanos = System.nanoTime();

        if (problem.validApplications().isEmpty() || problem.feasiblePairs().isEmpty()) {
            String note = problem.validApplications().isEmpty()
                    ? "Không có hồ sơ hợp lệ nào trong đợt đăng ký."
                    : "Không có cặp hồ sơ – phòng nào thỏa mãn ràng buộc cứng (phòng đầy, bảo trì, lệch giới tính, ngân sách hoặc tiếp cận).";
            return buildZeroAllocationResult(problem, policy, 0, SolverStatus.OPTIMAL, true, true, startNanos, "NONE", note);
        }

        MPSolver solver = createSolver();
        String engineName = preferredEngine;
        long totalBudgetMs = Math.max(1000L, policy.timeLimitSeconds() * 1000L);

        try {
            // 1. Create decision variables x_ij (only for feasible pairs E) and y_i
            int numApps = problem.validApplications().size();
            int numPairs = problem.feasiblePairs().size();

            Map<Integer, MPVariable> yVars = new HashMap<>(numApps * 2);
            Map<Integer, List<Integer>> pairIndicesByApp = new HashMap<>(numApps * 2);
            Map<Integer, List<Integer>> pairIndicesByRoom = new HashMap<>(problem.rooms().size() * 2);

            MPVariable[] xVars = new MPVariable[numPairs];
            for (int idx = 0; idx < numPairs; idx++) {
                CandidatePair pair = problem.feasiblePairs().get(idx);
                xVars[idx] = solver.makeBoolVar("x_" + pair.applicationId() + "_" + pair.roomId());
                pairIndicesByApp.computeIfAbsent(pair.applicationId(), k -> new ArrayList<>()).add(idx);
                pairIndicesByRoom.computeIfAbsent(pair.roomId(), k -> new ArrayList<>()).add(idx);
            }

            // R2: sum_j x_ij = y_i <= 1
            for (ScoredApplication app : problem.validApplications()) {
                int appId = app.applicationId();
                List<Integer> indices = pairIndicesByApp.get(appId);
                if (indices == null || indices.isEmpty()) {
                    // y_i fixed to 0
                    MPVariable y = solver.makeNumVar(0.0, 0.0, "y_" + appId);
                    yVars.put(appId, y);
                } else {
                    MPVariable y = solver.makeNumVar(0.0, 1.0, "y_" + appId);
                    yVars.put(appId, y);
                    MPConstraint link = solver.makeConstraint(0.0, 0.0, "link_" + appId);
                    link.setCoefficient(y, -1.0);
                    for (int idx : indices) {
                        link.setCoefficient(xVars[idx], 1.0);
                    }
                }
            }

            // R3 & R9: sum_i x_ij <= b_j
            for (RoomData room : problem.rooms()) {
                List<Integer> indices = pairIndicesByRoom.get(room.roomId());
                if (indices == null || indices.isEmpty()) continue;
                MPConstraint cap = solver.makeConstraint(0.0, room.availableSlots(), "cap_" + room.roomId());
                for (int idx : indices) {
                    cap.setCoefficient(xVars[idx], 1.0);
                }
            }

            // 2. Stage 1 — Maximize F0 = sum(y_i)
            MPObjective objective = solver.objective();
            objective.setMaximization();
            for (ScoredApplication app : problem.validApplications()) {
                objective.setCoefficient(yVars.get(app.applicationId()), 1.0);
            }

            int baselineK0;
            int kStar;
            MPSolver.ResultStatus stage1Status;

            if (policy.hasQuotas()) {
                // First pass: without quotas -> K0
                solver.setTimeLimit(remainingMs(startNanos, totalBudgetMs));
                MPSolver.ResultStatus baseStatus = solver.solve();
                if (baseStatus == MPSolver.ResultStatus.OPTIMAL || baseStatus == MPSolver.ResultStatus.FEASIBLE) {
                    baselineK0 = (int) Math.round(objective.value());
                } else {
                    baselineK0 = 0;
                }

                // Add policy quota constraints (Section 4.4)
                addQuotaConstraints(solver, problem, yVars, policy);

                // Second pass: with quotas -> K*
                solver.setTimeLimit(remainingMs(startNanos, totalBudgetMs));
                stage1Status = solver.solve();
                if (stage1Status == MPSolver.ResultStatus.OPTIMAL || stage1Status == MPSolver.ResultStatus.FEASIBLE) {
                    kStar = (int) Math.round(objective.value());
                } else {
                    kStar = 0;
                }
            } else {
                solver.setTimeLimit(remainingMs(startNanos, totalBudgetMs));
                stage1Status = solver.solve();
                if (stage1Status == MPSolver.ResultStatus.OPTIMAL || stage1Status == MPSolver.ResultStatus.FEASIBLE) {
                    kStar = (int) Math.round(objective.value());
                } else {
                    kStar = 0;
                }
                baselineK0 = kStar;
            }

            // Handle Stage 1 abnormal / timeout / zero cases
            if (stage1Status != MPSolver.ResultStatus.OPTIMAL && stage1Status != MPSolver.ResultStatus.FEASIBLE) {
                SolverStatus mapped = mapStatus(stage1Status);
                return buildZeroAllocationResult(
                        problem, policy, baselineK0, mapped, false, false, startNanos, engineName,
                        "Bộ giải không tìm được nghiệm khả thi ở Cấp 1 (trạng thái: " + stage1Status + ")."
                );
            }

            if (stage1Status == MPSolver.ResultStatus.FEASIBLE) {
                // Per Section 5.1: do not lock K* or claim overall optimality if Stage 1 did not prove optimality
                List<AssignmentOutcome> outcomes = extractOutcomes(problem, policy, xVars);
                double zVal = computeObjectiveZ(outcomes);
                double f6Val = computeTotalSuitability(outcomes);
                VerificationResult vr = solutionVerifier.verify(problem, policy, outcomes);
                long elapsedMs = elapsedMs(startNanos);
                return new SolveResult(
                        SolverStatus.FEASIBLE,
                        false,
                        false,
                        baselineK0,
                        countAllocated(outcomes),
                        Math.max(0, baselineK0 - countAllocated(outcomes)),
                        zVal,
                        f6Val,
                        elapsedMs,
                        engineName,
                        "Hết thời gian giải ở Cấp 1: trả về nghiệm khả thi tốt nhất tìm được (chưa chứng minh tối đa số chỗ).",
                        outcomes,
                        vr
                );
            }

            if (kStar == 0) {
                String note = policy.hasQuotas() && baselineK0 > 0
                        ? String.format("Chỉ tiêu tỷ lệ nhóm làm giảm số chỗ có thể cấp từ %d xuống 0 chỗ.", baselineK0)
                        : "Số chỗ tối đa có thể cấp là 0 do các ràng buộc nguồn lực và điều kiện phù hợp.";
                return buildZeroAllocationResult(problem, policy, baselineK0, SolverStatus.OPTIMAL, true, true, startNanos, engineName, note);
            }

            // 3. Stage 2 — Lock sum(y_i) = K* and maximize Z = sum((q_i + w6 * P_ij) * x_ij)
            MPConstraint lockK = solver.makeConstraint(kStar, kStar, "lock_k_star");
            for (ScoredApplication app : problem.validApplications()) {
                lockK.setCoefficient(yVars.get(app.applicationId()), 1.0);
            }

            Map<Integer, Double> qiByApp = new HashMap<>(numApps * 2);
            for (ScoredApplication app : problem.validApplications()) {
                qiByApp.put(app.applicationId(), policy.computeQi(app));
            }

            objective.clear();
            objective.setMaximization();
            for (int idx = 0; idx < numPairs; idx++) {
                CandidatePair pair = problem.feasiblePairs().get(idx);
                double coeff = qiByApp.get(pair.applicationId())
                        + policy.suitabilityWeight() * pair.suitabilityScore();
                objective.setCoefficient(xVars[idx], coeff);
            }

            solver.setTimeLimit(remainingMs(startNanos, totalBudgetMs));
            MPSolver.ResultStatus stage2Status = solver.solve();

            if (stage2Status != MPSolver.ResultStatus.OPTIMAL && stage2Status != MPSolver.ResultStatus.FEASIBLE) {
                SolverStatus mapped = mapStatus(stage2Status);
                return buildZeroAllocationResult(
                        problem, policy, baselineK0, mapped, true, false, startNanos, engineName,
                        "Cấp 1 đạt K*=" + kStar + " nhưng Cấp 2 không tìm được nghiệm trong thời gian cho phép (" + stage2Status + ")."
                );
            }

            boolean stage2Optimal = (stage2Status == MPSolver.ResultStatus.OPTIMAL);
            double bestZ = objective.value();
            List<AssignmentOutcome> bestOutcomes = extractOutcomes(problem, policy, xVars);
            StringBuilder noteBuilder = new StringBuilder();

            if (policy.hasQuotas() && baselineK0 > kStar) {
                noteBuilder.append(String.format(
                        "Áp dụng chỉ tiêu nhóm làm giảm số chỗ cấp từ %d xuống %d (giảm %d chỗ). ",
                        baselineK0, kStar, baselineK0 - kStar));
            }

            // 4. Optional secondary tie-breaker when w6 == 0 (Section 5.1 & 7.2)
            if (stage2Optimal
                    && policy.suitabilityWeight() <= 1e-9
                    && policy.enableSuitabilityTieBreaker()
                    && remainingMs(startNanos, totalBudgetMs) > 500L) {

                MPConstraint lockZ = solver.makeConstraint(bestZ - EPS, Double.POSITIVE_INFINITY, "lock_z_star");
                for (int idx = 0; idx < numPairs; idx++) {
                    CandidatePair pair = problem.feasiblePairs().get(idx);
                    lockZ.setCoefficient(xVars[idx], qiByApp.get(pair.applicationId()));
                }

                objective.clear();
                objective.setMaximization();
                for (int idx = 0; idx < numPairs; idx++) {
                    CandidatePair pair = problem.feasiblePairs().get(idx);
                    objective.setCoefficient(xVars[idx], pair.suitabilityScore());
                }

                solver.setTimeLimit(remainingMs(startNanos, totalBudgetMs));
                MPSolver.ResultStatus tieStatus = solver.solve();
                if (tieStatus == MPSolver.ResultStatus.OPTIMAL || tieStatus == MPSolver.ResultStatus.FEASIBLE) {
                    bestOutcomes = extractOutcomes(problem, policy, xVars);
                    noteBuilder.append("Đã tối ưu phụ điểm phù hợp phòng F6 khi w6 = 0. ");
                }
            }

            if (!stage2Optimal) {
                noteBuilder.append("Hết thời gian ở Cấp 2: giữ nguyên tối đa số chỗ K*=").append(kStar)
                        .append(", chất lượng mục tiêu chưa được chứng minh tối ưu tuyệt đối.");
            } else if (noteBuilder.isEmpty()) {
                noteBuilder.append("Nghiệm tối ưu được chứng minh ở cả hai cấp.");
            }

            double finalZ = computeObjectiveZ(bestOutcomes);
            double finalF6 = computeTotalSuitability(bestOutcomes);
            VerificationResult vr = solutionVerifier.verify(problem, policy, bestOutcomes);
            if (!vr.valid()) {
                log.error("SolutionVerifier found {} violations: {}", vr.violations().size(), vr.violations());
            }

            return new SolveResult(
                    stage2Optimal ? SolverStatus.OPTIMAL : SolverStatus.FEASIBLE,
                    true,
                    stage2Optimal,
                    baselineK0,
                    kStar,
                    Math.max(0, baselineK0 - kStar),
                    finalZ,
                    finalF6,
                    elapsedMs(startNanos),
                    engineName,
                    noteBuilder.toString().trim(),
                    bestOutcomes,
                    vr
            );
        } finally {
            solver.delete();
        }
    }

    private void addQuotaConstraints(
            MPSolver solver,
            ProblemInstance problem,
            Map<Integer, MPVariable> yVars,
            PolicyParameters policy
    ) {
        if (policy.minFreshmanRatio() > 1e-9) {
            double alpha = policy.minFreshmanRatio();
            MPConstraint c = solver.makeConstraint(0.0, Double.POSITIVE_INFINITY, "quota_freshman");
            for (ScoredApplication app : problem.validApplications()) {
                double coeff = app.freshman() ? (1.0 - alpha) : (-alpha);
                c.setCoefficient(yVars.get(app.applicationId()), coeff);
            }
        }
        if (policy.minHardshipRatio() > 1e-9) {
            double beta = policy.minHardshipRatio();
            MPConstraint c = solver.makeConstraint(0.0, Double.POSITIVE_INFINITY, "quota_hardship");
            for (ScoredApplication app : problem.validApplications()) {
                double coeff = app.hardshipGroup() ? (1.0 - beta) : (-beta);
                c.setCoefficient(yVars.get(app.applicationId()), coeff);
            }
        }
    }

    private List<AssignmentOutcome> extractOutcomes(
            ProblemInstance problem,
            PolicyParameters policy,
            MPVariable[] xVars
    ) {
        Map<Integer, CandidatePair> chosenByApp = new HashMap<>();
        for (int idx = 0; idx < xVars.length; idx++) {
            if (xVars[idx].solutionValue() > 0.5) {
                CandidatePair pair = problem.feasiblePairs().get(idx);
                chosenByApp.put(pair.applicationId(), pair);
            }
        }

        List<AssignmentOutcome> outcomes = new ArrayList<>(problem.validApplications().size());
        for (ScoredApplication app : problem.validApplications()) {
            CandidatePair chosen = chosenByApp.get(app.applicationId());
            Double displayPriority = policy.computeDisplayPriorityScore(app);
            if (chosen != null) {
                double contribution = policy.computeQi(app)
                        + policy.suitabilityWeight() * chosen.suitabilityScore();
                outcomes.add(new AssignmentOutcome(
                        app.applicationId(),
                        chosen.roomId(),
                        displayPriority,
                        chosen.suitabilityScore(),
                        contribution
                ));
            } else {
                outcomes.add(new AssignmentOutcome(
                        app.applicationId(),
                        null,
                        displayPriority,
                        null,
                        0.0
                ));
            }
        }
        return List.copyOf(outcomes);
    }

    private SolveResult buildZeroAllocationResult(
            ProblemInstance problem,
            PolicyParameters policy,
            int baselineK0,
            SolverStatus status,
            boolean stage1Optimal,
            boolean stage2Optimal,
            long startNanos,
            String engineName,
            String note
    ) {
        List<AssignmentOutcome> outcomes = new ArrayList<>(problem.validApplications().size());
        for (ScoredApplication app : problem.validApplications()) {
            outcomes.add(new AssignmentOutcome(
                    app.applicationId(),
                    null,
                    policy.computeDisplayPriorityScore(app),
                    null,
                    0.0
            ));
        }
        VerificationResult vr = solutionVerifier.verify(problem, policy, outcomes);
        return new SolveResult(
                status,
                stage1Optimal,
                stage2Optimal,
                baselineK0,
                0,
                baselineK0,
                (status == SolverStatus.OPTIMAL || status == SolverStatus.FEASIBLE) ? 0.0 : null,
                0.0,
                elapsedMs(startNanos),
                engineName,
                note,
                List.copyOf(outcomes),
                vr
        );
    }

    private static double computeObjectiveZ(List<AssignmentOutcome> outcomes) {
        return outcomes.stream().mapToDouble(AssignmentOutcome::objectiveContribution).sum();
    }

    private static double computeTotalSuitability(List<AssignmentOutcome> outcomes) {
        return outcomes.stream()
                .filter(AssignmentOutcome::isAllocated)
                .mapToDouble(o -> o.suitabilityScore() != null ? o.suitabilityScore() : 0.0)
                .sum();
    }

    private static int countAllocated(List<AssignmentOutcome> outcomes) {
        return (int) outcomes.stream().filter(AssignmentOutcome::isAllocated).count();
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    private static long remainingMs(long startNanos, long totalBudgetMs) {
        long used = elapsedMs(startNanos);
        return Math.max(500L, totalBudgetMs - used);
    }

    private static SolverStatus mapStatus(MPSolver.ResultStatus status) {
        return switch (status) {
            case OPTIMAL -> SolverStatus.OPTIMAL;
            case FEASIBLE -> SolverStatus.FEASIBLE;
            case INFEASIBLE -> SolverStatus.INFEASIBLE;
            default -> SolverStatus.UNKNOWN;
        };
    }
}
