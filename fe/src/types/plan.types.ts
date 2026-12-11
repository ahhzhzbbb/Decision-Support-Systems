export type SolverStatus = 'OPTIMAL' | 'FEASIBLE' | 'INFEASIBLE' | 'UNKNOWN';
export type PlanStatus = 'DRAFT' | 'APPROVED' | 'SUPERSEDED';
export type ExportScope = 'PUBLIC' | 'INTERNAL';

export interface PolicyParameters {
  academicWeight: number;
  hardshipWeight: number;
  distanceWeight: number;
  freshmanWeight: number;
  renewalWeight: number;
  suitabilityWeight: number;
  minFreshmanRatio: number;
  minHardshipRatio: number;
  enableSuitabilityTieBreaker: boolean;
  timeLimitSeconds: number;
}

export interface PolicyPreset {
  code: string;
  name: string;
  description: string;
  parameters: PolicyParameters;
}

export interface SolvePlanRequest {
  planName: string;
  academicWeight: number;
  hardshipWeight: number;
  distanceWeight: number;
  freshmanWeight: number;
  renewalWeight: number;
  suitabilityWeight: number;
  minFreshmanRatio: number;
  minHardshipRatio: number;
  enableSuitabilityTieBreaker: boolean;
  timeLimitSeconds: number;
}

export interface PlanMetrics {
  totalAvailableSlots: number;
  validApplicationCount: number;
  invalidApplicationCount: number;
  allocatedCount: number;
  waitlistedCount: number;
  availableSlotUtilizationRate: number | null;
  demandSatisfactionRate: number | null;
  avgAcademicScore: number | null;
  hardshipAllocatedCount: number;
  hardshipValidCount: number;
  hardshipSupportRate: number | null;
  freshmanAllocatedCount: number;
  freshmanValidCount: number;
  freshmanSupportRate: number | null;
  continuingNewAllocatedCount: number;
  continuingNewValidCount: number;
  continuingNewSatisfactionRate: number | null;
  renewalAllocatedCount: number;
  renewalValidCount: number;
  renewalSatisfactionRate: number | null;
  renewalKeepRoomMatchedCount: number;
  renewalKeepRoomAllocatedWantedCount: number;
  keepOldRoomRate: number | null;
  transferAllocatedCount: number;
  transferValidCount: number;
  transferSatisfactionRate: number | null;
  transferMovedToNewRoomCount: number;
  maleAllocatedCount: number;
  maleValidCount: number;
  maleSatisfactionRate: number | null;
  femaleAllocatedCount: number;
  femaleValidCount: number;
  femaleSatisfactionRate: number | null;
  avgMonthlyPrice: number | null;
  noFeasibleRoomCount: number;
  noFeasibleRoomReasons: Record<string, number>;
  avgSuitabilityScore: number | null;
}

export interface PlanSummaryResponse {
  planId: number;
  periodId: number;
  academicYear: string;
  planName: string;
  academicWeight: number;
  hardshipWeight: number;
  distanceWeight: number;
  freshmanWeight: number;
  renewalWeight: number;
  suitabilityWeight: number;
  minFreshmanRatio: number;
  minHardshipRatio: number;
  objectiveValue: number | null;
  avgCompositeScore: number | null;
  solverStatus: SolverStatus;
  status: PlanStatus;
  createdAt: string;
  baselineCapacityK0: number | null;
  allocatedCountK: number | null;
  capacityLossDueToQuotas: number | null;
  solveTimeMs: number | null;
  solverNote: string | null;
  metrics: PlanMetrics;
}
