package com.bohoang.decision.engine.model;

import com.bohoang.decision.domain.entity.Room;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.domain.enums.RoomStatus;

public record RoomData(
        int roomId,
        int buildingId,
        String buildingName,
        double distanceToCampus,
        boolean hasElevator,
        String roomNumber,
        int capacity,
        int reservedSlots,
        Gender genderType,
        double monthlyPrice,
        int floor,
        boolean hasAirConditioner,
        boolean isAccessible,
        RoomStatus status
) {
    public int availableSlots() {
        if (status != RoomStatus.ACTIVE) {
            return 0;
        }
        return Math.max(0, capacity - reservedSlots);
    }

    public static RoomData fromEntity(Room room) {
        return new RoomData(
                room.getRoomId(),
                room.getBuilding().getBuildingId(),
                room.getBuilding().getBuildingName(),
                room.getBuilding().getDistanceToCampus().doubleValue(),
                Boolean.TRUE.equals(room.getBuilding().getHasElevator()),
                room.getRoomNumber(),
                room.getCapacity(),
                room.getReservedSlots(),
                room.getGenderType(),
                room.getMonthlyPrice().doubleValue(),
                room.getFloor(),
                Boolean.TRUE.equals(room.getHasAirConditioner()),
                Boolean.TRUE.equals(room.getIsAccessible()),
                room.getStatus()
        );
    }
}
