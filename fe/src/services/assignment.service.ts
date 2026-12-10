import { requestJson } from './httpClient';
import type {
  ApplicationExplanationResponse,
  AssignmentFilterParams,
  PlanAssignmentsResponse,
} from '../types/assignment.types';

export const assignmentService = {
  getPlanAssignments(
    planId: number,
    filters: AssignmentFilterParams = {},
  ): Promise<PlanAssignmentsResponse> {
    return requestJson<PlanAssignmentsResponse>(`/api/plans/${planId}/assignments`, {
      query: {
        allocatedOnly: filters.allocatedOnly,
        roomId: filters.roomId,
        buildingId: filters.buildingId,
        gender: filters.gender,
        applicationType: filters.applicationType,
        search: filters.search,
      },
    });
  },

  explainApplication(
    planId: number,
    applicationId: number,
  ): Promise<ApplicationExplanationResponse> {
    return requestJson<ApplicationExplanationResponse>(
      `/api/plans/${planId}/applications/${applicationId}/explain`,
    );
  },
};
