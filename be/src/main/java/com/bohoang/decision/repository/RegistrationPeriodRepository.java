package com.bohoang.decision.repository;

import com.bohoang.decision.domain.entity.RegistrationPeriod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegistrationPeriodRepository extends JpaRepository<RegistrationPeriod, Integer> {

    Optional<RegistrationPeriod> findByAcademicYearAndSemester(String academicYear, Integer semester);

    List<RegistrationPeriod> findAllByOrderByPeriodIdDesc();
}
