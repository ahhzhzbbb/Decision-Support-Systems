package com.bohoang.decision.service;

import com.bohoang.decision.domain.entity.Plan;
import com.bohoang.decision.domain.entity.RegistrationPeriod;
import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.domain.enums.PlanStatus;
import com.bohoang.decision.domain.enums.RoomStatus;
import com.bohoang.decision.engine.model.InvalidApplicationRecord;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import com.bohoang.decision.repository.PlanRepository;
import com.bohoang.decision.repository.RegistrationPeriodRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PeriodOverviewService {

    private final RegistrationPeriodRepository periodRepository;
    private final PlanRepository planRepository;
    private final ProblemLoaderService problemLoaderService;

    public record PeriodOverviewResponse(
            int periodId,
            String academicYear,
            int semester,
            LocalDate registrationStart,
            LocalDate registrationEnd,
            LocalDate stayStart,
            LocalDate stayEnd,
            RoomSupplySummary roomSupply,
            ApplicationDemandSummary applicationDemand,
            int overallDeficit,
            int maleDeficit,
            int femaleDeficit,
            int feasiblePairCount,
            int savedPlanCount,
            Integer approvedPlanId,
            String approvedPlanName,
            List<InvalidApplicationRecord> invalidApplications
    ) {
    }

    public record RoomSupplySummary(
            int totalBuildings,
            int totalRooms,
            int activeRooms,
            int maintenanceRooms,
            int designCapacity,
            int maintenanceSlots,
            int reservedSlots,
            int availableSlots,
            int maleAvailableSlots,
            int femaleAvailableSlots,
            int accessibleActiveRooms,
            int accessibleAvailableSlots
    ) {
    }

    public record ApplicationDemandSummary(
            int totalApplications,
            int validApplications,
            int invalidApplications,
            int freshmanNewCount,
            int continuingNewCount,
            int renewalCount,
            int transferCount,
            int maleValidCount,
            int femaleValidCount,
            int hardshipValidCount,
            int policyPriorityCount,
            int needsAccessibleCount,
            int noFeasibleRoomCount
    ) {
    }

    @Transactional(readOnly = true)
    public PeriodOverviewResponse getOverview(int periodId) {
        RegistrationPeriod period = periodRepository.findById(periodId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đợt đăng ký periodId=" + periodId));

        ProblemInstance problem = problemLoaderService.loadProblemInstance(periodId, null);

        List<RoomData> rooms = problem.rooms();
        int totalBuildings = (int) rooms.stream().map(RoomData::buildingId).distinct().count();
        int activeRooms = (int) rooms.stream().filter(r -> r.status() == RoomStatus.ACTIVE).count();
        int maintenanceRooms = rooms.size() - activeRooms;
        int designCapacity = rooms.stream().mapToInt(RoomData::capacity).sum();
        int maintenanceSlots = rooms.stream().filter(r -> r.status() == RoomStatus.MAINTENANCE).mapToInt(RoomData::capacity).sum();
        int reservedSlots = rooms.stream().filter(r -> r.status() == RoomStatus.ACTIVE).mapToInt(RoomData::reservedSlots).sum();
        int availableSlots = rooms.stream().mapToInt(RoomData::availableSlots).sum();
        int maleAvail = rooms.stream().filter(r -> r.genderType() == Gender.MALE).mapToInt(RoomData::availableSlots).sum();
        int femaleAvail = rooms.stream().filter(r -> r.genderType() == Gender.FEMALE).mapToInt(RoomData::availableSlots).sum();
        int accessibleRooms = (int) rooms.stream().filter(r -> r.status() == RoomStatus.ACTIVE && r.isAccessible()).count();
        int accessibleSlots = rooms.stream().filter(r -> r.status() == RoomStatus.ACTIVE && r.isAccessible()).mapToInt(RoomData::availableSlots).sum();

        List<ScoredApplication> validApps = problem.validApplications();
        int freshmanNew = (int) validApps.stream().filter(a -> a.freshman() && a.application().applicationType() == ApplicationType.NEW).count();
        int contNew = (int) validApps.stream().filter(a -> !a.freshman() && a.application().applicationType() == ApplicationType.NEW).count();
        int renewal = (int) validApps.stream().filter(a -> a.application().applicationType() == ApplicationType.RENEWAL).count();
        int transfer = (int) validApps.stream().filter(a -> a.application().applicationType() == ApplicationType.TRANSFER).count();
        int maleValid = (int) validApps.stream().filter(a -> a.application().gender() == Gender.MALE).count();
        int femaleValid = (int) validApps.stream().filter(a -> a.application().gender() == Gender.FEMALE).count();
        int hardshipValid = (int) validApps.stream().filter(ScoredApplication::hardshipGroup).count();
        int policyPriority = (int) validApps.stream().filter(a -> a.application().policyPriority()).count();
        int needsAccessible = (int) validApps.stream().filter(a -> a.application().needsAccessibleRoom()).count();
        int noFeasible = (int) validApps.stream().filter(a -> !a.hasFeasibleRooms()).count();

        List<Plan> plans = planRepository.findByPeriodPeriodIdOrderByCreatedAtDescPlanIdDesc(periodId);
        Optional<Plan> approved = plans.stream().filter(p -> p.getStatus() == PlanStatus.APPROVED).findFirst();

        return new PeriodOverviewResponse(
                period.getPeriodId(),
                period.getAcademicYear(),
                period.getSemester(),
                period.getRegistrationStart(),
                period.getRegistrationEnd(),
                period.getStayStart(),
                period.getStayEnd(),
                new RoomSupplySummary(
                        totalBuildings, rooms.size(), activeRooms, maintenanceRooms,
                        designCapacity, maintenanceSlots, reservedSlots, availableSlots,
                        maleAvail, femaleAvail, accessibleRooms, accessibleSlots
                ),
                new ApplicationDemandSummary(
                        validApps.size() + problem.invalidApplications().size(),
                        validApps.size(),
                        problem.invalidApplications().size(),
                        freshmanNew, contNew, renewal, transfer,
                        maleValid, femaleValid, hardshipValid, policyPriority, needsAccessible, noFeasible
                ),
                Math.max(0, validApps.size() - availableSlots),
                Math.max(0, maleValid - maleAvail),
                Math.max(0, femaleValid - femaleAvail),
                problem.feasiblePairs().size(),
                plans.size(),
                approved.map(Plan::getPlanId).orElse(null),
                approved.map(Plan::getPlanName).orElse(null),
                problem.invalidApplications()
        );
    }
}
