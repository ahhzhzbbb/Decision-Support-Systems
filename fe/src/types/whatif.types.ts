import type { RoomStatus } from './input.types';
import type { PlanMetrics, SolverStatus } from './plan.types';

export interface RoomOverrideInput {
  roomId: number;
  status?: RoomStatus;
  reservedSlots?: number;
  monthlyPrice?: number;
}

export interface WhatIfRequest {
  baselinePlanId: number | null;
  academicWeight: number;
  hardshipWeight: number;
  distanceWeight: number;
  freshmanWeight: number;
  renewalWeight: number;
  suitabilityWeight: number;
  minFreshmanRatio: number;
  minHardshipRatio: number;
  priceMultiplier: number | null;
  additionalMaintenanceRoomIds: number[];
  additionalReservedSlotsByRoom: Record<number, number>;
  roomOverrides: RoomOverrideInput[];
  timeLimitSeconds: number;
}

export interface WhatIfDeltaSummary {
  baselinePlanId: number;
  baselinePlanName: string;
  allocatedCountDelta: number;
  availableSlotsDelta: number;
  avgAcademicScoreDelta: number | null;
  hardshipSupportRateDelta: number | null;
  freshmanSupportRateDelta: number | null;
  avgSuitabilityScoreDelta: number | null;
  gainedSeatCount: number;
  lostSeatCount: number;
  roomChangedCount: number;
}

export interface WhatIfResponse {
  periodId: number;
  persistedToDatabase: boolean;
  solverStatus: SolverStatus;
  baselineCapacityK0: number;
  allocatedCountK: number;
  capacityLossDueToQuotas: number;
  objectiveValue: number | null;
  solveTimeMs: number;
  solverNote: string | null;
  simulatedMetrics: PlanMetrics;
  baselineMetrics: PlanMetrics | null;
  deltaSummary: WhatIfDeltaSummary | null;
}
