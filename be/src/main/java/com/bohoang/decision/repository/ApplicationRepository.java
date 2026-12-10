package com.bohoang.decision.repository;

import com.bohoang.decision.domain.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Integer> {

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.student s
            LEFT JOIN FETCH s.academicRecord ar
            JOIN FETCH a.period p
            LEFT JOIN FETCH a.currentRoom cr
            LEFT JOIN FETCH cr.building crb
            LEFT JOIN FETCH a.preferredBuilding pb
            WHERE a.period.periodId = :periodId
            ORDER BY a.applicationId
            """)
    List<Application> findAllByPeriodIdWithDetails(Integer periodId);

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.student s
            LEFT JOIN FETCH s.academicRecord ar
            JOIN FETCH a.period p
            LEFT JOIN FETCH a.currentRoom cr
            LEFT JOIN FETCH cr.building crb
            LEFT JOIN FETCH a.preferredBuilding pb
            WHERE a.applicationId = :applicationId
            """)
    Optional<Application> findByIdWithDetails(Integer applicationId);

    Optional<Application> findByStudentStudentIdAndPeriodPeriodId(String studentId, Integer periodId);

    long countByPeriodPeriodId(Integer periodId);

    long countByCurrentRoomRoomId(Integer roomId);

    long countByCurrentRoomBuildingBuildingId(Integer buildingId);
}
