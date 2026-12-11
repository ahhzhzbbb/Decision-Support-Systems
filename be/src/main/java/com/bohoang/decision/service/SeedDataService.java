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
import com.bohoang.decision.repository.PlanRepository;
import com.bohoang.decision.repository.RegistrationPeriodRepository;
import com.bohoang.decision.repository.RoomRepository;
import com.bohoang.decision.repository.StudentRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Generates deterministic datasets strictly aligned with Section 1.1, 10.2, and 10.3.
 */
@Service
@RequiredArgsConstructor
public class SeedDataService {

    public static final long DEFAULT_SEED = 20260901L;

    private static final String[] LAST_NAMES = {
            "Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Huỳnh", "Phan", "Vũ", "Võ", "Đặng", "Bùi", "Đỗ", "Hồ", "Ngô", "Dương"
    };
    private static final String[] MALE_MIDDLE_FIRST = {
            "Văn An", "Minh Quân", "Hoàng Nam", "Đức Anh", "Quốc Bảo", "Thanh Tùng", "Hữu Phước",
            "Gia Huy", "Tuấn Kiệt", "Anh Dũng", "Quang Vinh", "Trung Hiếu", "Công Minh", "Nhật Minh"
    };
    private static final String[] FEMALE_MIDDLE_FIRST = {
            "Thị Mai", "Ngọc Anh", "Thu Trang", "Minh Thư", "Phương Linh", "Khánh Huyền", "Thanh Thảo",
            "Bích Ngọc", "Hoài An", "Lan Anh", "Quỳnh Như", "Tường Vy", "Hà Vy", "Bảo Ngọc"
    };
    private static final String[] MAJORS = {
            "Khoa học Máy tính", "Kỹ thuật Phần mềm", "Hệ thống Thông tin", "Kinh tế học",
            "Quản trị Kinh doanh", "Kế toán", "Kỹ thuật Điện tử", "Cơ khí Chế tạo", "Ngôn ngữ Anh", "Luật Kinh tế"
    };
    private static final String[] HOMETOWNS = {
            "Hà Nội", "Hải Phòng", "Nam Định", "Thái Bình", "Nghệ An", "Thanh Hóa", "Hà Tĩnh",
            "Quảng Bình", "Huế", "Đà Nẵng", "Quảng Nam", "Bình Định", "Đắk Lắk", "Lâm Đồng",
            "Cần Thơ", "Cà Mau", "Lào Cai", "Sơn La", "Hà Giang", "Bắc Giang"
    };

    private final AssignmentRepository assignmentRepository;
    private final PlanRepository planRepository;
    private final ApplicationRepository applicationRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final StudentRepository studentRepository;
    private final RoomRepository roomRepository;
    private final BuildingRepository buildingRepository;
    private final RegistrationPeriodRepository periodRepository;
    private final EntityManager entityManager;

    public record SeedSummary(
            String dataset,
            int periodId,
            String academicYear,
            int buildingCount,
            int roomCount,
            int designCapacity,
            int maintenanceSlots,
            int reservedSlots,
            int availableSlots,
            int validApplications,
            int invalidApplications,
            long seed
    ) {
    }

    @Transactional
    public void clearAllData() {
        assignmentRepository.deleteAllInBatch();
        planRepository.deleteAllInBatch();
        applicationRepository.deleteAllInBatch();
        academicRecordRepository.deleteAllInBatch();
        studentRepository.deleteAllInBatch();
        roomRepository.deleteAllInBatch();
        buildingRepository.deleteAllInBatch();
        periodRepository.deleteAllInBatch();
        entityManager.flush();
        entityManager.clear();
    }

    /**
     * Main Demo Dataset (Section 1.1 & 10.3):
     * - 5 buildings, 160 rooms (40x4, 80x6, 40x8 = 960 design capacity)
     * - 10 rooms of 6 slots in MAINTENANCE (60 slots)
     * - 100 reserved_slots across ACTIVE rooms
     * - Exactly 800 available slots
     * - 1,200 valid applications (500 freshman NEW, 300 continuing NEW, 350 RENEWAL, 50 TRANSFER) + 10 invalid apps
     */
    @Transactional
    public SeedSummary seedMain1200(long seed) {
        clearAllData();
        Random rng = new Random(seed);

        // 1. Period
        RegistrationPeriod period = periodRepository.save(RegistrationPeriod.builder()
                .academicYear("2026-2027")
                .semester(1)
                .registrationStart(LocalDate.of(2026, 8, 1))
                .registrationEnd(LocalDate.of(2026, 8, 25))
                .stayStart(LocalDate.of(2026, 9, 1))
                .stayEnd(LocalDate.of(2027, 6, 30))
                .build());

        // 2. 5 Buildings
        List<Building> buildings = buildingRepository.saveAll(List.of(
                Building.builder().buildingName("Tòa A1").distanceToCampus(bd(0.30)).hasElevator(true).build(),
                Building.builder().buildingName("Tòa A2").distanceToCampus(bd(0.65)).hasElevator(true).build(),
                Building.builder().buildingName("Tòa B1").distanceToCampus(bd(1.20)).hasElevator(false).build(),
                Building.builder().buildingName("Tòa B2").distanceToCampus(bd(1.85)).hasElevator(true).build(),
                Building.builder().buildingName("Tòa C1").distanceToCampus(bd(2.60)).hasElevator(false).build()
        ));

        // 3. 160 Rooms: 40x4, 80x6, 40x8 -> 32 rooms per building (8x4, 16x6, 8x8)
        // Gender split: 84 MALE rooms, 76 FEMALE rooms (slight supply/demand asymmetry)
        List<Room> roomsToSave = new ArrayList<>(160);
        int maleRoomCount = 0;
        int maintenanceRemaining = 10; // Exactly 10 rooms of capacity 6

        for (int bIdx = 0; bIdx < 5; bIdx++) {
            Building b = buildings.get(bIdx);
            int[] capacities = new int[32];
            for (int k = 0; k < 8; k++) capacities[k] = 4;
            for (int k = 8; k < 24; k++) capacities[k] = 6;
            for (int k = 24; k < 32; k++) capacities[k] = 8;

            for (int rIdx = 0; rIdx < 32; rIdx++) {
                int cap = capacities[rIdx];
                int floor = (rIdx / 8) + 1; // floors 1..4
                int roomSeq = (rIdx % 8) + 1;
                String roomNumber = String.format("%d%02d", floor, roomSeq);

                // Alternate male/female with slight male lean (17 male, 15 female per building for first 4, 16/16 last -> 84M/76F)
                Gender gender = (rIdx % 2 == 0 || (bIdx < 4 && rIdx == 31)) ? Gender.MALE : Gender.FEMALE;
                if (gender == Gender.MALE) maleRoomCount++;

                boolean hasAc = (cap == 4) ? (rng.nextDouble() < 0.85)
                        : (cap == 6 ? (rng.nextDouble() < 0.45) : (rng.nextDouble() < 0.10));

                double basePrice = switch (cap) {
                    case 4 -> hasAc ? 1_150_000 : 950_000;
                    case 6 -> hasAc ? 820_000 : 650_000;
                    default -> hasAc ? 580_000 : 450_000;
                };
                // Slight building location premium for A1/A2
                if (bIdx == 0) basePrice += 50_000;
                if (bIdx == 4) basePrice -= 30_000;

                boolean isAccessible = (floor == 1) || (Boolean.TRUE.equals(b.getHasElevator()) && floor == 2 && roomSeq <= 2);

                RoomStatus status = RoomStatus.ACTIVE;
                // Place 2 maintenance rooms (cap=6) per building -> total 10 maintenance rooms (60 slots)
                if (cap == 6 && maintenanceRemaining > 0 && (rIdx == 14 || rIdx == 15)) {
                    status = RoomStatus.MAINTENANCE;
                    maintenanceRemaining--;
                }

                roomsToSave.add(Room.builder()
                        .building(b)
                        .roomNumber(roomNumber)
                        .capacity(cap)
                        .reservedSlots(0)
                        .genderType(gender)
                        .monthlyPrice(bd(basePrice))
                        .floor(floor)
                        .hasAirConditioner(hasAc)
                        .isAccessible(isAccessible)
                        .status(status)
                        .build());
            }
        }

        // Distribute exactly 100 reserved_slots across ACTIVE rooms (1 or 2 slots per room, never exceeding capacity)
        List<Room> activeRooms = roomsToSave.stream()
                .filter(r -> r.getStatus() == RoomStatus.ACTIVE)
                .toList();
        int reservedRemaining = 100;
        int cursor = 0;
        while (reservedRemaining > 0) {
            Room r = activeRooms.get(cursor % activeRooms.size());
            if (r.getReservedSlots() < r.getCapacity() - 1) {
                r.setReservedSlots(r.getReservedSlots() + 1);
                reservedRemaining--;
            }
            cursor += 3; // spread across buildings & genders
        }

        List<Room> savedRooms = roomRepository.saveAll(roomsToSave);

        // Separate rooms by gender for assigning valid currentRoomId to RENEWAL/TRANSFER applications
        List<Room> maleRooms = savedRooms.stream().filter(r -> r.getGenderType() == Gender.MALE).toList();
        List<Room> femaleRooms = savedRooms.stream().filter(r -> r.getGenderType() == Gender.FEMALE).toList();
        Map<Integer, Integer> oldRoomOccupants = new HashMap<>();

        // 4. Generate 1,200 valid students + academic records + applications
        // Counts: 500 Freshman NEW, 300 Continuing NEW, 350 RENEWAL, 50 TRANSFER
        List<Student> students = new ArrayList<>(1210);
        List<AcademicRecord> records = new ArrayList<>(1210);
        List<Application> applications = new ArrayList<>(1210);

        for (int i = 1; i <= 1200; i++) {
            boolean isFreshman = (i <= 500);
            ApplicationType appType;
            if (i <= 800) {
                appType = ApplicationType.NEW;
            } else if (i <= 1150) {
                appType = ApplicationType.RENEWAL;
            } else {
                appType = ApplicationType.TRANSFER;
            }

            String sid = String.format("SV%05d", i);
            Gender gender = (rng.nextDouble() < 0.56) ? Gender.MALE : Gender.FEMALE;
            int enrollYear = isFreshman ? 2026 : (2023 + rng.nextInt(3));
            EconomicStatus econ = pickEconomicStatus(rng);
            boolean policyPriority = rng.nextDouble() < 0.10;
            boolean needsAccessible = rng.nextDouble() < 0.03;
            double distanceKm = pickDistanceKm(rng);

            Student student = Student.builder()
                    .studentId(sid)
                    .fullName(randomName(rng, gender))
                    .gender(gender)
                    .enrollmentYear(enrollYear)
                    .major(MAJORS[rng.nextInt(MAJORS.length)])
                    .hometown(HOMETOWNS[rng.nextInt(HOMETOWNS.length)])
                    .distanceKm(bd(distanceKm))
                    .economicStatus(econ)
                    .policyPriority(policyPriority)
                    .needsAccessibleRoom(needsAccessible)
                    .build();
            students.add(student);

            double admissionScore = round2(19.0 + rng.nextDouble() * 10.5);
            BigDecimal gpa = isFreshman ? null : bd(round2(1.80 + rng.nextDouble() * 2.15));
            BigDecimal cpa = isFreshman ? null : bd(round2(1.85 + rng.nextDouble() * 2.10));
            Integer conduct = isFreshman ? null : (65 + rng.nextInt(36));

            records.add(AcademicRecord.builder()
                    .student(student)
                    .admissionMethod("THPT_QG_30")
                    .admissionScore(bd(admissionScore))
                    .admissionMaxScore(bd(30.00))
                    .gpa(gpa)
                    .cpa(cpa)
                    .conductScore(conduct)
                    .build());

            Room currentRoom = null;
            boolean preferKeepRoom = false;
            if (appType == ApplicationType.RENEWAL || appType == ApplicationType.TRANSFER) {
                List<Room> pool = (gender == Gender.MALE) ? maleRooms : femaleRooms;
                currentRoom = pickOldRoomRespectingCapacity(pool, oldRoomOccupants, rng);
                preferKeepRoom = (appType == ApplicationType.RENEWAL)
                        ? (rng.nextDouble() < 0.72)
                        : (rng.nextDouble() < 0.40);
            }

            double maxBudget = pickBudget(rng, econ);
            Building prefBuilding = rng.nextDouble() < 0.65 ? buildings.get(rng.nextInt(buildings.size())) : null;
            Integer prefCapacity = pickPreferredCapacity(rng);
            boolean preferAc = rng.nextDouble() < 0.40;
            LocalDateTime submittedAt = LocalDateTime.of(2026, 8, 1 + rng.nextInt(24), 8 + rng.nextInt(12), rng.nextInt(60));

            applications.add(Application.builder()
                    .student(student)
                    .period(period)
                    .applicationType(appType)
                    .currentRoom(currentRoom)
                    .maxBudget(bd(maxBudget))
                    .preferredBuilding(prefBuilding)
                    .preferredCapacity(prefCapacity)
                    .preferAirConditioner(preferAc)
                    .preferKeepRoom(preferKeepRoom)
                    .submittedAt(submittedAt)
                    .isValid(true)
                    .build());
        }

        // 5. Add 10 invalid applications (for R1 demonstration & reporting)
        for (int k = 1; k <= 10; k++) {
            String sid = String.format("SVINV%02d", k);
            Gender gender = (k % 2 == 0) ? Gender.MALE : Gender.FEMALE;
            Student s = Student.builder()
                    .studentId(sid)
                    .fullName(randomName(rng, gender))
                    .gender(gender)
                    .enrollmentYear(2024)
                    .major(MAJORS[k % MAJORS.length])
                    .hometown(HOMETOWNS[k % HOMETOWNS.length])
                    .distanceKm(bd(150.0))
                    .economicStatus(EconomicStatus.NORMAL)
                    .policyPriority(false)
                    .needsAccessibleRoom(false)
                    .build();
            students.add(s);

            records.add(AcademicRecord.builder()
                    .student(s)
                    .admissionMethod("THPT_QG_30")
                    .admissionScore(bd(24.5))
                    .admissionMaxScore(bd(30.0))
                    .gpa(bd(2.8))
                    .cpa(bd(2.9))
                    .conductScore(75)
                    .build());

            applications.add(Application.builder()
                    .student(s)
                    .period(period)
                    .applicationType(ApplicationType.NEW)
                    .currentRoom(null)
                    .maxBudget(bd(800_000))
                    .preferAirConditioner(false)
                    .preferKeepRoom(false)
                    .submittedAt(LocalDateTime.of(2026, 8, 12, 10, 0))
                    .isValid(false)
                    .build());
        }

        studentRepository.saveAll(students);
        academicRecordRepository.saveAll(records);
        applicationRepository.saveAll(applications);

        int designCap = savedRooms.stream().mapToInt(Room::getCapacity).sum();
        int maintSlots = savedRooms.stream().filter(r -> r.getStatus() == RoomStatus.MAINTENANCE).mapToInt(Room::getCapacity).sum();
        int resSlots = savedRooms.stream().filter(r -> r.getStatus() == RoomStatus.ACTIVE).mapToInt(Room::getReservedSlots).sum();
        int availSlots = savedRooms.stream().mapToInt(Room::getAvailableSlots).sum();

        return new SeedSummary(
                "MAIN_1200",
                period.getPeriodId(),
                period.getAcademicYear(),
                buildings.size(),
                savedRooms.size(),
                designCap,
                maintSlots,
                resSlots,
                availSlots,
                1200,
                10,
                seed
        );
    }

    /**
     * Small Demo Dataset (Case B + D + F combined — 10 students, 4 rooms) for quick 5-minute live defense demo.
     */
    @Transactional
    public SeedSummary seedSmallDemo() {
        clearAllData();

        RegistrationPeriod period = periodRepository.save(RegistrationPeriod.builder()
                .academicYear("2026-2027")
                .semester(1)
                .registrationStart(LocalDate.of(2026, 8, 1))
                .registrationEnd(LocalDate.of(2026, 8, 25))
                .stayStart(LocalDate.of(2026, 9, 1))
                .stayEnd(LocalDate.of(2027, 6, 30))
                .build());

        Building b1 = buildingRepository.save(Building.builder()
                .buildingName("Tòa A1 (Demo)")
                .distanceToCampus(bd(0.4))
                .hasElevator(true)
                .build());

        Room mCheap = roomRepository.save(Room.builder()
                .building(b1).roomNumber("101").capacity(2).reservedSlots(0)
                .genderType(Gender.MALE).monthlyPrice(bd(500_000)).floor(1)
                .hasAirConditioner(false).isAccessible(true).status(RoomStatus.ACTIVE).build());
        Room mExp = roomRepository.save(Room.builder()
                .building(b1).roomNumber("201").capacity(2).reservedSlots(0)
                .genderType(Gender.MALE).monthlyPrice(bd(800_000)).floor(2)
                .hasAirConditioner(true).isAccessible(false).status(RoomStatus.ACTIVE).build());
        Room fRoom = roomRepository.save(Room.builder()
                .building(b1).roomNumber("102").capacity(4).reservedSlots(1)
                .genderType(Gender.FEMALE).monthlyPrice(bd(600_000)).floor(1)
                .hasAirConditioner(true).isAccessible(true).status(RoomStatus.ACTIVE).build());
        Room maintRoom = roomRepository.save(Room.builder()
                .building(b1).roomNumber("301").capacity(4).reservedSlots(0)
                .genderType(Gender.MALE).monthlyPrice(bd(500_000)).floor(3)
                .hasAirConditioner(false).isAccessible(false).status(RoomStatus.MAINTENANCE).build());

        // 6 Male students (competing for 4 male slots) + 2 Female students (for 3 female slots)
        createDemoStudent(period, "S1", "Nguyễn Minh Quân", Gender.MALE, 2026, 320, EconomicStatus.NORMAL, false, false,
                28.5, null, ApplicationType.NEW, null, 900_000, b1, 2, true, false);
        createDemoStudent(period, "S2", "Trần Quốc Bảo", Gender.MALE, 2024, 360, EconomicStatus.POOR, true, false,
                24.0, 2.9, ApplicationType.NEW, null, 500_000, b1, 2, false, false);
        createDemoStudent(period, "S3", "Lê Đức Anh", Gender.MALE, 2026, 400, EconomicStatus.NEAR_POOR, false, true,
                26.8, null, ApplicationType.NEW, null, 600_000, b1, 2, false, false);
        createDemoStudent(period, "S4", "Phạm Hoàng Nam", Gender.MALE, 2024, 120, EconomicStatus.NORMAL, false, false,
                27.0, 3.8, ApplicationType.NEW, null, 1_000_000, b1, 2, true, false);
        createDemoStudent(period, "S5", "Hoàng Văn An", Gender.MALE, 2024, 240, EconomicStatus.HARDSHIP, false, false,
                25.5, 3.4, ApplicationType.RENEWAL, mExp, 900_000, b1, 2, true, true);
        createDemoStudent(period, "S6", "Vũ Gia Huy", Gender.MALE, 2026, 80, EconomicStatus.NORMAL, false, false,
                26.5, null, ApplicationType.NEW, null, 850_000, b1, 2, true, false);
        createDemoStudent(period, "S7", "Nguyễn Ngọc Anh", Gender.FEMALE, 2026, 200, EconomicStatus.POOR, false, false,
                27.5, null, ApplicationType.NEW, null, 700_000, b1, 4, true, false);
        createDemoStudent(period, "S8", "Trần Thu Trang", Gender.FEMALE, 2024, 150, EconomicStatus.NORMAL, false, false,
                25.0, 3.3, ApplicationType.RENEWAL, fRoom, 750_000, b1, 4, true, true);

        return new SeedSummary(
                "SMALL_DEMO",
                period.getPeriodId(),
                period.getAcademicYear(),
                1,
                4,
                12,
                4,
                1,
                7,
                8,
                0,
                DEFAULT_SEED
        );
    }

    private void createDemoStudent(
            RegistrationPeriod period, String sid, String name, Gender gender, int enrollYear,
            double distanceKm, EconomicStatus econ, boolean policyPriority, boolean needsAccessible,
            double admissionScore, Double cpa, ApplicationType type, Room currentRoom,
            double maxBudget, Building prefBuilding, Integer prefCap, boolean preferAc, boolean preferKeep
    ) {
        Student s = studentRepository.save(Student.builder()
                .studentId(sid).fullName(name).gender(gender).enrollmentYear(enrollYear)
                .major("Khoa học Máy tính").hometown("Tỉnh demo").distanceKm(bd(distanceKm))
                .economicStatus(econ).policyPriority(policyPriority).needsAccessibleRoom(needsAccessible)
                .build());
        academicRecordRepository.save(AcademicRecord.builder()
                .student(s).admissionMethod("THPT_QG_30").admissionScore(bd(admissionScore))
                .admissionMaxScore(bd(30.0)).gpa(cpa != null ? bd(cpa) : null)
                .cpa(cpa != null ? bd(cpa) : null).conductScore(cpa != null ? 85 : null)
                .build());
        applicationRepository.save(Application.builder()
                .student(s).period(period).applicationType(type).currentRoom(currentRoom)
                .maxBudget(bd(maxBudget)).preferredBuilding(prefBuilding).preferredCapacity(prefCap)
                .preferAirConditioner(preferAc).preferKeepRoom(preferKeep)
                .submittedAt(LocalDateTime.of(2026, 8, 10, 9, 0)).isValid(true)
                .build());
    }

    private static Room pickOldRoomRespectingCapacity(List<Room> pool, Map<Integer, Integer> occupants, Random rng) {
        int start = rng.nextInt(pool.size());
        for (int offset = 0; offset < pool.size(); offset++) {
            Room candidate = pool.get((start + offset) % pool.size());
            int count = occupants.getOrDefault(candidate.getRoomId(), 0);
            if (count < candidate.getCapacity()) {
                occupants.put(candidate.getRoomId(), count + 1);
                return candidate;
            }
        }
        return pool.get(0);
    }

    private static EconomicStatus pickEconomicStatus(Random rng) {
        double p = rng.nextDouble();
        if (p < 0.12) return EconomicStatus.POOR;
        if (p < 0.27) return EconomicStatus.NEAR_POOR;
        if (p < 0.45) return EconomicStatus.HARDSHIP;
        return EconomicStatus.NORMAL;
    }

    private static double pickDistanceKm(Random rng) {
        double p = rng.nextDouble();
        if (p < 0.15) return round2(10 + rng.nextDouble() * 40);
        if (p < 0.55) return round2(50 + rng.nextDouble() * 200);
        if (p < 0.85) return round2(250 + rng.nextDouble() * 200);
        return round2(450 + rng.nextDouble() * 250);
    }

    private static double pickBudget(Random rng, EconomicStatus econ) {
        // ~2.5% have budget below cheapest room (420k) -> tests no-feasible-room waiting list
        if (rng.nextDouble() < 0.025) {
            return 380_000;
        }
        return switch (econ) {
            case POOR -> 500_000 + rng.nextInt(4) * 100_000;       // 500k..800k
            case NEAR_POOR -> 550_000 + rng.nextInt(5) * 100_000;  // 550k..950k
            case HARDSHIP -> 600_000 + rng.nextInt(6) * 100_000;   // 600k..1.1M
            case NORMAL -> 700_000 + rng.nextInt(8) * 100_000;     // 700k..1.4M
        };
    }

    private static Integer pickPreferredCapacity(Random rng) {
        double p = rng.nextDouble();
        if (p < 0.30) return null;
        if (p < 0.55) return 4;
        if (p < 0.85) return 6;
        return 8;
    }

    private static String randomName(Random rng, Gender gender) {
        String last = LAST_NAMES[rng.nextInt(LAST_NAMES.length)];
        String[] pool = (gender == Gender.MALE) ? MALE_MIDDLE_FIRST : FEMALE_MIDDLE_FIRST;
        return last + " " + pool[rng.nextInt(pool.length)];
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}
