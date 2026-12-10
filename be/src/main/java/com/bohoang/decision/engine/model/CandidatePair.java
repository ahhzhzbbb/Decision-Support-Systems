package com.bohoang.decision.engine.model;

public record CandidatePair(
        int applicationId,
        int roomId,
        double suitabilityScore,
        SuitabilityBreakdown breakdown
) {
}
