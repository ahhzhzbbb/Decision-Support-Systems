import { requestJson } from './httpClient';
import type {
  PeriodDto,
  PeriodOverviewResponse,
  SeedSummary,
} from '../types/period.types';

export const periodService = {
  listPeriods(): Promise<PeriodDto[]> {
    return requestJson<PeriodDto[]>('/api/periods');
  },

  createPeriod(dto: PeriodDto): Promise<PeriodDto> {
    return requestJson<PeriodDto>('/api/periods', {
      method: 'POST',
      body: dto,
    });
  },

  getOverview(periodId: number): Promise<PeriodOverviewResponse> {
    return requestJson<PeriodOverviewResponse>(`/api/periods/${periodId}/overview`);
  },

  seedMain1200(seed?: number): Promise<SeedSummary> {
    return requestJson<SeedSummary>('/api/seed/main-1200', {
      method: 'POST',
      query: seed !== undefined ? { seed } : undefined,
    });
  },

  seedSmallDemo(): Promise<SeedSummary> {
    return requestJson<SeedSummary>('/api/seed/small-demo', {
      method: 'POST',
    });
  },
};
