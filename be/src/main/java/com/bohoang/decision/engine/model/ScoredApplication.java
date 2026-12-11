package com.bohoang.decision.engine.model;

import java.util.List;
import java.util.Map;

public record ScoredApplication(
        ApplicationData application,
        boolean freshman,
        boolean hardshipGroup,
        double academicScore,
        double hardshipScore,
        double distanceScore,
        double freshmanScore,
        double renewalScore,
        List<Integer> feasibleRoomIds,
        Map<String, Integer> rejectionReasonCounts
) {
    public int applicationId() {
        return application.applicationId();
    }

    public boolean hasFeasibleRooms() {
        return !feasibleRoomIds.isEmpty();
    }
}
