package com.bohoang.decision.engine.model;

import com.bohoang.decision.domain.enums.RoomStatus;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In-memory simulation overrides for What-if analysis (Section 7.4).
 * Never mutates persisted database entities.
 */
public record WhatIfOverride(
        Double priceMultiplier,
        Set<Integer> additionalMaintenanceRoomIds,
        Map<Integer, Integer> additionalReservedSlotsByRoom,
        List<RoomOverride> roomOverrides
) {
    public record RoomOverride(
            int roomId,
            RoomStatus status,
            Integer reservedSlots,
            Double monthlyPrice
    ) {
    }

    public static WhatIfOverride none() {
        return new WhatIfOverride(null, Set.of(), Map.of(), List.of());
    }
}
