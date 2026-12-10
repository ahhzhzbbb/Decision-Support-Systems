import type { ApplicationType, EconomicStatus, Gender } from './input.types';
import type { PlanSummaryResponse } from './plan.types';

export type TransitionType = 'GAINED_SEAT' | 'LOST_SEAT' | 'ROOM_CHANGED';

export interface StatusChangeRow {
  applicationId: number;
  studentId: string;
  fullName: string;
  gender: Gender;
  freshman: boolean;
  hardshipGroup: boolean;
  economicStatus: EconomicStatus;
  applicationType: ApplicationType;
  academicScore: number;
  transitionType: TransitionType | string;
  baselineRoomLabel: string | null;
  targetRoomLabel: string | null;
  baselinePriorityScore: number | null;
  targetPriorityScore: number | null;
}

export interface PlanDiffAgainstBaseline {
  baselinePlanId: number;
  baselinePlanName: string;
  targetPlanId: number;
  targetPlanName: string;
  gainedSeatCount: number;
  lostSeatCount: number;
  roomChangedCount: number;
  unchangedAllocatedCount: number;
  unchangedWaitlistedCount: number;
  changedApplications: StatusChangeRow[];
}

export interface PlanComparisonResponse {
  periodId: number;
  academicYear: string;
  baselinePlanId: number;
  plans: PlanSummaryResponse[];
  diffsAgainstBaseline: PlanDiffAgainstBaseline[];
}
