package com.bohoang.decision.web.controller;

import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.service.ComparisonService;
import com.bohoang.decision.service.ExplanationService;
import com.bohoang.decision.service.PlanService;
import com.bohoang.decision.service.WhatIfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "3. DSS Optimization, Comparison, What-if, Explanation & Approval")
public class PlanController {

    private final PlanService planService;
    private final ExplanationService explanationService;
    private final ComparisonService comparisonService;
    private final WhatIfService whatIfService;

    @PostMapping("/periods/{periodId}/plans/solve")
    @Operation(summary = "Run 2-stage ILP solver, verify R1-R10, and save a new DRAFT plan")
    public PlanService.PlanSummaryResponse solveAndSavePlan(
            @PathVariable int periodId,
            @Valid @RequestBody PlanService.SolvePlanRequest request) {
        return planService.solveAndSavePlan(periodId, request);
    }

    @GetMapping("/periods/{periodId}/plans")
    @Operation(summary = "List all saved plans for a registration period with 15 KPI metrics")
    public List<PlanService.PlanSummaryResponse> listPlans(@PathVariable int periodId) {
        return planService.listPlans(periodId);
    }

    @GetMapping("/plans/{planId}")
    @Operation(summary = "Get detail and 15 KPI metrics for a single plan")
    public PlanService.PlanSummaryResponse getPlanDetail(@PathVariable int planId) {
        return planService.getPlanDetail(planId);
    }

    @GetMapping("/plans/{planId}/assignments")
    @Operation(summary = "List allocated/waitlisted rows and room-grouped view for a plan")
    public PlanService.PlanAssignmentsResponse getPlanAssignments(
            @PathVariable int planId,
            @RequestParam(required = false) Boolean allocatedOnly,
            @RequestParam(required = false) Integer roomId,
            @RequestParam(required = false) Integer buildingId,
            @RequestParam(required = false) Gender gender,
            @RequestParam(required = false) ApplicationType applicationType,
            @RequestParam(required = false) String search) {
        return planService.getPlanAssignments(planId, allocatedOnly, roomId, buildingId, gender, applicationType, search);
    }

    @GetMapping("/plans/{planId}/applications/{applicationId}/explain")
    @Operation(summary = "Explain criteria scores, suitability breakdown, or waitlist reason for one application")
    public ExplanationService.ApplicationExplanationResponse explainApplication(
            @PathVariable int planId,
            @PathVariable int applicationId) {
        return explanationService.explain(planId, applicationId);
    }

    @GetMapping("/periods/{periodId}/plans/compare")
    @Operation(summary = "Compare 2+ plans on the same period with 15 KPIs and status-change diff")
    public ComparisonService.PlanComparisonResponse comparePlans(
            @PathVariable int periodId,
            @RequestParam List<Integer> planIds,
            @RequestParam(required = false) Integer baselinePlanId) {
        return comparisonService.comparePlans(periodId, planIds, baselinePlanId);
    }

    @PostMapping("/periods/{periodId}/what-if")
    @Operation(summary = "Run in-memory What-if sensitivity simulation without modifying database")
    public WhatIfService.WhatIfResponse simulateWhatIf(
            @PathVariable int periodId,
            @Valid @RequestBody WhatIfService.WhatIfRequest request) {
        return whatIfService.simulate(periodId, request);
    }

    @PostMapping("/plans/{planId}/approve")
    @Operation(summary = "Re-verify R1-R10 against current DB resources and approve plan (max 1 APPROVED per period)")
    public PlanService.PlanSummaryResponse approvePlan(
            @PathVariable int planId,
            @RequestParam(defaultValue = "false") boolean confirmFeasible) {
        return planService.approvePlan(planId, confirmFeasible);
    }

    @DeleteMapping("/plans/{planId}")
    @Operation(summary = "Delete a DRAFT or SUPERSEDED plan")
    public ResponseEntity<Void> deletePlan(@PathVariable int planId) {
        planService.deletePlan(planId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/plans/{planId}/export", produces = "text/csv; charset=UTF-8")
    @Operation(summary = "Export plan allocation CSV (PUBLIC hides sensitive socio-economic/accessibility fields)")
    public ResponseEntity<byte[]> exportPlanCsv(
            @PathVariable int planId,
            @RequestParam(defaultValue = "PUBLIC") PlanService.ExportScope scope) {
        String csv = planService.exportPlanCsv(planId, scope);
        String filename = "plan_" + planId + "_" + scope.name().toLowerCase() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
