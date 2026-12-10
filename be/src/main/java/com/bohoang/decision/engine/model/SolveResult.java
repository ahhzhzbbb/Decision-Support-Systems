package com.bohoang.decision.engine.model;

import com.bohoang.decision.domain.enums.SolverStatus;

import java.util.List;

public record SolveResult(
        SolverStatus solverStatus,
        boolean stage1ProvenOptimal,
        boolean stage2ProvenOptimal,
        int baselineCapacityK0,
        int allocatedCountK,
        int capacityLossDueToQuotas,
        Double objectiveValue,
        double totalSuitabilityF6,
        long solveTimeMs,
        String solverEngine,
        String solverNote,
        List<AssignmentOutcome> assignments,
        VerificationResult verification
) {
}
