package com.bohoang.decision.service;

import com.bohoang.decision.domain.entity.AcademicRecord;
import com.bohoang.decision.domain.entity.Application;
import com.bohoang.decision.domain.entity.Building;
import com.bohoang.decision.domain.entity.RegistrationPeriod;
import com.bohoang.decision.domain.entity.Room;
import com.bohoang.decision.domain.entity.Student;
import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.domain.enums.RoomStatus;
import com.bohoang.decision.repository.AcademicRecordRepository;
import com.bohoang.decision.repository.ApplicationRepository;
import com.bohoang.decision.repository.AssignmentRepository;
import com.bohoang.decision.repository.BuildingRepository;
import com.bohoang.decision.repository.RegistrationPeriodRepository;
import com.bohoang.decision.repository.RoomRepository;
import com.bohoang.decision.repository.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DataManagementService {

    private final BuildingRepository buildingRepository;
    private final RoomRepository roomRepository;
    private final StudentRepository studentRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final RegistrationPeriodRepository periodRepository;
    private final ApplicationRepository applicationRepository;
    private final AssignmentRepository assignmentRepository;

    // -------------------------------------------------------------------------
    // DTO Records
    // -------------------------------------------------------------------------
    public record BuildingDto(
            Integer buildingId,
            @NotBlank String buildingName,
            @NotNull @DecimalMin("0.0") BigDecimal distanceToCampus,
            @NotNull Boolean hasElevator
    ) {
        public static BuildingDto from(Building b) {
            return new BuildingDto(b.getBuildingId(), b.getBuildingName(), b.getDistanceToCampus(), b.getHasElevator());
        }
    }

    public record RoomDto(
            Integer roomId,
            @NotNull Integer buildingId,
            String buildingName,
            @NotBlank String roomNumber,
            @NotNull @Min(1) Integer capacity,
            @NotNull @Min(0) Integer reservedSlots,
            Integer availableSlots,
            @NotNull Gender genderType,
            @NotNull @DecimalMin("0.0") BigDecimal monthlyPrice,
            @NotNull @Min(1) Integer floor,
            @NotNull Boolean hasAirConditioner,
            @NotNull Boolean isAccessible,
            @NotNull RoomStatus status
    ) {
        public static RoomDto from(Room r) {
            return new RoomDto(
                    r.getRoomId(),
                    r.getBuilding().getBuildingId(),
                    r.getBuilding().getBuildingName(),
                    r.getRoomNumber(),
                    r.getCapacity(),
                    r.getReservedSlots(),
                    r.getAvailableSlots(),
                    r.getGenderType(),
                    r.getMonthlyPrice(),
                    r.getFloor(),
                    r.getHasAirConditioner(),
                    r.getIsAccessible(),
                    r.getStatus()
            );
        }
    }

    public record StudentDto(
            @NotBlank String studentId,
            @NotBlank String fullName,
            @NotNull Gender gender,
            @NotNull @Min(1990) Integer enrollmentYear,
            @NotBlank String major,
            @NotBlank String hometown,
            @NotNull @DecimalMin("0.0") BigDecimal distanceKm,
            @NotNull EconomicStatus economicStatus,
            @NotNull Boolean policyPriority,
            @NotNull Boolean needsAccessibleRoom,
            @NotBlank String admissionMethod,
            @NotNull @DecimalMin("0.0") BigDecimal admissionScore,
            @NotNull @DecimalMin("0.01") BigDecimal admissionMaxScore,
            @DecimalMin("0.0") @DecimalMax("4.0") BigDecimal gpa,
            @DecimalMin("0.0") @DecimalMax("4.0") BigDecimal cpa,
            Integer conductScore
    ) {
        public static StudentDto from(Student s) {
            AcademicRecord ar = s.getAcademicRecord();
            return new StudentDto(
                    s.getStudentId(), s.getFullName(), s.getGender(), s.getEnrollmentYear(),
                    s.getMajor(), s.getHometown(), s.getDistanceKm(), s.getEconomicStatus(),
                    s.getPolicyPriority(), s.getNeedsAccessibleRoom(),
                    ar != null ? ar.getAdmissionMethod() : null,
                    ar != null ? ar.getAdmissionScore() : null,
                    ar != null ? ar.getAdmissionMaxScore() : null,
                    ar != null ? ar.getGpa() : null,
                    ar != null ? ar.getCpa() : null,
                    ar != null ? ar.getConductScore() : null
            );
        }
    }

    public record PeriodDto(
            Integer periodId,
            @NotBlank String academicYear,
            @NotNull @Min(1) Integer semester,
            @NotNull LocalDate registrationStart,
            @NotNull LocalDate registrationEnd,
            @NotNull LocalDate stayStart,
            @NotNull LocalDate stayEnd
    ) {
        public static PeriodDto from(RegistrationPeriod p) {
            return new PeriodDto(
                    p.getPeriodId(), p.getAcademicYear(), p.getSemester(),
                    p.getRegistrationStart(), p.getRegistrationEnd(), p.getStayStart(), p.getStayEnd()
            );
        }
    }

    public record ApplicationDto(
            Integer applicationId,
            @NotBlank String studentId,
            String fullName,
            Gender gender,
            Integer enrollmentYear,
            Boolean freshman,
            EconomicStatus economicStatus,
            Boolean policyPriority,
            Boolean needsAccessibleRoom,
            BigDecimal distanceKm,
            BigDecimal admissionScore,
            BigDecimal cpa,
            @NotNull Integer periodId,
            @NotNull ApplicationType applicationType,
            Integer currentRoomId,
            String currentRoomLabel,
            @NotNull @DecimalMin("0.01") BigDecimal maxBudget,
            Integer preferredBuildingId,
            String preferredBuildingName,
            Integer preferredCapacity,
            @NotNull Boolean preferAirConditioner,
            @NotNull Boolean preferKeepRoom,
            LocalDateTime submittedAt,
            @NotNull Boolean isValid
    ) {
        public static ApplicationDto from(Application a) {
            Student s = a.getStudent();
            AcademicRecord ar = s.getAcademicRecord();
            Room cur = a.getCurrentRoom();
            Building prefB = a.getPreferredBuilding();
            return new ApplicationDto(
                    a.getApplicationId(),
                    s.getStudentId(),
                    s.getFullName(),
                    s.getGender(),
                    s.getEnrollmentYear(),
                    s.getEnrollmentYear().equals(a.getPeriod().getAcademicStartYear()),
                    s.getEconomicStatus(),
                    s.getPolicyPriority(),
                    s.getNeedsAccessibleRoom(),
                    s.getDistanceKm(),
                    ar != null ? ar.getAdmissionScore() : null,
                    ar != null ? ar.getCpa() : null,
                    a.getPeriod().getPeriodId(),
                    a.getApplicationType(),
                    cur != null ? cur.getRoomId() : null,
                    cur != null ? (cur.getBuilding().getBuildingName() + " - " + cur.getRoomNumber()) : null,
                    a.getMaxBudget(),
                    prefB != null ? prefB.getBuildingId() : null,
                    prefB != null ? prefB.getBuildingName() : null,
                    a.getPreferredCapacity(),
                    a.getPreferAirConditioner(),
                    a.getPreferKeepRoom(),
                    a.getSubmittedAt(),
                    a.getIsValid()
            );
        }
    }

    // -------------------------------------------------------------------------
    // Periods
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<PeriodDto> listPeriods() {
        return periodRepository.findAllByOrderByPeriodIdDesc().stream().map(PeriodDto::from).toList();
    }

    @Transactional
    public PeriodDto createPeriod(PeriodDto dto) {
        if (dto.registrationStart().isAfter(dto.registrationEnd())
                || !dto.registrationEnd().isBefore(dto.stayStart())
                || !dto.stayStart().isBefore(dto.stayEnd())) {
            throw new IllegalArgumentException("Yêu cầu registrationStart <= registrationEnd < stayStart < stayEnd.");
        }
        RegistrationPeriod saved = periodRepository.save(RegistrationPeriod.builder()
                .academicYear(dto.academicYear().trim())
                .semester(dto.semester())
                .registrationStart(dto.registrationStart())
                .registrationEnd(dto.registrationEnd())
                .stayStart(dto.stayStart())
                .stayEnd(dto.stayEnd())
                .build());
        return PeriodDto.from(saved);
    }

    // -------------------------------------------------------------------------
    // Buildings
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<BuildingDto> listBuildings() {
        return buildingRepository.findAll().stream().map(BuildingDto::from).toList();
    }

    @Transactional
    public BuildingDto createBuilding(BuildingDto dto) {
        Building saved = buildingRepository.save(Building.builder()
                .buildingName(dto.buildingName().trim())
                .distanceToCampus(dto.distanceToCampus())
                .hasElevator(dto.hasElevator())
                .build());
        return BuildingDto.from(saved);
    }

    @Transactional
    public BuildingDto updateBuilding(int buildingId, BuildingDto dto) {
        Building building = buildingRepository.findById(buildingId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy tòa nhà buildingId=" + buildingId));
        building.setBuildingName(dto.buildingName().trim());
        building.setDistanceToCampus(dto.distanceToCampus());
        building.setHasElevator(dto.hasElevator());
        return BuildingDto.from(buildingRepository.save(building));
    }

    @Transactional
    public void deleteBuilding(int buildingId) {
        Building building = buildingRepository.findById(buildingId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy tòa nhà buildingId=" + buildingId));
        long approvedRefs = assignmentRepository.countApprovedAssignmentsByBuildingId(buildingId);
        if (approvedRefs > 0) {
            throw new IllegalStateException(
                    "Không thể xóa tòa nhà vì đang có " + approvedRefs + " sinh viên được phân bổ trong phương án đã phê duyệt.");
        }
        long currentRoomRefs = applicationRepository.countByCurrentRoomBuildingBuildingId(buildingId);
        if (currentRoomRefs > 0) {
            throw new IllegalStateException(
                    "Không thể xóa tòa nhà vì có " + currentRoomRefs + " hồ sơ gia hạn/chuyển phòng đang trỏ tới phòng cũ thuộc tòa nhà này.");
        }
        buildingRepository.delete(building);
    }

    // -------------------------------------------------------------------------
    // Rooms
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<RoomDto> listRooms(Integer buildingId, Gender genderType, RoomStatus status,
                                   Boolean isAccessible, BigDecimal maxPrice) {
        return roomRepository.findAllWithBuilding().stream()
                .filter(r -> buildingId == null || r.getBuilding().getBuildingId().equals(buildingId))
                .filter(r -> genderType == null || r.getGenderType() == genderType)
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> isAccessible == null || Boolean.TRUE.equals(r.getIsAccessible()) == isAccessible)
                .filter(r -> maxPrice == null || r.getMonthlyPrice().compareTo(maxPrice) <= 0)
                .map(RoomDto::from)
                .toList();
    }

    @Transactional
    public RoomDto createRoom(RoomDto dto) {
        if (dto.reservedSlots() > dto.capacity()) {
            throw new IllegalArgumentException("reservedSlots không được vượt quá capacity.");
        }
        Building building = buildingRepository.findById(dto.buildingId())
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy tòa nhà buildingId=" + dto.buildingId()));
        Room saved = roomRepository.save(Room.builder()
                .building(building)
                .roomNumber(dto.roomNumber().trim())
                .capacity(dto.capacity())
                .reservedSlots(dto.reservedSlots())
                .genderType(dto.genderType())
                .monthlyPrice(dto.monthlyPrice())
                .floor(dto.floor())
                .hasAirConditioner(dto.hasAirConditioner())
                .isAccessible(dto.isAccessible())
                .status(dto.status())
                .build());
        return RoomDto.from(saved);
    }

    @Transactional
    public RoomDto updateRoom(int roomId, RoomDto dto) {
        if (dto.reservedSlots() > dto.capacity()) {
            throw new IllegalArgumentException("reservedSlots không được vượt quá capacity.");
        }
        Room room = roomRepository.findByIdWithBuilding(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phòng roomId=" + roomId));
        if (!room.getBuilding().getBuildingId().equals(dto.buildingId())) {
            Building b = buildingRepository.findById(dto.buildingId())
                    .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy tòa nhà buildingId=" + dto.buildingId()));
            room.setBuilding(b);
        }
        room.setRoomNumber(dto.roomNumber().trim());
        room.setCapacity(dto.capacity());
        room.setReservedSlots(dto.reservedSlots());
        room.setGenderType(dto.genderType());
        room.setMonthlyPrice(dto.monthlyPrice());
        room.setFloor(dto.floor());
        room.setHasAirConditioner(dto.hasAirConditioner());
        room.setIsAccessible(dto.isAccessible());
        room.setStatus(dto.status());
        return RoomDto.from(roomRepository.save(room));
    }

    @Transactional
    public void deleteRoom(int roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phòng roomId=" + roomId));
        long approvedRefs = assignmentRepository.countApprovedAssignmentsByRoomId(roomId);
        if (approvedRefs > 0) {
            throw new IllegalStateException(
                    "Không thể xóa phòng vì đang có " + approvedRefs + " sinh viên được phân bổ trong phương án đã phê duyệt.");
        }
        long currentRoomRefs = applicationRepository.countByCurrentRoomRoomId(roomId);
        if (currentRoomRefs > 0) {
            throw new IllegalStateException(
                    "Không thể xóa phòng vì đang là phòng cũ của " + currentRoomRefs + " hồ sơ gia hạn/chuyển phòng. Hãy sửa hoặc xóa các hồ sơ liên quan trước.");
        }
        roomRepository.delete(room);
    }

    // -------------------------------------------------------------------------
    // Students + AcademicRecord
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<StudentDto> listStudents(Gender gender, EconomicStatus economicStatus,
                                         Boolean needsAccessible, String search) {
        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        return studentRepository.findAllWithAcademicRecord().stream()
                .filter(s -> gender == null || s.getGender() == gender)
                .filter(s -> economicStatus == null || s.getEconomicStatus() == economicStatus)
                .filter(s -> needsAccessible == null || Boolean.TRUE.equals(s.getNeedsAccessibleRoom()) == needsAccessible)
                .filter(s -> q.isEmpty()
                        || s.getStudentId().toLowerCase(Locale.ROOT).contains(q)
                        || s.getFullName().toLowerCase(Locale.ROOT).contains(q)
                        || s.getMajor().toLowerCase(Locale.ROOT).contains(q))
                .map(StudentDto::from)
                .toList();
    }

    @Transactional
    public StudentDto upsertStudent(StudentDto dto) {
        if (dto.admissionScore().compareTo(dto.admissionMaxScore()) > 0) {
            throw new IllegalArgumentException("admissionScore không được lớn hơn admissionMaxScore.");
        }
        Student student = studentRepository.findByIdWithAcademicRecord(dto.studentId().trim())
                .orElseGet(() -> Student.builder().studentId(dto.studentId().trim()).build());
        student.setFullName(dto.fullName().trim());
        student.setGender(dto.gender());
        student.setEnrollmentYear(dto.enrollmentYear());
        student.setMajor(dto.major().trim());
        student.setHometown(dto.hometown().trim());
        student.setDistanceKm(dto.distanceKm());
        student.setEconomicStatus(dto.economicStatus());
        student.setPolicyPriority(dto.policyPriority());
        student.setNeedsAccessibleRoom(dto.needsAccessibleRoom());

        Student savedStudent = studentRepository.save(student);

        AcademicRecord record = academicRecordRepository.findById(savedStudent.getStudentId())
                .orElseGet(() -> AcademicRecord.builder().student(savedStudent).build());
        record.setAdmissionMethod(dto.admissionMethod().trim());
        record.setAdmissionScore(dto.admissionScore());
        record.setAdmissionMaxScore(dto.admissionMaxScore());
        record.setGpa(dto.gpa());
        record.setCpa(dto.cpa());
        record.setConductScore(dto.conductScore());
        academicRecordRepository.save(record);

        savedStudent.setAcademicRecord(record);
        return StudentDto.from(savedStudent);
    }

    @Transactional
    public void deleteStudent(String studentId) {
        String id = studentId.trim();
        Student student = studentRepository.findByIdWithAcademicRecord(id)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy sinh viên studentId=" + id));
        long approvedRefs = assignmentRepository.countApprovedAssignmentsByStudentId(id);
        if (approvedRefs > 0) {
            throw new IllegalStateException(
                    "Không thể xóa sinh viên vì hồ sơ của sinh viên này nằm trong phương án đã phê duyệt.");
        }
        if (student.getAcademicRecord() != null) {
            AcademicRecord record = student.getAcademicRecord();
            student.setAcademicRecord(null);
            academicRecordRepository.delete(record);
            academicRecordRepository.flush();
        }
        studentRepository.delete(student);
    }

    // -------------------------------------------------------------------------
    // Applications
    // -------------------------------------------------------------------------
    @Transactional(readOnly = true)
    public List<ApplicationDto> listApplications(int periodId, ApplicationType type, Gender gender,
                                                 EconomicStatus economicStatus, Boolean isValid, String search) {
        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        return applicationRepository.findAllByPeriodIdWithDetails(periodId).stream()
                .filter(a -> type == null || a.getApplicationType() == type)
                .filter(a -> gender == null || a.getStudent().getGender() == gender)
                .filter(a -> economicStatus == null || a.getStudent().getEconomicStatus() == economicStatus)
                .filter(a -> isValid == null || Boolean.TRUE.equals(a.getIsValid()) == isValid)
                .filter(a -> q.isEmpty()
                        || a.getStudent().getStudentId().toLowerCase(Locale.ROOT).contains(q)
                        || a.getStudent().getFullName().toLowerCase(Locale.ROOT).contains(q))
                .map(ApplicationDto::from)
                .toList();
    }

    @Transactional
    public ApplicationDto createApplication(int periodId, ApplicationDto dto) {
        RegistrationPeriod period = periodRepository.findById(periodId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đợt đăng ký periodId=" + periodId));
        Student student = studentRepository.findByIdWithAcademicRecord(dto.studentId().trim())
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy sinh viên studentId=" + dto.studentId()));

        Room currentRoom = dto.currentRoomId() != null
                ? roomRepository.findByIdWithBuilding(dto.currentRoomId())
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phòng cũ roomId=" + dto.currentRoomId()))
                : null;
        Building prefBuilding = dto.preferredBuildingId() != null
                ? buildingRepository.findById(dto.preferredBuildingId())
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy tòa nhà buildingId=" + dto.preferredBuildingId()))
                : null;

        validateApplicationRule(dto.applicationType(), currentRoom, dto.preferKeepRoom(), dto.isValid());

        Application saved = applicationRepository.save(Application.builder()
                .student(student)
                .period(period)
                .applicationType(dto.applicationType())
                .currentRoom(currentRoom)
                .maxBudget(dto.maxBudget())
                .preferredBuilding(prefBuilding)
                .preferredCapacity(dto.preferredCapacity())
                .preferAirConditioner(dto.preferAirConditioner())
                .preferKeepRoom(dto.preferKeepRoom())
                .submittedAt(dto.submittedAt() != null ? dto.submittedAt() : LocalDateTime.now())
                .isValid(dto.isValid())
                .build());
        return ApplicationDto.from(saved);
    }

    @Transactional
    public ApplicationDto updateApplication(int applicationId, ApplicationDto dto) {
        Application app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy hồ sơ applicationId=" + applicationId));

        Room currentRoom = dto.currentRoomId() != null
                ? roomRepository.findByIdWithBuilding(dto.currentRoomId())
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy phòng cũ roomId=" + dto.currentRoomId()))
                : null;
        Building prefBuilding = dto.preferredBuildingId() != null
                ? buildingRepository.findById(dto.preferredBuildingId())
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy tòa nhà buildingId=" + dto.preferredBuildingId()))
                : null;

        validateApplicationRule(dto.applicationType(), currentRoom, dto.preferKeepRoom(), dto.isValid());

        app.setApplicationType(dto.applicationType());
        app.setCurrentRoom(currentRoom);
        app.setMaxBudget(dto.maxBudget());
        app.setPreferredBuilding(prefBuilding);
        app.setPreferredCapacity(dto.preferredCapacity());
        app.setPreferAirConditioner(dto.preferAirConditioner());
        app.setPreferKeepRoom(dto.preferKeepRoom());
        if (dto.submittedAt() != null) {
            app.setSubmittedAt(dto.submittedAt());
        }
        app.setIsValid(dto.isValid());

        return ApplicationDto.from(applicationRepository.save(app));
    }

    @Transactional
    public void deleteApplication(int applicationId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy hồ sơ applicationId=" + applicationId));
        long approvedRefs = assignmentRepository.countApprovedAssignmentsByApplicationId(applicationId);
        if (approvedRefs > 0) {
            throw new IllegalStateException(
                    "Không thể xóa hồ sơ vì hồ sơ này đang thuộc phương án đã phê duyệt.");
        }
        applicationRepository.delete(app);
    }

    private static void validateApplicationRule(ApplicationType type, Room currentRoom,
                                                boolean preferKeepRoom, boolean isValid) {
        if (!isValid) return;
        if (type == ApplicationType.NEW) {
            if (currentRoom != null || preferKeepRoom) {
                throw new IllegalArgumentException("Hồ sơ hợp lệ loại NEW phải có currentRoomId = null và preferKeepRoom = false.");
            }
        } else if (currentRoom == null) {
            throw new IllegalArgumentException("Hồ sơ hợp lệ loại RENEWAL/TRANSFER phải có currentRoomId.");
        }
    }
}
