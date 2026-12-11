import { downloadBlob, requestJson } from './httpClient';
import type {
  ExportScope,
  PlanSummaryResponse,
  PolicyPreset,
  SolvePlanRequest,
} from '../types/plan.types';

export const planService = {
  listPresets(): Promise<PolicyPreset[]> {
    return requestJson<PolicyPreset[]>('/api/policy-presets');
  },

  solvePlan(periodId: number, request: SolvePlanRequest): Promise<PlanSummaryResponse> {
    return requestJson<PlanSummaryResponse>(`/api/periods/${periodId}/plans/solve`, {
      method: 'POST',
      body: request,
    });
  },

  listPlans(periodId: number): Promise<PlanSummaryResponse[]> {
    return requestJson<PlanSummaryResponse[]>(`/api/periods/${periodId}/plans`);
  },

  getPlanDetail(planId: number): Promise<PlanSummaryResponse> {
    return requestJson<PlanSummaryResponse>(`/api/plans/${planId}`);
  },

  approvePlan(planId: number, confirmFeasible = false): Promise<PlanSummaryResponse> {
    return requestJson<PlanSummaryResponse>(`/api/plans/${planId}/approve`, {
      method: 'POST',
      query: { confirmFeasible },
    });
  },

  deletePlan(planId: number): Promise<void> {
    return requestJson<void>(`/api/plans/${planId}`, {
      method: 'DELETE',
    });
  },

  exportPlanCsv(planId: number, scope: ExportScope): Promise<void> {
    return downloadBlob(
      `/api/plans/${planId}/export`,
      `plan_${planId}_${scope.toLowerCase()}.csv`,
      { scope },
    );
  },
};
