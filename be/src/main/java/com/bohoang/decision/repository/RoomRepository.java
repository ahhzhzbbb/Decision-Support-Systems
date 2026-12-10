package com.bohoang.decision.repository;

import com.bohoang.decision.domain.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Integer> {

    @Query("SELECT r FROM Room r JOIN FETCH r.building ORDER BY r.building.buildingId, r.roomNumber")
    List<Room> findAllWithBuilding();

    @Query("SELECT r FROM Room r JOIN FETCH r.building WHERE r.roomId = :roomId")
    Optional<Room> findByIdWithBuilding(Integer roomId);
}
