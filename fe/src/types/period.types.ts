export interface PeriodDto {
  periodId?: number;
  academicYear: string;
  semester: number;
  registrationStart: string;
  registrationEnd: string;
  stayStart: string;
  stayEnd: string;
}

export interface SeedSummary {
  dataset: string;
  periodId: number;
  academicYear: string;
  buildingCount: number;
  roomCount: number;
  designCapacity: number;
  maintenanceSlots: number;
  reservedSlots: number;
  availableSlots: number;
  validApplications: number;
  invalidApplications: number;
  seed: number;
}

export interface InvalidApplicationRecord {
  applicationId: number;
  studentId: string;
  fullName: string;
  reasons: string[];
}

export interface RoomSupplySummary {
  totalBuildings: number;
  totalRooms: number;
  activeRooms: number;
  maintenanceRooms: number;
  designCapacity: number;
  maintenanceSlots: number;
  reservedSlots: number;
  availableSlots: number;
  maleAvailableSlots: number;
  femaleAvailableSlots: number;
  accessibleActiveRooms: number;
  accessibleAvailableSlots: number;
}

export interface ApplicationDemandSummary {
  totalApplications: number;
  validApplications: number;
  invalidApplications: number;
  freshmanNewCount: number;
  continuingNewCount: number;
  renewalCount: number;
  transferCount: number;
  maleValidCount: number;
  femaleValidCount: number;
  hardshipValidCount: number;
  policyPriorityCount: number;
  needsAccessibleCount: number;
  noFeasibleRoomCount: number;
}

export interface PeriodOverviewResponse {
  periodId: number;
  academicYear: string;
  semester: number;
  registrationStart: string;
  registrationEnd: string;
  stayStart: string;
  stayEnd: string;
  roomSupply: RoomSupplySummary;
  applicationDemand: ApplicationDemandSummary;
  overallDeficit: number;
  maleDeficit: number;
  femaleDeficit: number;
  feasiblePairCount: number;
  savedPlanCount: number;
  approvedPlanId: number | null;
  approvedPlanName: string | null;
  invalidApplications: InvalidApplicationRecord[];
}
