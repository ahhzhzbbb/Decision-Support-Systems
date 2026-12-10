package com.bohoang.decision.engine;

import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.InvalidApplicationRecord;
import com.bohoang.decision.engine.model.RoomData;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validates applications against hard constraints R1, R8 (structural), and R9 before solving.
 */
@Service
public class ValidationService {

    public record ValidationOutput(
            List<ApplicationData> validApplications,
            List<InvalidApplicationRecord> invalidApplications
    ) {
    }

    public ValidationOutput validateApplications(
            List<ApplicationData> applications,
            Map<Integer, RoomData> roomsById
    ) {
        List<ApplicationData> valid = new ArrayList<>();
        List<InvalidApplicationRecord> invalid = new ArrayList<>();
        Set<String> seenStudents = new HashSet<>();

        for (ApplicationData app : applications) {
            List<String> reasons = new ArrayList<>();

            if (!app.isValid()) {
                reasons.add("Hồ sơ được đánh dấu không hợp lệ (is_valid = false)");
            }
            if (!seenStudents.add(app.studentId())) {
                reasons.add("Trùng hồ sơ của cùng một sinh viên trong cùng đợt đăng ký");
            }
            if (app.gender() == null) {
                reasons.add("Thiếu thông tin giới tính phân phòng");
            }
            if (app.distanceKm() < 0) {
                reasons.add("Khoảng cách đến trường âm");
            }
            if (app.enrollmentYear() > app.academicStartYear()) {
                reasons.add("Năm nhập học lớn hơn năm học đang xét");
            }
            if (app.maxBudget() <= 0) {
                reasons.add("Ngân sách tối đa phải lớn hơn 0");
            }
            if (app.submittedAt() == null) {
                reasons.add("Thiếu thời điểm nộp hồ sơ");
            } else {
                LocalDate submittedDate = app.submittedAt().toLocalDate();
                if (submittedDate.isBefore(app.registrationStart()) || submittedDate.isAfter(app.registrationEnd())) {
                    reasons.add("Thời điểm nộp nằm ngoài thời hạn đợt đăng ký");
                }
            }

            if (!app.hasAcademicRecord()) {
                reasons.add("Thiếu bản ghi kết quả học tập (ACADEMIC_RECORD)");
            } else if (app.isFreshman()) {
                if (app.admissionScore() == null || app.admissionMaxScore() == null
                        || app.admissionMaxScore() <= 0
                        || app.admissionScore() < 0
                        || app.admissionScore() > app.admissionMaxScore()) {
                    reasons.add("Tân sinh viên thiếu hoặc sai dữ liệu điểm xét tuyển đầu vào");
                }
            } else {
                if (app.cpa() == null || app.cpa() < 0.0 || app.cpa() > 4.0) {
                    reasons.add("Sinh viên đang học thiếu hoặc sai dữ liệu CPA");
                }
            }

            if (app.applicationType() == ApplicationType.NEW) {
                if (app.currentRoomId() != null) {
                    reasons.add("Hồ sơ đăng ký mới (NEW) không được có phòng hiện tại");
                }
                if (app.preferKeepRoom()) {
                    reasons.add("Hồ sơ đăng ký mới (NEW) phải có prefer_keep_room = false");
                }
            } else if (app.applicationType() == ApplicationType.RENEWAL
                    || app.applicationType() == ApplicationType.TRANSFER) {
                if (app.currentRoomId() == null) {
                    reasons.add("Hồ sơ gia hạn/chuyển phòng phải có phòng cũ (current_room_id)");
                } else {
                    RoomData oldRoom = roomsById.get(app.currentRoomId());
                    if (oldRoom == null) {
                        reasons.add("Phòng cũ không tồn tại trong hệ thống");
                    } else if (app.gender() != null && oldRoom.genderType() != app.gender()) {
                        reasons.add("Phòng cũ không khớp phân loại giới tính của sinh viên");
                    }
                }
            }

            if (reasons.isEmpty()) {
                valid.add(app);
            } else {
                invalid.add(new InvalidApplicationRecord(
                        app.applicationId(),
                        app.studentId(),
                        app.fullName(),
                        List.copyOf(reasons)
                ));
            }
        }

        return new ValidationOutput(List.copyOf(valid), List.copyOf(invalid));
    }
}
