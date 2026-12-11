package com.bohoang.decision.engine;

import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.RoomStatus;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.AssignmentOutcome;
import com.bohoang.decision.engine.model.PolicyParameters;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import com.bohoang.decision.engine.model.VerificationResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Independent post-solve and pre-approval verifier enforcing hard constraints R1-R10 and policy quotas.
 */
@Service
public class SolutionVerifier {

    private static final double EPS = 1e-6;

    public VerificationResult verify(
            ProblemInstance problem,
            PolicyParameters policy,
            List<AssignmentOutcome> outcomes
    ) {
        List<String> violations = new ArrayList<>();

        Set<Integer> seenAppIds = new HashSet<>();
        Map<Integer, Integer> roomUsage = new HashMap<>();
        int totalAllocated = 0;
        int freshmanAllocated = 0;
        int hardshipAllocated = 0;

        for (AssignmentOutcome outcome : outcomes) {
            int appId = outcome.applicationId();

            // R1 & R2: must belong to valid set I and appear at most once
            ScoredApplication scored = problem.validAppsById().get(appId);
            if (scored == null) {
                violations.add("R1 violation: applicationId=" + appId + " is not in valid application set I.");
                continue;
            }
            if (!seenAppIds.add(appId)) {
                violations.add("R2 violation: duplicate assignment record for applicationId=" + appId);
                continue;
            }

            if (outcome.roomId() == null) {
                continue;
            }

            int roomId = outcome.roomId();
            RoomData room = problem.roomsById().get(roomId);
            if (room == null) {
                violations.add("R3/R5 violation: assigned roomId=" + roomId + " does not exist.");
                continue;
            }

            ApplicationData app = scored.application();

            // R4: Gender match
            if (room.genderType() != app.gender()) {
                violations.add("R4 violation: gender mismatch for applicationId=" + appId + ", roomId=" + roomId);
            }

            // R5: Active room & positive available slots
            if (room.status() != RoomStatus.ACTIVE) {
                violations.add("R5 violation: roomId=" + roomId + " is not ACTIVE (status=" + room.status() + ").");
            }
            if (room.availableSlots() <= 0) {
                violations.add("R5/R9 violation: roomId=" + roomId + " has no available slots.");
            }

            // R6: Affordability
            if (room.monthlyPrice() > app.maxBudget() + EPS) {
                violations.add("R6 violation: roomId=" + roomId + " price (" + room.monthlyPrice()
                        + ") exceeds maxBudget (" + app.maxBudget() + ") for applicationId=" + appId);
            }

            // R7: Accessibility
            if (app.needsAccessibleRoom() && !room.isAccessible()) {
                violations.add("R7 violation: applicationId=" + appId + " requires accessible room, roomId=" + roomId + " is not.");
            }

            // R8: Transfer rule
            if (app.applicationType() == ApplicationType.TRANSFER
                    && !app.preferKeepRoom()
                    && app.currentRoomId() != null
                    && app.currentRoomId().equals(roomId)) {
                violations.add("R8 violation: TRANSFER applicationId=" + appId + " assigned to currentRoomId=" + roomId
                        + " despite preferKeepRoom=false.");
            }

            // Also verify pair exists in feasible set E
            Map<Integer, ?> appPairs = problem.pairByAppAndRoom().get(appId);
            if (appPairs == null || !appPairs.containsKey(roomId)) {
                violations.add("Feasibility violation: pair (" + appId + ", " + roomId + ") not in feasible set E.");
            }

            roomUsage.merge(roomId, 1, Integer::sum);
            totalAllocated++;
            if (scored.freshman()) {
                freshmanAllocated++;
            }
            if (scored.hardshipGroup()) {
                hardshipAllocated++;
            }
        }

        // Verify all valid applications have an assignment record (either allocated or waitlisted)
        for (ScoredApplication app : problem.validApplications()) {
            if (!seenAppIds.contains(app.applicationId())) {
                violations.add("Completeness violation: valid applicationId=" + app.applicationId()
                        + " missing from assignment outcomes.");
            }
        }

        // R3 & R9: Room capacity limit b_j = capacity - reserved_slots
        for (Map.Entry<Integer, Integer> entry : roomUsage.entrySet()) {
            RoomData room = problem.roomsById().get(entry.getKey());
            if (room != null && entry.getValue() > room.availableSlots()) {
                violations.add("R3/R9 violation: roomId=" + room.roomId() + " allocated " + entry.getValue()
                        + " > availableSlots " + room.availableSlots());
            }
        }

        // Policy quotas (Section 4.4)
        if (policy != null && totalAllocated > 0) {
            if (policy.minFreshmanRatio() > 0 && freshmanAllocated + EPS < policy.minFreshmanRatio() * totalAllocated) {
                violations.add(String.format(
                        "Quota violation: freshmanAllocated=%d < alpha(%.4f) * totalAllocated(%d) = %.4f",
                        freshmanAllocated, policy.minFreshmanRatio(), totalAllocated,
                        policy.minFreshmanRatio() * totalAllocated));
            }
            if (policy.minHardshipRatio() > 0 && hardshipAllocated + EPS < policy.minHardshipRatio() * totalAllocated) {
                violations.add(String.format(
                        "Quota violation: hardshipAllocated=%d < beta(%.4f) * totalAllocated(%d) = %.4f",
                        hardshipAllocated, policy.minHardshipRatio(), totalAllocated,
                        policy.minHardshipRatio() * totalAllocated));
            }
        }

        return new VerificationResult(violations.isEmpty(), List.copyOf(violations));
    }
}
