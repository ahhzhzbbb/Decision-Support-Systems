import type { ApplicationType, EconomicStatus, Gender } from './input.types';

export interface AssignmentRowResponse {
  applicationId: number;
  studentId: string;
  fullName: string;
  gender: Gender;
  freshman: boolean;
  applicationType: ApplicationType;
  economicStatus: EconomicStatus;
  policyPriority: boolean;
  needsAccessibleRoom: boolean;
  maxBudget: number;
  academicScore: number;
  hardshipScore: number;
  distanceScore: number;
  freshmanScore: number;
  renewalScore: number;
  priorityScore: number | null;
  suitabilityScore: number | null;
  allocated: boolean;
  roomId: number | null;
  buildingName: string | null;
  roomNumber: string | null;
  roomMonthlyPrice: number | null;
  roomCapacity: number | null;
  keptOldRoom: boolean;
  hasFeasibleRooms: boolean;
}

export interface RoomAllocationGroup {
  roomId: number;
  buildingId: number;
  buildingName: string;
  roomNumber: string;
  genderType: Gender;
  capacity: number;
  reservedSlots: number;
  availableSlots: number;
  allocatedCount: number;
  monthlyPrice: number;
  hasAirConditioner: boolean;
  isAccessible: boolean;
  occupants: AssignmentRowResponse[];
}

export interface PlanAssignmentsResponse {
  planId: number;
  planName: string;
  totalRows: number;
  allocatedCount: number;
  waitlistedCount: number;
  assignments: AssignmentRowResponse[];
  roomGroups: RoomAllocationGroup[];
}

export interface AssignmentFilterParams {
  allocatedOnly?: boolean;
  roomId?: number;
  buildingId?: number;
  gender?: Gender;
  applicationType?: ApplicationType;
  search?: string;
}

export interface CriterionContribution {
  criterion: string;
  rawScore: number;
  weight: number;
  weightedContribution: number;
}

export interface SuitabilityBreakdown {
  locationScore: number;
  locationWeightUsed: number;
  priceScore: number;
  priceWeightUsed: number;
  capacityScore: number | null;
  capacityWeightUsed: number;
  airConditionerScore: number | null;
  airConditionerWeightUsed: number;
  residencyScore: number | null;
  residencyWeightUsed: number;
  totalSuitabilityScore: number;
}

export interface AssignedRoomExplanation {
  roomId: number;
  buildingName: string;
  roomNumber: string;
  capacity: number;
  monthlyPrice: number;
  hasAirConditioner: boolean;
  isAccessible: boolean;
  keptOldRoom: boolean;
  suitabilityBreakdown: SuitabilityBreakdown | null;
}

export interface WaitlistAnalysis {
  category: 'NO_FEASIBLE_ROOM' | 'RESOURCE_COMPETITION' | string;
  summary: string;
  feasibleRoomCount: number;
  hardConstraintRejectionCounts: Record<string, number>;
  minAllocatedPriorityInFeasibleRooms: number | null;
  avgAllocatedPriorityInFeasibleRooms: number | null;
}

export interface ApplicationExplanationResponse {
  planId: number;
  planName: string;
  applicationId: number;
  studentId: string;
  fullName: string;
  gender: Gender;
  freshman: boolean;
  applicationType: ApplicationType;
  economicStatus: EconomicStatus;
  policyPriority: boolean;
  needsAccessibleRoom: boolean;
  distanceKm: number;
  maxBudget: number;
  allocated: boolean;
  qiScore: number;
  displayPriorityScore: number | null;
  suitabilityScore: number | null;
  totalObjectiveContribution: number;
  criteriaBreakdown: CriterionContribution[];
  assignedRoom: AssignedRoomExplanation | null;
  waitlistAnalysis: WaitlistAnalysis | null;
}
