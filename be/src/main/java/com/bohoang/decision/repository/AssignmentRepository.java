package com.bohoang.decision.repository;

import com.bohoang.decision.domain.entity.Assignment;
import com.bohoang.decision.domain.entity.AssignmentId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, AssignmentId> {

    @Query("""
            SELECT asg FROM Assignment asg
            JOIN FETCH asg.application a
            JOIN FETCH a.student s
            LEFT JOIN FETCH s.academicRecord ar
            LEFT JOIN FETCH a.currentRoom cr
            LEFT JOIN FETCH a.preferredBuilding pb
            LEFT JOIN FETCH asg.room r
            LEFT JOIN FETCH r.building rb
            WHERE asg.id.planId = :planId
            ORDER BY asg.id.applicationId
            """)
    List<Assignment> findAllByPlanIdWithDetails(Integer planId);

    @Query("""
            SELECT asg FROM Assignment asg
            JOIN FETCH asg.application a
            JOIN FETCH a.student s
            LEFT JOIN FETCH asg.room r
            LEFT JOIN FETCH r.building rb
            WHERE asg.id.planId IN :planIds
            ORDER BY asg.id.planId, asg.id.applicationId
            """)
    List<Assignment> findAllByPlanIdInWithDetails(List<Integer> planIds);

    void deleteByIdPlanId(Integer planId);

    @Query("SELECT COUNT(asg) FROM Assignment asg WHERE asg.room.roomId = :roomId AND asg.plan.status = com.bohoang.decision.domain.enums.PlanStatus.APPROVED")
    long countApprovedAssignmentsByRoomId(Integer roomId);

    @Query("SELECT COUNT(asg) FROM Assignment asg WHERE asg.room.building.buildingId = :buildingId AND asg.plan.status = com.bohoang.decision.domain.enums.PlanStatus.APPROVED")
    long countApprovedAssignmentsByBuildingId(Integer buildingId);

    @Query("SELECT COUNT(asg) FROM Assignment asg WHERE asg.application.student.studentId = :studentId AND asg.plan.status = com.bohoang.decision.domain.enums.PlanStatus.APPROVED")
    long countApprovedAssignmentsByStudentId(String studentId);

    @Query("SELECT COUNT(asg) FROM Assignment asg WHERE asg.application.applicationId = :applicationId AND asg.plan.status = com.bohoang.decision.domain.enums.PlanStatus.APPROVED")
    long countApprovedAssignmentsByApplicationId(Integer applicationId);
}
