package com.bohoang.decision.config;

import com.bohoang.decision.repository.RegistrationPeriodRepository;
import com.bohoang.decision.service.PlanService;
import com.bohoang.decision.service.PolicyPresetService;
import com.bohoang.decision.service.SeedDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Optional startup seeder controlled by `dss.seed.auto-if-empty` (default false).
 * When enabled (e.g. in docker-compose), seeds MAIN_1200 + 3 baseline plans if the database is empty.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class StartupDataSeeder implements ApplicationRunner {

    private final RegistrationPeriodRepository periodRepository;
    private final SeedDataService seedDataService;
    private final PolicyPresetService policyPresetService;
    private final PlanService planService;

    @Value("${dss.seed.auto-if-empty:false}")
    private boolean autoSeedIfEmpty;

    @Override
    public void run(ApplicationArguments args) {
        if (!autoSeedIfEmpty) {
            return;
        }
        if (periodRepository.count() > 0) {
            log.info("Database already contains registration periods; skipping auto-seed.");
            return;
        }
        log.info("Database is empty and dss.seed.auto-if-empty=true. Seeding MAIN_1200 dataset and 3 baseline plans...");
        SeedDataService.SeedSummary summary = seedDataService.seedMain1200(SeedDataService.DEFAULT_SEED);
        for (String code : List.of("ACADEMIC", "SOCIAL", "BALANCED")) {
            PolicyPresetService.PolicyPreset preset = policyPresetService.getPresetByCode(code);
            var p = preset.parameters();
            planService.solveAndSavePlan(summary.periodId(), new PlanService.SolvePlanRequest(
                    preset.name(),
                    p.academicWeight(),
                    p.hardshipWeight(),
                    p.distanceWeight(),
                    p.freshmanWeight(),
                    p.renewalWeight(),
                    p.suitabilityWeight(),
                    p.minFreshmanRatio(),
                    p.minHardshipRatio(),
                    true,
                    30
            ));
        }
        log.info("Auto-seed completed: periodId={}, validApps={}, availableSlots={}, 3 baseline plans saved.",
                summary.periodId(), summary.validApplications(), summary.availableSlots());
    }
}
