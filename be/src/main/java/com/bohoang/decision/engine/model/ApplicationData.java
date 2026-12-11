package com.bohoang.decision.engine.model;

import com.bohoang.decision.domain.entity.AcademicRecord;
import com.bohoang.decision.domain.entity.Application;
import com.bohoang.decision.domain.entity.RegistrationPeriod;
import com.bohoang.decision.domain.entity.Room;
import com.bohoang.decision.domain.entity.Student;
import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.Gender;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ApplicationData(
        int applicationId,
        String studentId,
        String fullName,
        Gender gender,
        int enrollmentYear,
        String major,
        String hometown,
        double distanceKm,
        EconomicStatus economicStatus,
        boolean policyPriority,
        boolean needsAccessibleRoom,
        boolean hasAcademicRecord,
        String admissionMethod,
        Double admissionScore,
        Double admissionMaxScore,
        Double gpa,
        Double cpa,
        Integer conductScore,
        int periodId,
        int academicStartYear,
        LocalDate registrationStart,
        LocalDate registrationEnd,
        ApplicationType applicationType,
        Integer currentRoomId,
        Gender currentRoomGender,
        double maxBudget,
        Integer preferredBuildingId,
        Integer preferredCapacity,
        boolean preferAirConditioner,
        boolean preferKeepRoom,
        LocalDateTime submittedAt,
        boolean isValid
) {
    public boolean isFreshman() {
        return enrollmentYear == academicStartYear;
    }

    public boolean isHardshipGroup() {
        return economicStatus != null && economicStatus != EconomicStatus.NORMAL;
    }

    public static ApplicationData fromEntity(Application app) {
        Student s = app.getStudent();
        AcademicRecord ar = s.getAcademicRecord();
        RegistrationPeriod p = app.getPeriod();
        Room cur = app.getCurrentRoom();

        return new ApplicationData(
                app.getApplicationId(),
                s.getStudentId(),
                s.getFullName(),
                s.getGender(),
                s.getEnrollmentYear(),
                s.getMajor(),
                s.getHometown(),
                s.getDistanceKm().doubleValue(),
                s.getEconomicStatus(),
                Boolean.TRUE.equals(s.getPolicyPriority()),
                Boolean.TRUE.equals(s.getNeedsAccessibleRoom()),
                ar != null,
                ar != null ? ar.getAdmissionMethod() : null,
                ar != null && ar.getAdmissionScore() != null ? ar.getAdmissionScore().doubleValue() : null,
                ar != null && ar.getAdmissionMaxScore() != null ? ar.getAdmissionMaxScore().doubleValue() : null,
                ar != null && ar.getGpa() != null ? ar.getGpa().doubleValue() : null,
                ar != null && ar.getCpa() != null ? ar.getCpa().doubleValue() : null,
                ar != null ? ar.getConductScore() : null,
                p.getPeriodId(),
                p.getAcademicStartYear(),
                p.getRegistrationStart(),
                p.getRegistrationEnd(),
                app.getApplicationType(),
                cur != null ? cur.getRoomId() : null,
                cur != null ? cur.getGenderType() : null,
                app.getMaxBudget().doubleValue(),
                app.getPreferredBuilding() != null ? app.getPreferredBuilding().getBuildingId() : null,
                app.getPreferredCapacity(),
                Boolean.TRUE.equals(app.getPreferAirConditioner()),
                Boolean.TRUE.equals(app.getPreferKeepRoom()),
                app.getSubmittedAt(),
                Boolean.TRUE.equals(app.getIsValid())
        );
    }
}
