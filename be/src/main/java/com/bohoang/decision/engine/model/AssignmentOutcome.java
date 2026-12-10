package com.bohoang.decision.engine.model;

public record AssignmentOutcome(
        int applicationId,
        Integer roomId,
        Double priorityScore,
        Double suitabilityScore,
        double objectiveContribution
) {
    public boolean isAllocated() {
        return roomId != null;
    }
}
