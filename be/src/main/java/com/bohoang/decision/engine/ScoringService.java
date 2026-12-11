package com.bohoang.decision.engine;

import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.RoomStatus;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.CandidatePair;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.ScoredApplication;
import com.bohoang.decision.engine.model.SuitabilityBreakdown;
import com.bohoang.decision.engine.model.WhatIfOverride;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Computes normalized criteria scores (A_i, H_i, D_i, N_i, C_i), feasibility matrix a_ij (R4-R8),
 * and student-room suitability scores P_ij (Section 3.6).
 */
@Service
@RequiredArgsConstructor
public class ScoringService {

    private static final double BASE_WEIGHT_LOCATION = 0.30;
    private static final double BASE_WEIGHT_PRICE = 0.30;
    private static final double BASE_WEIGHT_CAPACITY = 0.15;
    private static final double BASE_WEIGHT_AC = 0.10;
    private static final double BASE_WEIGHT_RESIDENCY = 0.15;

    private final ValidationService validationService;

    public List<RoomData> applyWhatIfOverrides(List<RoomData> rooms, WhatIfOverride override) {
        if (override == null) {
            return rooms;
        }
        Map<Integer, WhatIfOverride.RoomOverride> explicitMap = override.roomOverrides() == null
                ? Map.of()
                : override.roomOverrides().stream()
                .collect(Collectors.toMap(WhatIfOverride.RoomOverride::roomId, Function.identity(), (a, b) -> b));

        List<RoomData> adjusted = new ArrayList<>(rooms.size());
        for (RoomData r : rooms) {
            RoomStatus status = r.status();
            int reservedSlots = r.reservedSlots();
            double monthlyPrice = r.monthlyPrice();

            if (override.additionalMaintenanceRoomIds() != null
                    && override.additionalMaintenanceRoomIds().contains(r.roomId())) {
                status = RoomStatus.MAINTENANCE;
            }
            if (override.additionalReservedSlotsByRoom() != null
                    && override.additionalReservedSlotsByRoom().containsKey(r.roomId())) {
                int delta = override.additionalReservedSlotsByRoom().get(r.roomId());
                reservedSlots = Math.min(r.capacity(), Math.max(0, reservedSlots + delta));
            }
            if (override.priceMultiplier() != null && override.priceMultiplier() >= 0.0) {
                monthlyPrice = Math.round(monthlyPrice * override.priceMultiplier() * 100.0) / 100.0;
            }

            WhatIfOverride.RoomOverride ro = explicitMap.get(r.roomId());
            if (ro != null) {
                if (ro.status() != null) {
                    status = ro.status();
                }
                if (ro.reservedSlots() != null) {
                    reservedSlots = Math.min(r.capacity(), Math.max(0, ro.reservedSlots()));
                }
                if (ro.monthlyPrice() != null && ro.monthlyPrice() >= 0.0) {
                    monthlyPrice = ro.monthlyPrice();
                }
            }

            adjusted.add(new RoomData(
                    r.roomId(),
                    r.buildingId(),
                    r.buildingName(),
                    r.distanceToCampus(),
                    r.hasElevator(),
                    r.roomNumber(),
                    r.capacity(),
                    reservedSlots,
                    r.genderType(),
                    monthlyPrice,
                    r.floor(),
                    r.hasAirConditioner(),
                    r.isAccessible(),
                    status
            ));
        }
        return List.copyOf(adjusted);
    }

    public ProblemInstance buildProblemInstance(
            int periodId,
            String academicYear,
            List<ApplicationData> rawApplications,
            List<RoomData> rawRooms,
            WhatIfOverride override
    ) {
        List<RoomData> rooms = applyWhatIfOverrides(rawRooms, override);
        Map<Integer, RoomData> roomsById = rooms.stream()
                .collect(Collectors.toMap(RoomData::roomId, Function.identity(), (a, b) -> a, LinkedHashMap::new));

        ValidationService.ValidationOutput validation = validationService.validateApplications(rawApplications, roomsById);

        List<ScoredApplication> scoredApps = new ArrayList<>(validation.validApplications().size());
        Map<Integer, ScoredApplication> validAppsById = new LinkedHashMap<>();
        List<CandidatePair> feasiblePairs = new ArrayList<>();
        Map<Integer, Map<Integer, CandidatePair>> pairByAppAndRoom = new HashMap<>();

        for (ApplicationData app : validation.validApplications()) {
            boolean freshman = app.isFreshman();
            boolean hardshipGroup = app.isHardshipGroup();

            double aScore = computeAcademicScore(app);
            double hScore = computeHardshipScore(app);
            double dScore = computeDistanceScore(app);
            double nScore = freshman ? 100.0 : 0.0;
            double cScore = (app.applicationType() == ApplicationType.RENEWAL
                    || app.applicationType() == ApplicationType.TRANSFER) ? 100.0 : 0.0;

            List<Integer> feasibleRoomIds = new ArrayList<>();
            Map<String, Integer> rejectionCounts = new LinkedHashMap<>();
            Map<Integer, CandidatePair> appPairMap = new LinkedHashMap<>();

            for (RoomData room : rooms) {
                String rejectReason = checkFeasibility(app, room);
                if (rejectReason != null) {
                    rejectionCounts.merge(rejectReason, 1, Integer::sum);
                    continue;
                }
                SuitabilityBreakdown breakdown = computeSuitability(app, room);
                CandidatePair pair = new CandidatePair(
                        app.applicationId(),
                        room.roomId(),
                        breakdown.totalSuitabilityScore(),
                        breakdown
                );
                feasibleRoomIds.add(room.roomId());
                feasiblePairs.add(pair);
                appPairMap.put(room.roomId(), pair);
            }

            ScoredApplication scored = new ScoredApplication(
                    app,
                    freshman,
                    hardshipGroup,
                    aScore,
                    hScore,
                    dScore,
                    nScore,
                    cScore,
                    List.copyOf(feasibleRoomIds),
                    Map.copyOf(rejectionCounts)
            );
            scoredApps.add(scored);
            validAppsById.put(app.applicationId(), scored);
            pairByAppAndRoom.put(app.applicationId(), appPairMap);
        }

        return new ProblemInstance(
                periodId,
                academicYear,
                rooms,
                roomsById,
                List.copyOf(scoredApps),
                validAppsById,
                validation.invalidApplications(),
                List.copyOf(feasiblePairs),
                pairByAppAndRoom
        );
    }

    /**
     * Section 3.1: Academic score A_i in [0, 100].
     */
    public double computeAcademicScore(ApplicationData app) {
        if (app.isFreshman()) {
            double score = app.admissionScore();
            double maxScore = app.admissionMaxScore();
            // Standard demo uses 30-point scale; if another scale is provided, scale proportionally to 30
            double normalized30 = Math.abs(maxScore - 30.0) <= 1e-6 ? score : (score / maxScore) * 30.0;
            if (normalized30 >= 28.0) return 100.0;
            if (normalized30 >= 26.0) return 80.0;
            if (normalized30 >= 24.0) return 60.0;
            if (normalized30 >= 21.0) return 40.0;
            return 20.0;
        } else {
            double cpa = app.cpa();
            if (cpa >= 3.6) return 100.0;
            if (cpa >= 3.2) return 80.0;
            if (cpa >= 2.5) return 60.0;
            if (cpa >= 2.0) return 40.0;
            return 20.0;
        }
    }

    /**
     * Section 3.2: Socio-economic support score H_i in [0, 100].
     */
    public double computeHardshipScore(ApplicationData app) {
        double econ = switch (app.economicStatus()) {
            case POOR -> 100.0;
            case NEAR_POOR -> 80.0;
            case HARDSHIP -> 50.0;
            case NORMAL -> 0.0;
        };
        return app.policyPriority() ? Math.max(econ, 80.0) : econ;
    }

    /**
     * Section 3.3: Distance score D_i = 100 * min(d_i / 400, 1).
     */
    public double computeDistanceScore(ApplicationData app) {
        return 100.0 * Math.min(Math.max(0.0, app.distanceKm()) / 400.0, 1.0);
    }

    /**
     * Hard constraints R4-R8 determining a_ij in {0, 1}.
     * Returns null if feasible, or a descriptive rejection key if infeasible.
     */
    public String checkFeasibility(ApplicationData app, RoomData room) {
        // R4: Gender match
        if (room.genderType() != app.gender()) {
            return "GENDER_MISMATCH";
        }
        // R5: Room status & available slots
        if (room.status() != RoomStatus.ACTIVE) {
            return "ROOM_MAINTENANCE";
        }
        if (room.availableSlots() <= 0) {
            return "ROOM_FULL_OR_RESERVED";
        }
        // R6: Affordability
        if (room.monthlyPrice() > app.maxBudget() + 1e-9) {
            return "EXCEEDS_BUDGET";
        }
        // R7: Accessibility
        if (app.needsAccessibleRoom() && !room.isAccessible()) {
            return "NOT_ACCESSIBLE";
        }
        // R8: Transfer rule (cannot stay in current room unless preferKeepRoom=true as fallback)
        if (app.applicationType() == ApplicationType.TRANSFER
                && !app.preferKeepRoom()
                && app.currentRoomId() != null
                && app.currentRoomId().equals(room.roomId())) {
            return "TRANSFER_SAME_ROOM_DISALLOWED";
        }
        return null;
    }

    /**
     * Section 3.6: Student-room suitability score P_ij in [0, 100] with automatic internal weight renormalization.
     */
    public SuitabilityBreakdown computeSuitability(ApplicationData app, RoomData room) {
        // 1. Location (always applied, 30%)
        double locationScore;
        if (app.preferredBuildingId() != null) {
            locationScore = app.preferredBuildingId().equals(room.buildingId()) ? 100.0 : 0.0;
        } else {
            locationScore = 100.0 * Math.max(0.0, 1.0 - room.distanceToCampus() / 5.0);
        }

        // 2. Price (always applied, 30%)
        double priceScore = 100.0 * Math.max(0.0, 1.0 - room.monthlyPrice() / app.maxBudget());

        double activeWeightSum = BASE_WEIGHT_LOCATION + BASE_WEIGHT_PRICE;

        // 3. Capacity preference (15%, optional)
        Double capacityScore = null;
        double rawCapWeight = 0.0;
        if (app.preferredCapacity() != null) {
            capacityScore = app.preferredCapacity().equals(room.capacity()) ? 100.0 : 0.0;
            rawCapWeight = BASE_WEIGHT_CAPACITY;
            activeWeightSum += rawCapWeight;
        }

        // 4. Air conditioner preference (10%, optional: false means no requirement)
        Double acScore = null;
        double rawAcWeight = 0.0;
        if (app.preferAirConditioner()) {
            acScore = room.hasAirConditioner() ? 100.0 : 0.0;
            rawAcWeight = BASE_WEIGHT_AC;
            activeWeightSum += rawAcWeight;
        }

        // 5. Residency preference (15%, optional)
        Double residencyScore = null;
        double rawResWeight = 0.0;
        if (app.applicationType() == ApplicationType.RENEWAL && app.preferKeepRoom()) {
            boolean isOldRoom = app.currentRoomId() != null && app.currentRoomId().equals(room.roomId());
            residencyScore = isOldRoom ? 100.0 : 0.0;
            rawResWeight = BASE_WEIGHT_RESIDENCY;
            activeWeightSum += rawResWeight;
        } else if (app.applicationType() == ApplicationType.TRANSFER) {
            boolean isDifferentRoom = app.currentRoomId() == null || !app.currentRoomId().equals(room.roomId());
            residencyScore = isDifferentRoom ? 100.0 : 0.0;
            rawResWeight = BASE_WEIGHT_RESIDENCY;
            activeWeightSum += rawResWeight;
        }

        double wLoc = BASE_WEIGHT_LOCATION / activeWeightSum;
        double wPrice = BASE_WEIGHT_PRICE / activeWeightSum;
        double wCap = rawCapWeight / activeWeightSum;
        double wAc = rawAcWeight / activeWeightSum;
        double wRes = rawResWeight / activeWeightSum;

        double total = wLoc * locationScore
                + wPrice * priceScore
                + (capacityScore != null ? wCap * capacityScore : 0.0)
                + (acScore != null ? wAc * acScore : 0.0)
                + (residencyScore != null ? wRes * residencyScore : 0.0);

        return new SuitabilityBreakdown(
                locationScore, wLoc,
                priceScore, wPrice,
                capacityScore, wCap,
                acScore, wAc,
                residencyScore, wRes,
                total
        );
    }
}
