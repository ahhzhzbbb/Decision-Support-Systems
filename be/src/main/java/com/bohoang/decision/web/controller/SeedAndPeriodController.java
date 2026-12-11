package com.bohoang.decision.web.controller;

import com.bohoang.decision.service.DataManagementService;
import com.bohoang.decision.service.PeriodOverviewService;
import com.bohoang.decision.service.PolicyPresetService;
import com.bohoang.decision.service.SeedDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "1. Periods, Seed & Policy Presets")
public class SeedAndPeriodController {

    private final SeedDataService seedDataService;
    private final PolicyPresetService policyPresetService;
    private final DataManagementService dataManagementService;
    private final PeriodOverviewService periodOverviewService;

    @PostMapping("/seed/main-1200")
    @Operation(summary = "Seed main 1,200-application / 160-room (800-slot) dataset")
    public SeedDataService.SeedSummary seedMain1200(
            @RequestParam(defaultValue = "" + SeedDataService.DEFAULT_SEED) long seed) {
        return seedDataService.seedMain1200(seed);
    }

    @PostMapping("/seed/small-demo")
    @Operation(summary = "Seed small demo dataset (8 apps, 4 rooms) for constraint verification demo")
    public SeedDataService.SeedSummary seedSmallDemo() {
        return seedDataService.seedSmallDemo();
    }

    @GetMapping("/policy-presets")
    @Operation(summary = "List the 6 policy weight presets from Section 7.1")
    public List<PolicyPresetService.PolicyPreset> listPresets() {
        return policyPresetService.getAllPresets();
    }

    @GetMapping("/periods")
    @Operation(summary = "List registration periods")
    public List<DataManagementService.PeriodDto> listPeriods() {
        return dataManagementService.listPeriods();
    }

    @PostMapping("/periods")
    @Operation(summary = "Create a registration period")
    public DataManagementService.PeriodDto createPeriod(@Valid @RequestBody DataManagementService.PeriodDto dto) {
        return dataManagementService.createPeriod(dto);
    }

    @GetMapping("/periods/{periodId}/overview")
    @Operation(summary = "Get start-of-year supply/demand overview for a registration period")
    public PeriodOverviewService.PeriodOverviewResponse getPeriodOverview(@PathVariable int periodId) {
        return periodOverviewService.getOverview(periodId);
    }
}
