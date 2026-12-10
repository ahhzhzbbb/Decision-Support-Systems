package com.bohoang.decision.engine;

import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.AssignmentOutcome;
import com.bohoang.decision.engine.model.PlanMetrics;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MetricsCalculator {

    public PlanMetrics calculate(ProblemInstance problem, List<AssignmentOutcome> outcomes) {
        Map<Integer, AssignmentOutcome> outcomeByApp = outcomes.stream()
                .collect(Collectors.toMap(AssignmentOutcome::applicationId, Function.identity(), (a, b) -> a));

        int totalAvailableSlots = problem.totalAvailableSlots();
        int validCount = problem.validApplications().size();
        int invalidCount = problem.invalidApplications().size();

        int allocatedCount = 0;
        double sumAcademic = 0.0;
        double sumPrice = 0.0;
        double sumSuitability = 0.0;

        int hardshipValid = 0, hardshipAlloc = 0;
        int freshmanValid = 0, freshmanAlloc = 0;
        int contNewValid = 0, contNewAlloc = 0;
        int renewalValid = 0, renewalAlloc = 0;
        int renewalKeepWantedAlloc = 0, renewalKeepMatched = 0;
        int transferValid = 0, transferAlloc = 0, transferMovedNew = 0;
        int maleValid = 0, maleAlloc = 0;
        int femaleValid = 0, femaleAlloc = 0;

        int noFeasibleCount = 0;
        Map<String, Integer> noFeasibleReasons = new LinkedHashMap<>();

        for (ScoredApplication scored : problem.validApplications()) {
            ApplicationData app = scored.application();
            AssignmentOutcome outcome = outcomeByApp.get(app.applicationId());
            boolean allocated = outcome != null && outcome.isAllocated();
            Integer assignedRoomId = allocated ? outcome.roomId() : null;

            if (!scored.hasFeasibleRooms()) {
                noFeasibleCount++;
                scored.rejectionReasonCounts().forEach((reason, cnt) ->
                        noFeasibleReasons.merge(reason, 1, Integer::sum));
            }

            if (scored.hardshipGroup()) {
                hardshipValid++;
                if (allocated) hardshipAlloc++;
            }
            if (scored.freshman()) {
                freshmanValid++;
                if (allocated) freshmanAlloc++;
            }
            if (!scored.freshman() && app.applicationType() == ApplicationType.NEW) {
                contNewValid++;
                if (allocated) contNewAlloc++;
            }
            if (app.applicationType() == ApplicationType.RENEWAL) {
                renewalValid++;
                if (allocated) {
                    renewalAlloc++;
                    if (app.preferKeepRoom()) {
                        renewalKeepWantedAlloc++;
                        if (app.currentRoomId() != null && app.currentRoomId().equals(assignedRoomId)) {
                            renewalKeepMatched++;
                        }
                    }
                }
            }
            if (app.applicationType() == ApplicationType.TRANSFER) {
                transferValid++;
                if (allocated) {
                    transferAlloc++;
                    if (app.currentRoomId() == null || !app.currentRoomId().equals(assignedRoomId)) {
                        transferMovedNew++;
                    }
                }
            }
            if (app.gender() == Gender.MALE) {
                maleValid++;
                if (allocated) maleAlloc++;
            } else if (app.gender() == Gender.FEMALE) {
                femaleValid++;
                if (allocated) femaleAlloc++;
            }

            if (allocated) {
                allocatedCount++;
                sumAcademic += scored.academicScore();
                if (outcome.suitabilityScore() != null) {
                    sumSuitability += outcome.suitabilityScore();
                }
                RoomData assignedRoom = problem.roomsById().get(assignedRoomId);
                if (assignedRoom != null) {
                    sumPrice += assignedRoom.monthlyPrice();
                }
            }
        }

        return new PlanMetrics(
                totalAvailableSlots,
                validCount,
                invalidCount,
                allocatedCount,
                validCount - allocatedCount,
                ratio(allocatedCount, totalAvailableSlots),
                ratio(allocatedCount, validCount),
                avg(sumAcademic, allocatedCount),
                hardshipAlloc,
                hardshipValid,
                ratio(hardshipAlloc, hardshipValid),
                freshmanAlloc,
                freshmanValid,
                ratio(freshmanAlloc, freshmanValid),
                contNewAlloc,
                contNewValid,
                ratio(contNewAlloc, contNewValid),
                renewalAlloc,
                renewalValid,
                ratio(renewalAlloc, renewalValid),
                renewalKeepMatched,
                renewalKeepWantedAlloc,
                ratio(renewalKeepMatched, renewalKeepWantedAlloc),
                transferAlloc,
                transferValid,
                ratio(transferAlloc, transferValid),
                transferMovedNew,
                maleAlloc,
                maleValid,
                ratio(maleAlloc, maleValid),
                femaleAlloc,
                femaleValid,
                ratio(femaleAlloc, femaleValid),
                avg(sumPrice, allocatedCount),
                noFeasibleCount,
                Map.copyOf(noFeasibleReasons),
                avg(sumSuitability, allocatedCount)
        );
    }

    private static Double ratio(int num, int den) {
        return den == 0 ? null : ((double) num) / den;
    }

    private static Double avg(double sum, int count) {
        return count == 0 ? null : sum / count;
    }
}
