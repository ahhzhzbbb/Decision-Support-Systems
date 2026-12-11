package com.bohoang.decision.engine.model;

public record SuitabilityBreakdown(
        double locationScore,
        double locationWeightUsed,
        double priceScore,
        double priceWeightUsed,
        Double capacityScore,
        double capacityWeightUsed,
        Double airConditionerScore,
        double airConditionerWeightUsed,
        Double residencyScore,
        double residencyWeightUsed,
        double totalSuitabilityScore
) {
}
