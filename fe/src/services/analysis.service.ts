import { requestJson } from './httpClient';
import type { PlanComparisonResponse } from '../types/compare.types';
import type { WhatIfRequest, WhatIfResponse } from '../types/whatif.types';

export const analysisService = {
  comparePlans(
    periodId: number,
    planIds: number[],
    baselinePlanId?: number,
  ): Promise<PlanComparisonResponse> {
    return requestJson<PlanComparisonResponse>(`/api/periods/${periodId}/plans/compare`, {
      query: {
        planIds,
        baselinePlanId,
      },
    });
  },

  simulateWhatIf(periodId: number, request: WhatIfRequest): Promise<WhatIfResponse> {
    return requestJson<WhatIfResponse>(`/api/periods/${periodId}/what-if`, {
      method: 'POST',
      body: request,
    });
  },
};
