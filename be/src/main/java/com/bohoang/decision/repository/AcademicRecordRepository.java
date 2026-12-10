package com.bohoang.decision.repository;

import com.bohoang.decision.domain.entity.AcademicRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicRecordRepository extends JpaRepository<AcademicRecord, String> {
}
