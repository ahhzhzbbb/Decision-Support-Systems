package com.bohoang.decision.engine;

import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.domain.enums.RoomStatus;
import com.bohoang.decision.domain.enums.SolverStatus;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.AssignmentOutcome;
import com.bohoang.decision.engine.model.CandidatePair;
import com.bohoang.decision.engine.model.PlanMetrics;
import com.bohoang.decision.engine.model.PolicyParameters;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import com.bohoang.decision.engine.model.SolveResult;
import com.bohoang.decision.engine.model.SuitabilityBreakdown;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies all 11 mandatory specification test cases A through K (Section 10.2 & 7.2).
 */
class AllocationEngineCasesTest {

    private ValidationService validationService;
    private ScoringService scoringService;
    private SolutionVerifier verifier;
    private OrToolsAllocationSolver solver;
    private MetricsCalculator metricsCalculator;

    private static final LocalDate REG_START = LocalDate.of(2026, 8, 1);
    private static final LocalDate REG_END = LocalDate.of(2026, 8, 20);
    private static final LocalDateTime SUBMITTED = LocalDateTime.of(2026, 8, 10, 9, 0);

    @BeforeEach
    void setUp() {
        validationService = new ValidationService();
        scoringService = new ScoringService(validationService);
        verifier = new SolutionVerifier();
        solver = new OrToolsAllocationSolver(verifier);
        metricsCalculator = new MetricsCalculator();
    }

    // -------------------------------------------------------------------------
    // Case A: Policy change on Section 7.2 reference table (S1..S6, R1..R2)
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case A: Policy switch (Academic vs Social) matches Section 7.2 & brute-force reference")
    void caseA_policySwitchAndBruteForceCheck() {
        RoomData r1 = room(1, 1, "B1", "R1", 2, 0, Gender.MALE, 500_000, false, true, RoomStatus.ACTIVE);
        RoomData r2 = room(2, 1, "B1", "R2", 2, 0, Gender.MALE, 500_000, false, true, RoomStatus.ACTIVE);
        List<RoomData> rooms = List.of(r1, r2);

        // Build exact pre-normalized scores from Section 7.2 table
        List<ScoredApplication> apps = List.of(
                scoredApp(1, "S1", true, false, ApplicationType.NEW, 100, 0, 80, 100, 0, List.of(1, 2)),
                scoredApp(2, "S2", false, true, ApplicationType.NEW, 60, 100, 90, 0, 0, List.of(1, 2)),
                scoredApp(3, "S3", true, true, ApplicationType.NEW, 80, 80, 100, 100, 0, List.of(1, 2)),
                scoredApp(4, "S4", false, false, ApplicationType.NEW, 100, 0, 30, 0, 0, List.of(1, 2)),
                scoredApp(5, "S5", false, true, ApplicationType.RENEWAL, 80, 50, 60, 0, 100, List.of(1, 2)),
                scoredApp(6, "S6", true, false, ApplicationType.NEW, 80, 0, 20, 100, 0, List.of(1, 2))
        );

        double[][] pMatrix = {
                {90, 60}, // S1
                {80, 60}, // S2
                {90, 70}, // S3
                {60, 90}, // S4
                {60, 90}, // S5
                {60, 90}  // S6
        };
        ProblemInstance problem = buildCustomScoredProblem(rooms, apps, pMatrix);

        PolicyParameters academicPolicy = new PolicyParameters(0.60, 0.10, 0.10, 0.10, 0.10, 0.0, 0.0, 0.0);
        PolicyParameters socialPolicy = new PolicyParameters(0.10, 0.60, 0.15, 0.10, 0.05, 0.0, 0.0, 0.0);

        // Solve Academic policy
        SolveResult resAcad = solver.solve(problem, academicPolicy);
        assertTrue(resAcad.verification().valid(), () -> "Violations: " + resAcad.verification().violations());
        assertEquals(SolverStatus.OPTIMAL, resAcad.solverStatus());
        assertEquals(4, resAcad.allocatedCountK());
        assertEquals(286.0, resAcad.objectiveValue(), 1e-4);
        assertEquals(360.0, resAcad.totalSuitabilityF6(), 1e-4); // avg 90.0 * 4
        assertEquals(Set.of(1, 3, 4, 5), allocatedAppIds(resAcad));
        assertEquals(Set.of(2, 6), waitlistedAppIds(resAcad));
        PlanMetrics mAcad = metricsCalculator.calculate(problem, resAcad.assignments());
        assertEquals(90.0, mAcad.avgAcademicScore(), 1e-4);
        assertEquals(2, mAcad.hardshipAllocatedCount());
        assertEquals(2, mAcad.freshmanAllocatedCount());
        assertEquals(1, mAcad.renewalAllocatedCount());
        assertEquals(90.0, mAcad.avgSuitabilityScore(), 1e-4);

        // Solve Social policy
        SolveResult resSoc = solver.solve(problem, socialPolicy);
        assertTrue(resSoc.verification().valid(), () -> "Violations: " + resSoc.verification().violations());
        assertEquals(SolverStatus.OPTIMAL, resSoc.solverStatus());
        assertEquals(4, resSoc.allocatedCountK());
        assertEquals(244.5, resSoc.objectiveValue(), 1e-4);
        assertEquals(330.0, resSoc.totalSuitabilityF6(), 1e-4); // avg 82.5 * 4
        assertEquals(Set.of(1, 2, 3, 5), allocatedAppIds(resSoc));
        assertEquals(Set.of(4, 6), waitlistedAppIds(resSoc));
        assertEquals(1, assignedRoom(resSoc, 1)); // S1 must be in R1
        PlanMetrics mSoc = metricsCalculator.calculate(problem, resSoc.assignments());
        assertEquals(80.0, mSoc.avgAcademicScore(), 1e-4);
        assertEquals(3, mSoc.hardshipAllocatedCount());
        assertEquals(2, mSoc.freshmanAllocatedCount());
        assertEquals(1, mSoc.renewalAllocatedCount());
        assertEquals(82.5, mSoc.avgSuitabilityScore(), 1e-4);

        // Exhaustive brute-force check across all 90 feasible 4-student assignments
        double[] bruteAcad = bruteForceBestZF6(apps, pMatrix, academicPolicy);
        double[] bruteSoc = bruteForceBestZF6(apps, pMatrix, socialPolicy);
        assertEquals(bruteAcad[0], resAcad.objectiveValue(), 1e-4);
        assertEquals(bruteAcad[1], resAcad.totalSuitabilityF6(), 1e-4);
        assertEquals(bruteSoc[0], resSoc.objectiveValue(), 1e-4);
        assertEquals(bruteSoc[1], resSoc.totalSuitabilityF6(), 1e-4);
    }

    // -------------------------------------------------------------------------
    // Case B: Competition for cheap room (A budget 800k, B budget 500k)
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case B: Budget-aware assignment puts A in 800k room and B in 500k room (2/2)")
    void caseB_cheapRoomCompetition() {
        RoomData cheapRoom = room(1, 1, "B1", "101", 1, 0, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);
        RoomData expensiveRoom = room(2, 1, "B1", "102", 1, 0, Gender.MALE, 800_000, false, false, RoomStatus.ACTIVE);

        ApplicationData appA = app(1, "A", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false,
                28.0, null, ApplicationType.NEW, null, 800_000, false, true);
        ApplicationData appB = app(2, "B", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false,
                25.0, null, ApplicationType.NEW, null, 500_000, false, true);

        ProblemInstance problem = scoringService.buildProblemInstance(1, "2026-2027", List.of(appA, appB),
                List.of(cheapRoom, expensiveRoom), null);
        SolveResult res = solver.solve(problem, balancedPolicy(0.0, 0.0));

        assertTrue(res.verification().valid());
        assertEquals(2, res.allocatedCountK());
        assertEquals(2, assignedRoom(res, 1)); // A -> 800k room
        assertEquals(1, assignedRoom(res, 2)); // B -> 500k room
    }

    // -------------------------------------------------------------------------
    // Case C: Group quota reduces capacity 10 -> 6 (loss = 4)
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case C: 30% freshman quota with 2/10 freshmen reduces allocation from 10 to 6")
    void caseC_groupQuotaCapacityDrop() {
        RoomData room1 = room(1, 1, "B1", "101", 10, 0, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);
        List<ApplicationData> apps = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            boolean freshman = (i <= 2);
            apps.add(app(i, "S" + i, Gender.MALE, freshman ? 2026 : 2024, EconomicStatus.NORMAL, false, false,
                    freshman ? 27.0 : 25.0, freshman ? null : 3.2, ApplicationType.NEW, null, 1_000_000, false, true));
        }

        ProblemInstance problem = scoringService.buildProblemInstance(1, "2026-2027", apps, List.of(room1), null);
        SolveResult noQuota = solver.solve(problem, balancedPolicy(0.0, 0.0));
        assertEquals(10, noQuota.allocatedCountK());

        SolveResult withQuota = solver.solve(problem, balancedPolicy(0.30, 0.0));
        assertTrue(withQuota.verification().valid());
        assertEquals(10, withQuota.baselineCapacityK0());
        assertEquals(6, withQuota.allocatedCountK());
        assertEquals(4, withQuota.capacityLossDueToQuotas());
    }

    // -------------------------------------------------------------------------
    // Case D: Gender separation (4M, 2F apps vs 2M, 4F slots -> 4 allocated)
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case D: Strict gender separation leaves 2 male waitlisted despite 2 empty female slots")
    void caseD_genderSupplyDemandMismatch() {
        RoomData maleRoom = room(1, 1, "B1", "M1", 2, 0, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);
        RoomData femaleRoom = room(2, 1, "B1", "F1", 4, 0, Gender.FEMALE, 500_000, false, false, RoomStatus.ACTIVE);

        List<ApplicationData> apps = List.of(
                app(1, "M1", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false, 28.0, null, ApplicationType.NEW, null, 800_000, false, true),
                app(2, "M2", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false, 27.0, null, ApplicationType.NEW, null, 800_000, false, true),
                app(3, "M3", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false, 26.0, null, ApplicationType.NEW, null, 800_000, false, true),
                app(4, "M4", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false, 25.0, null, ApplicationType.NEW, null, 800_000, false, true),
                app(5, "F1", Gender.FEMALE, 2026, EconomicStatus.NORMAL, false, false, 25.0, null, ApplicationType.NEW, null, 800_000, false, true),
                app(6, "F2", Gender.FEMALE, 2026, EconomicStatus.NORMAL, false, false, 24.0, null, ApplicationType.NEW, null, 800_000, false, true)
        );

        ProblemInstance problem = scoringService.buildProblemInstance(1, "2026-2027", apps, List.of(maleRoom, femaleRoom), null);
        SolveResult res = solver.solve(problem, balancedPolicy(0.0, 0.0));
        PlanMetrics metrics = metricsCalculator.calculate(problem, res.assignments());

        assertTrue(res.verification().valid());
        assertEquals(4, res.allocatedCountK());
        assertEquals(2, metrics.maleAllocatedCount());
        assertEquals(2, metrics.femaleAllocatedCount());
        assertEquals(0.5, metrics.maleSatisfactionRate(), 1e-6);
        assertEquals(1.0, metrics.femaleSatisfactionRate(), 1e-6);
    }

    // -------------------------------------------------------------------------
    // Case E: Maintenance & reserved slots
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case E: Only 1 slot available after reserved_slots=3 and maintenance room excluded")
    void caseE_maintenanceAndReservedSlots() {
        RoomData activeRoom = room(1, 1, "B1", "101", 4, 3, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);
        RoomData maintRoom = room(2, 1, "B1", "102", 4, 0, Gender.MALE, 500_000, false, false, RoomStatus.MAINTENANCE);

        List<ApplicationData> apps = List.of(
                app(1, "M1", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false, 28.0, null, ApplicationType.NEW, null, 800_000, false, true),
                app(2, "M2", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false, 27.0, null, ApplicationType.NEW, null, 800_000, false, true),
                app(3, "M3", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false, 26.0, null, ApplicationType.NEW, null, 800_000, false, true)
        );

        ProblemInstance problem = scoringService.buildProblemInstance(1, "2026-2027", apps, List.of(activeRoom, maintRoom), null);
        SolveResult res = solver.solve(problem, balancedPolicy(0.0, 0.0));

        assertTrue(res.verification().valid());
        assertEquals(1, res.allocatedCountK());
        assertEquals(1, assignedRoom(res, 1));
    }

    // -------------------------------------------------------------------------
    // Case F: Accessibility requirement
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case F: Student needing accessible room gets accessible room, both allocated (2/2)")
    void caseF_accessibilityRequirement() {
        RoomData accessibleRoom = room(1, 1, "B1", "101", 1, 0, Gender.MALE, 500_000, false, true, RoomStatus.ACTIVE);
        RoomData normalRoom = room(2, 1, "B1", "201", 1, 0, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);

        ApplicationData appA = app(1, "A", Gender.MALE, 2026, EconomicStatus.NORMAL, false, true,
                25.0, null, ApplicationType.NEW, null, 800_000, false, true);
        ApplicationData appB = app(2, "B", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false,
                29.0, null, ApplicationType.NEW, null, 800_000, false, true);

        ProblemInstance problem = scoringService.buildProblemInstance(1, "2026-2027", List.of(appA, appB),
                List.of(accessibleRoom, normalRoom), null);
        SolveResult res = solver.solve(problem, balancedPolicy(0.0, 0.0));

        assertTrue(res.verification().valid());
        assertEquals(2, res.allocatedCountK());
        assertEquals(1, assignedRoom(res, 1)); // A -> accessible room
        assertEquals(2, assignedRoom(res, 2)); // B -> normal room
    }

    // -------------------------------------------------------------------------
    // Case G: Transfer with/without accepting old room as fallback
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case G: TRANSFER with only old room eligible waits if preferKeepRoom=false, gets old room if true")
    void caseG_transferOldRoomFallback() {
        RoomData oldRoom = room(1, 1, "B1", "101", 2, 0, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);
        RoomData tooExpensiveRoom = room(2, 1, "B1", "102", 2, 0, Gender.MALE, 1_500_000, false, false, RoomStatus.ACTIVE);

        ApplicationData transferNoKeep = app(1, "T1", Gender.MALE, 2024, EconomicStatus.NORMAL, false, false,
                25.0, 3.3, ApplicationType.TRANSFER, 1, 600_000, false, true);
        ProblemInstance p1 = scoringService.buildProblemInstance(1, "2026-2027", List.of(transferNoKeep),
                List.of(oldRoom, tooExpensiveRoom), null);
        SolveResult r1 = solver.solve(p1, balancedPolicy(0.0, 0.0));
        assertTrue(r1.verification().valid());
        assertEquals(0, r1.allocatedCountK());

        ApplicationData transferAcceptKeep = app(1, "T1", Gender.MALE, 2024, EconomicStatus.NORMAL, false, false,
                25.0, 3.3, ApplicationType.TRANSFER, 1, 600_000, true, true);
        ProblemInstance p2 = scoringService.buildProblemInstance(1, "2026-2027", List.of(transferAcceptKeep),
                List.of(oldRoom, tooExpensiveRoom), null);
        SolveResult r2 = solver.solve(p2, balancedPolicy(0.0, 0.0));
        assertTrue(r2.verification().valid());
        assertEquals(1, r2.allocatedCountK());
        assertEquals(1, assignedRoom(r2, 1));
    }

    // -------------------------------------------------------------------------
    // Case H: Freshman NULL CPA, invalid app filtered, low-budget app waitlisted
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case H: Freshman scored via admission, invalid excluded before solve, under-budget waitlisted")
    void caseH_validationAndAcademicHandling() {
        RoomData room1 = room(1, 1, "B1", "101", 4, 0, Gender.MALE, 700_000, false, false, RoomStatus.ACTIVE);

        ApplicationData freshman = app(1, "F1", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false,
                28.5, null, ApplicationType.NEW, null, 800_000, false, true);
        ApplicationData invalidApp = app(2, "INV1", Gender.MALE, 2024, EconomicStatus.NORMAL, false, false,
                25.0, 3.0, ApplicationType.NEW, null, 800_000, false, false);
        ApplicationData underBudget = app(3, "LOW1", Gender.MALE, 2024, EconomicStatus.POOR, false, false,
                25.0, 3.5, ApplicationType.NEW, null, 400_000, false, true);

        ProblemInstance problem = scoringService.buildProblemInstance(1, "2026-2027",
                List.of(freshman, invalidApp, underBudget), List.of(room1), null);

        assertEquals(2, problem.validApplications().size());
        assertEquals(1, problem.invalidApplications().size());
        assertEquals(2, problem.invalidApplications().get(0).applicationId());
        assertEquals(100.0, problem.validAppsById().get(1).academicScore(), 1e-6);

        SolveResult res = solver.solve(problem, balancedPolicy(0.0, 0.0));
        PlanMetrics metrics = metricsCalculator.calculate(problem, res.assignments());
        assertTrue(res.verification().valid());
        assertEquals(1, res.allocatedCountK());
        assertEquals(1, assignedRoom(res, 1));
        assertNull(assignedRoom(res, 3));
        assertEquals(1, metrics.noFeasibleRoomCount());
    }

    // -------------------------------------------------------------------------
    // Case I: Zero available resources (all full or maintenance)
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case I: Zero available slots yields 0 allocated and N/A (null) for 0-denominator metrics")
    void caseI_noAvailableResources() {
        RoomData fullRoom = room(1, 1, "B1", "101", 4, 4, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);
        RoomData maintRoom = room(2, 1, "B1", "102", 4, 0, Gender.MALE, 500_000, false, false, RoomStatus.MAINTENANCE);

        ApplicationData app1 = app(1, "S1", Gender.MALE, 2026, EconomicStatus.POOR, false, false,
                28.0, null, ApplicationType.NEW, null, 800_000, false, true);

        ProblemInstance problem = scoringService.buildProblemInstance(1, "2026-2027", List.of(app1),
                List.of(fullRoom, maintRoom), null);
        SolveResult res = solver.solve(problem, balancedPolicy(0.0, 0.0));
        PlanMetrics metrics = metricsCalculator.calculate(problem, res.assignments());

        assertTrue(res.verification().valid());
        assertEquals(SolverStatus.OPTIMAL, res.solverStatus());
        assertEquals(0, res.allocatedCountK());
        assertEquals(1, metrics.waitlistedCount());
        assertNull(metrics.availableSlotUtilizationRate());
        assertNull(metrics.avgAcademicScore());
        assertNull(metrics.avgMonthlyPrice());
        assertNull(metrics.avgSuitabilityScore());
        assertNull(metrics.keepOldRoomRate());
    }

    // -------------------------------------------------------------------------
    // Case J: Suitability weight w6 changes winner (80/20 -> A, 20/80 -> B)
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case J: Increasing w6 flips selected student from A (84 vs 66) to B (84 vs 36)")
    void caseJ_suitabilityWeightFlip() {
        RoomData r1 = room(1, 1, "B1", "R1", 1, 0, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);
        List<ScoredApplication> apps = List.of(
                scoredApp(1, "A", false, false, ApplicationType.NEW, 100, 0, 0, 0, 0, List.of(1)),
                scoredApp(2, "B", false, false, ApplicationType.NEW, 60, 0, 0, 0, 0, List.of(1))
        );
        double[][] pMatrix = {
                {20}, // A
                {90}  // B
        };
        ProblemInstance problem = buildCustomScoredProblem(List.of(r1), apps, pMatrix);

        PolicyParameters acadHeavy = new PolicyParameters(0.80, 0, 0, 0, 0, 0.20, 0, 0);
        SolveResult rAcad = solver.solve(problem, acadHeavy);
        assertTrue(rAcad.verification().valid());
        assertEquals(1, rAcad.allocatedCountK());
        assertEquals(Set.of(1), allocatedAppIds(rAcad));
        assertEquals(84.0, rAcad.objectiveValue(), 1e-4);

        PolicyParameters suitHeavy = new PolicyParameters(0.20, 0, 0, 0, 0, 0.80, 0, 0);
        SolveResult rSuit = solver.solve(problem, suitHeavy);
        assertTrue(rSuit.verification().valid());
        assertEquals(1, rSuit.allocatedCountK());
        assertEquals(Set.of(2), allocatedAppIds(rSuit));
        assertEquals(84.0, rSuit.objectiveValue(), 1e-4);
    }

    // -------------------------------------------------------------------------
    // Case K: Overlapping quotas (A satisfies both freshman and hardship)
    // -------------------------------------------------------------------------
    @Test
    @DisplayName("Case K: Student belonging to both freshman and hardship groups satisfies both 50% quotas")
    void caseK_overlappingQuotas() {
        RoomData r1 = room(1, 1, "B1", "R1", 2, 0, Gender.MALE, 500_000, false, false, RoomStatus.ACTIVE);
        List<ApplicationData> apps = List.of(
                // A: Freshman + Hardship
                app(1, "A", Gender.MALE, 2026, EconomicStatus.POOR, false, false, 24.0, null, ApplicationType.NEW, null, 800_000, false, true),
                // B: Neither (high CPA)
                app(2, "B", Gender.MALE, 2024, EconomicStatus.NORMAL, false, false, 25.0, 3.9, ApplicationType.NEW, null, 800_000, false, true),
                // C: Neither (high CPA)
                app(3, "C", Gender.MALE, 2024, EconomicStatus.NORMAL, false, false, 25.0, 3.8, ApplicationType.NEW, null, 800_000, false, true),
                // D: Freshman only
                app(4, "D", Gender.MALE, 2026, EconomicStatus.NORMAL, false, false, 29.0, null, ApplicationType.NEW, null, 800_000, false, true)
        );

        ProblemInstance problem = scoringService.buildProblemInstance(1, "2026-2027", apps, List.of(r1), null);
        SolveResult res = solver.solve(problem, balancedPolicy(0.50, 0.50));

        assertTrue(res.verification().valid());
        assertEquals(2, res.allocatedCountK());
        assertTrue(allocatedAppIds(res).contains(1), "Student A must be selected to satisfy both 50% quotas");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private static PolicyParameters balancedPolicy(double alpha, double beta) {
        return new PolicyParameters(0.15, 0.20, 0.15, 0.15, 0.15, 0.20, alpha, beta);
    }

    private static RoomData room(int id, int bId, String bName, String num, int cap, int reserved,
                                 Gender gender, double price, boolean ac, boolean accessible, RoomStatus status) {
        return new RoomData(id, bId, bName, 0.5, true, num, cap, reserved, gender, price, 1, ac, accessible, status);
    }

    private static ApplicationData app(int id, String sid, Gender gender, int enrollYear, EconomicStatus econ,
                                       boolean policyPriority, boolean needsAccessible, Double admissionScore,
                                       Double cpa, ApplicationType type, Integer currentRoomId, double maxBudget,
                                       boolean preferKeepRoom, boolean isValid) {
        return new ApplicationData(
                id, sid, "Student " + sid, gender, enrollYear, "CS", "Province", 120.0,
                econ, policyPriority, needsAccessible,
                true, "THPT", admissionScore, 30.0, cpa, cpa, 85,
                1, 2026, REG_START, REG_END,
                type, currentRoomId, currentRoomId != null ? gender : null,
                maxBudget, null, null, false, preferKeepRoom, SUBMITTED, isValid
        );
    }

    private static ScoredApplication scoredApp(int id, String sid, boolean freshman, boolean hardship,
                                               ApplicationType type, double a, double h, double d, double n, double c,
                                               List<Integer> feasibleRooms) {
        ApplicationData data = app(
                id, sid, Gender.MALE, freshman ? 2026 : 2024,
                hardship ? EconomicStatus.HARDSHIP : EconomicStatus.NORMAL,
                false, false, 25.0, freshman ? null : 3.0,
                type, type == ApplicationType.RENEWAL ? 1 : null, 1_000_000, false, true
        );
        return new ScoredApplication(data, freshman, hardship, a, h, d, n, c, feasibleRooms, Map.of());
    }

    private static ProblemInstance buildCustomScoredProblem(
            List<RoomData> rooms,
            List<ScoredApplication> apps,
            double[][] pMatrix
    ) {
        Map<Integer, RoomData> roomsById = new LinkedHashMap<>();
        for (RoomData r : rooms) roomsById.put(r.roomId(), r);

        Map<Integer, ScoredApplication> appsById = new LinkedHashMap<>();
        List<CandidatePair> pairs = new ArrayList<>();
        Map<Integer, Map<Integer, CandidatePair>> pairMap = new HashMap<>();

        for (int i = 0; i < apps.size(); i++) {
            ScoredApplication app = apps.get(i);
            appsById.put(app.applicationId(), app);
            Map<Integer, CandidatePair> m = new LinkedHashMap<>();
            for (int j = 0; j < rooms.size(); j++) {
                double pVal = pMatrix[i][j];
                SuitabilityBreakdown bd = new SuitabilityBreakdown(pVal, 0.5, pVal, 0.5, null, 0, null, 0, null, 0, pVal);
                CandidatePair cp = new CandidatePair(app.applicationId(), rooms.get(j).roomId(), pVal, bd);
                pairs.add(cp);
                m.put(rooms.get(j).roomId(), cp);
            }
            pairMap.put(app.applicationId(), m);
        }

        return new ProblemInstance(1, "2026-2027", rooms, roomsById, apps, appsById, List.of(), pairs, pairMap);
    }

    private static Set<Integer> allocatedAppIds(SolveResult res) {
        return res.assignments().stream()
                .filter(AssignmentOutcome::isAllocated)
                .map(AssignmentOutcome::applicationId)
                .collect(Collectors.toSet());
    }

    private static Set<Integer> waitlistedAppIds(SolveResult res) {
        return res.assignments().stream()
                .filter(o -> !o.isAllocated())
                .map(AssignmentOutcome::applicationId)
                .collect(Collectors.toSet());
    }

    private static Integer assignedRoom(SolveResult res, int appId) {
        return res.assignments().stream()
                .filter(o -> o.applicationId() == appId)
                .findFirst()
                .map(AssignmentOutcome::roomId)
                .orElse(null);
    }

    /**
     * Exhaustive enumeration of all C(6,4) * C(4,2) = 90 feasible assignments for Case A reference check.
     */
    private static double[] bruteForceBestZF6(List<ScoredApplication> apps, double[][] pMatrix, PolicyParameters policy) {
        double bestZ = -1;
        double bestF6 = -1;
        int n = apps.size();
        for (int a = 0; a < n; a++) {
            for (int b = a + 1; b < n; b++) {
                for (int c = b + 1; c < n; c++) {
                    for (int d = c + 1; d < n; d++) {
                        int[] chosen = {a, b, c, d};
                        // Choose 2 of 4 for R1 (idx 0), remaining 2 for R2 (idx 1)
                        for (int r1i = 0; r1i < 4; r1i++) {
                            for (int r1j = r1i + 1; r1j < 4; r1j++) {
                                double z = 0;
                                double f6 = 0;
                                for (int k = 0; k < 4; k++) {
                                    int appIdx = chosen[k];
                                    int roomIdx = (k == r1i || k == r1j) ? 0 : 1;
                                    double qi = policy.computeQi(apps.get(appIdx));
                                    double pij = pMatrix[appIdx][roomIdx];
                                    z += qi + policy.suitabilityWeight() * pij;
                                    f6 += pij;
                                }
                                if (z > bestZ + 1e-9 || (Math.abs(z - bestZ) <= 1e-9 && f6 > bestF6 + 1e-9)) {
                                    bestZ = z;
                                    bestF6 = f6;
                                }
                            }
                        }
                    }
                }
            }
        }
        return new double[]{bestZ, bestF6};
    }
}
