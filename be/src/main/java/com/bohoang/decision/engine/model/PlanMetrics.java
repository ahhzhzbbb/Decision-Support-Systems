package com.bohoang.decision.engine.model;

import java.util.Map;

/**
 * All 15 DSS evaluation indicators defined in Section 7.3.
 * Any rate/average whose denominator is 0 is represented as null (N/A) rather than 0%.
 */
public record PlanMetrics(
        int totalAvailableSlots,
        int validApplicationCount,
        int invalidApplicationCount,
        int allocatedCount,
        int waitlistedCount,
        Double availableSlotUtilizationRate,
        Double demandSatisfactionRate,
        Double avgAcademicScore,
        int hardshipAllocatedCount,
        int hardshipValidCount,
        Double hardshipSupportRate,
        int freshmanAllocatedCount,
        int freshmanValidCount,
        Double freshmanSupportRate,
        int continuingNewAllocatedCount,
        int continuingNewValidCount,
        Double continuingNewSatisfactionRate,
        int renewalAllocatedCount,
        int renewalValidCount,
        Double renewalSatisfactionRate,
        int renewalKeepRoomMatchedCount,
        int renewalKeepRoomAllocatedWantedCount,
        Double keepOldRoomRate,
        int transferAllocatedCount,
        int transferValidCount,
        Double transferSatisfactionRate,
        int transferMovedToNewRoomCount,
        int maleAllocatedCount,
        int maleValidCount,
        Double maleSatisfactionRate,
        int femaleAllocatedCount,
        int femaleValidCount,
        Double femaleSatisfactionRate,
        Double avgMonthlyPrice,
        int noFeasibleRoomCount,
        Map<String, Integer> noFeasibleRoomReasons,
        Double avgSuitabilityScore
) {
}
