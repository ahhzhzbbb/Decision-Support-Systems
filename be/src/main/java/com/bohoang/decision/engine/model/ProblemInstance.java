package com.bohoang.decision.engine.model;

import java.util.List;
import java.util.Map;

public record ProblemInstance(
        int periodId,
        String academicYear,
        List<RoomData> rooms,
        Map<Integer, RoomData> roomsById,
        List<ScoredApplication> validApplications,
        Map<Integer, ScoredApplication> validAppsById,
        List<InvalidApplicationRecord> invalidApplications,
        List<CandidatePair> feasiblePairs,
        Map<Integer, Map<Integer, CandidatePair>> pairByAppAndRoom
) {
    public int totalAvailableSlots() {
        return rooms.stream().mapToInt(RoomData::availableSlots).sum();
    }
}
