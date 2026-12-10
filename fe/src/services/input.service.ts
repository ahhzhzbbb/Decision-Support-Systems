import { requestJson } from './httpClient';
import type {
  ApplicationDto,
  ApplicationFilterParams,
  BuildingDto,
  RoomDto,
  RoomFilterParams,
  StudentDto,
  StudentFilterParams,
} from '../types/input.types';

export const inputService = {
  listBuildings(): Promise<BuildingDto[]> {
    return requestJson<BuildingDto[]>('/api/buildings');
  },

  createBuilding(dto: BuildingDto): Promise<BuildingDto> {
    return requestJson<BuildingDto>('/api/buildings', {
      method: 'POST',
      body: dto,
    });
  },

  updateBuilding(buildingId: number, dto: BuildingDto): Promise<BuildingDto> {
    return requestJson<BuildingDto>(`/api/buildings/${buildingId}`, {
      method: 'PUT',
      body: dto,
    });
  },

  deleteBuilding(buildingId: number): Promise<void> {
    return requestJson<void>(`/api/buildings/${buildingId}`, {
      method: 'DELETE',
    });
  },

  listRooms(filters: RoomFilterParams = {}): Promise<RoomDto[]> {
    return requestJson<RoomDto[]>('/api/rooms', {
      query: {
        buildingId: filters.buildingId,
        genderType: filters.genderType,
        status: filters.status,
        isAccessible: filters.isAccessible,
        maxPrice: filters.maxPrice,
      },
    });
  },

  createRoom(dto: RoomDto): Promise<RoomDto> {
    return requestJson<RoomDto>('/api/rooms', {
      method: 'POST',
      body: dto,
    });
  },

  updateRoom(roomId: number, dto: RoomDto): Promise<RoomDto> {
    return requestJson<RoomDto>(`/api/rooms/${roomId}`, {
      method: 'PUT',
      body: dto,
    });
  },

  deleteRoom(roomId: number): Promise<void> {
    return requestJson<void>(`/api/rooms/${roomId}`, {
      method: 'DELETE',
    });
  },

  listStudents(filters: StudentFilterParams = {}): Promise<StudentDto[]> {
    return requestJson<StudentDto[]>('/api/students', {
      query: {
        gender: filters.gender,
        economicStatus: filters.economicStatus,
        needsAccessible: filters.needsAccessible,
        search: filters.search,
      },
    });
  },

  upsertStudent(dto: StudentDto): Promise<StudentDto> {
    return requestJson<StudentDto>('/api/students', {
      method: 'PUT',
      body: dto,
    });
  },

  deleteStudent(studentId: string): Promise<void> {
    return requestJson<void>(`/api/students/${encodeURIComponent(studentId)}`, {
      method: 'DELETE',
    });
  },

  listApplications(periodId: number, filters: ApplicationFilterParams = {}): Promise<ApplicationDto[]> {
    return requestJson<ApplicationDto[]>(`/api/periods/${periodId}/applications`, {
      query: {
        type: filters.type,
        gender: filters.gender,
        economicStatus: filters.economicStatus,
        isValid: filters.isValid,
        search: filters.search,
      },
    });
  },

  createApplication(periodId: number, dto: ApplicationDto): Promise<ApplicationDto> {
    return requestJson<ApplicationDto>(`/api/periods/${periodId}/applications`, {
      method: 'POST',
      body: dto,
    });
  },

  updateApplication(applicationId: number, dto: ApplicationDto): Promise<ApplicationDto> {
    return requestJson<ApplicationDto>(`/api/applications/${applicationId}`, {
      method: 'PUT',
      body: dto,
    });
  },

  deleteApplication(applicationId: number): Promise<void> {
    return requestJson<void>(`/api/applications/${applicationId}`, {
      method: 'DELETE',
    });
  },
};
