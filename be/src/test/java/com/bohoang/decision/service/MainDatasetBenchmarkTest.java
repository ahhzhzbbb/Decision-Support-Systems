package com.bohoang.decision.service;

import com.bohoang.decision.domain.entity.Application;
import com.bohoang.decision.domain.entity.Room;
import com.bohoang.decision.domain.enums.SolverStatus;
import com.bohoang.decision.engine.MetricsCalculator;
import com.bohoang.decision.engine.OrToolsAllocationSolver;
import com.bohoang.decision.engine.ScoringService;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.PlanMetrics;
import com.bohoang.decision.engine.model.PolicyParameters;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.SolveResult;
import com.bohoang.decision.repository.ApplicationRepository;
import com.bohoang.decision.repository.RoomRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class MainDatasetBenchmarkTest {

    @Autowired
    private SeedDataService seedDataService;
    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private ScoringService scoringService;
    @Autowired
    private OrToolsAllocationSolver solver;
    @Autowired
    private MetricsCalculator metricsCalculator;
    @Autowired
    private PolicyPresetService policyPresetService;

    @Test
    @DisplayName("Seed 1,200 apps / 160 rooms (800 slots) and benchmark Academic, Social, Balanced, and Quota What-if")
    void benchmarkMain1200Dataset() {
        SeedDataService.SeedSummary summary = seedDataService.seedMain1200(SeedDataService.DEFAULT_SEED);
        assertEquals(5, summary.buildingCount());
        assertEquals(160, summary.roomCount());
        assertEquals(960, summary.designCapacity());
        assertEquals(60, summary.maintenanceSlots());
        assertEquals(100, summary.reservedSlots());
        assertEquals(800, summary.availableSlots());
        assertEquals(1200, summary.validApplications());
        assertEquals(10, summary.invalidApplications());

        List<Application> apps = applicationRepository.findAllByPeriodIdWithDetails(summary.periodId());
        List<Room> rooms = roomRepository.findAllWithBuilding();

        ProblemInstance problem = scoringService.buildProblemInstance(
                summary.periodId(),
                summary.academicYear(),
                apps.stream().map(ApplicationData::fromEntity).toList(),
                rooms.stream().map(RoomData::fromEntity).toList(),
                null
        );

        assertEquals(1200, problem.validApplications().size());
        assertEquals(10, problem.invalidApplications().size());
        System.out.printf("Main 1200x160 problem built: valid=%d, invalid=%d, feasiblePairs=%d%n",
                problem.validApplications().size(), problem.invalidApplications().size(), problem.feasiblePairs().size());

        for (String presetCode : List.of("ACADEMIC", "SOCIAL", "BALANCED")) {
            PolicyPresetService.PolicyPreset preset = policyPresetService.getPresetByCode(presetCode);
            SolveResult res = solver.solve(problem, preset.parameters());
            assertTrue(res.verification().valid(), () -> "Violations: " + res.verification().violations());
            assertEquals(SolverStatus.OPTIMAL, res.solverStatus());
            PlanMetrics m = metricsCalculator.calculate(problem, res.assignments());
            System.out.printf(
                    "[%s] status=%s time=%dms K*=%d/%d avgAcad=%.2f hardship=%d/%d (%.1f%%) freshman=%d/%d (%.1f%%) renewal=%.1f%% avgSuit=%.2f%n",
                    presetCode, res.solverStatus(), res.solveTimeMs(),
                    res.allocatedCountK(), m.validApplicationCount(),
                    m.avgAcademicScore(),
                    m.hardshipAllocatedCount(), m.hardshipValidCount(), m.hardshipSupportRate() * 100,
                    m.freshmanAllocatedCount(), m.freshmanValidCount(), m.freshmanSupportRate() * 100,
                    m.renewalSatisfactionRate() * 100,
                    m.avgSuitabilityScore()
            );
        }

        // Also test quota scenario (e.g., 55% freshman, 35% hardship on balanced weights)
        PolicyParameters quotaPolicy = new PolicyParameters(0.15, 0.20, 0.15, 0.15, 0.15, 0.20, 0.55, 0.35);
        SolveResult quotaRes = solver.solve(problem, quotaPolicy);
        assertTrue(quotaRes.verification().valid(), () -> "Violations: " + quotaRes.verification().violations());
        assertTrue(quotaRes.solverStatus() == SolverStatus.OPTIMAL || quotaRes.solverStatus() == SolverStatus.FEASIBLE);
        System.out.printf("[QUOTA 55%%F/35%%H] status=%s time=%dms K0=%d -> K*=%d (loss=%d)%n",
                quotaRes.solverStatus(), quotaRes.solveTimeMs(),
                quotaRes.baselineCapacityK0(), quotaRes.allocatedCountK(), quotaRes.capacityLossDueToQuotas());
    }
}
