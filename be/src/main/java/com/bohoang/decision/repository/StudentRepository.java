package com.bohoang.decision.repository;

import com.bohoang.decision.domain.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, String> {

    @Query("SELECT s FROM Student s LEFT JOIN FETCH s.academicRecord ORDER BY s.studentId")
    List<Student> findAllWithAcademicRecord();

    @Query("SELECT s FROM Student s LEFT JOIN FETCH s.academicRecord WHERE s.studentId = :studentId")
    Optional<Student> findByIdWithAcademicRecord(String studentId);
}
