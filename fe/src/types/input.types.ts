export type Gender = 'MALE' | 'FEMALE';
export type EconomicStatus = 'NORMAL' | 'HARDSHIP' | 'NEAR_POOR' | 'POOR';
export type RoomStatus = 'ACTIVE' | 'MAINTENANCE';
export type ApplicationType = 'NEW' | 'RENEWAL' | 'TRANSFER';

export interface BuildingDto {
  buildingId?: number;
  buildingName: string;
  distanceToCampus: number;
  hasElevator: boolean;
}

export interface RoomDto {
  roomId?: number;
  buildingId: number;
  buildingName?: string;
  roomNumber: string;
  capacity: number;
  reservedSlots: number;
  availableSlots?: number;
  genderType: Gender;
  monthlyPrice: number;
  floor: number;
  hasAirConditioner: boolean;
  isAccessible: boolean;
  status: RoomStatus;
}

export interface StudentDto {
  studentId: string;
  fullName: string;
  gender: Gender;
  enrollmentYear: number;
  major: string;
  hometown: string;
  distanceKm: number;
  economicStatus: EconomicStatus;
  policyPriority: boolean;
  needsAccessibleRoom: boolean;
  admissionMethod: string;
  admissionScore: number;
  admissionMaxScore: number;
  gpa: number | null;
  cpa: number | null;
  conductScore: number | null;
}

export interface ApplicationDto {
  applicationId?: number;
  studentId: string;
  fullName?: string;
  gender?: Gender;
  enrollmentYear?: number;
  freshman?: boolean;
  economicStatus?: EconomicStatus;
  policyPriority?: boolean;
  needsAccessibleRoom?: boolean;
  distanceKm?: number;
  admissionScore?: number | null;
  cpa?: number | null;
  periodId: number;
  applicationType: ApplicationType;
  currentRoomId: number | null;
  currentRoomLabel?: string | null;
  maxBudget: number;
  preferredBuildingId: number | null;
  preferredBuildingName?: string | null;
  preferredCapacity: number | null;
  preferAirConditioner: boolean;
  preferKeepRoom: boolean;
  submittedAt?: string | null;
  isValid: boolean;
}

export interface RoomFilterParams {
  buildingId?: number;
  genderType?: Gender;
  status?: RoomStatus;
  isAccessible?: boolean;
  maxPrice?: number;
}

export interface StudentFilterParams {
  gender?: Gender;
  economicStatus?: EconomicStatus;
  needsAccessible?: boolean;
  search?: string;
}

export interface ApplicationFilterParams {
  type?: ApplicationType;
  gender?: Gender;
  economicStatus?: EconomicStatus;
  isValid?: boolean;
  search?: string;
}
