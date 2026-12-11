import type { PlanMetrics } from '../types/plan.types';
import { FORM_LABELS } from './labels';

export interface KpiDefinition {
  id: string;
  label: string;
  format: (metrics: PlanMetrics) => string;
}

export function formatPercent(ratio: number | null | undefined): string {
  if (ratio === null || ratio === undefined || Number.isNaN(ratio)) {
    return FORM_LABELS.notApplicable;
  }
  return `${(ratio * 100).toFixed(1)}%`;
}

export function formatScore(score: number | null | undefined): string {
  if (score === null || score === undefined || Number.isNaN(score)) {
    return FORM_LABELS.notApplicable;
  }
  return score.toFixed(2);
}

export function formatCurrency(amount: number | null | undefined): string {
  if (amount === null || amount === undefined || Number.isNaN(amount)) {
    return FORM_LABELS.notApplicable;
  }
  return `${Math.round(amount).toLocaleString('vi-VN')} đ`;
}

export function formatSignedDelta(
  value: number | null | undefined,
  kind: 'count' | 'percent' | 'score',
): string {
  if (value === null || value === undefined || Number.isNaN(value)) {
    return FORM_LABELS.notApplicable;
  }
  const sign = value > 0 ? '+' : '';
  if (kind === 'count') {
    return `${sign}${value}`;
  }
  if (kind === 'percent') {
    return `${sign}${(value * 100).toFixed(1)}%`;
  }
  return `${sign}${value.toFixed(2)}`;
}

export const KPI_DEFINITIONS: readonly KpiDefinition[] = [
  {
    id: 'allocatedCount',
    label: '1. Số người được cấp chỗ',
    format: (m) => `${m.allocatedCount} / ${m.validApplicationCount}`,
  },
  {
    id: 'availableSlotUtilizationRate',
    label: '2. Tỷ lệ sử dụng chỗ khả dụng',
    format: (m) => `${formatPercent(m.availableSlotUtilizationRate)} (${m.allocatedCount}/${m.totalAvailableSlots})`,
  },
  {
    id: 'demandSatisfactionRate',
    label: '3. Tỷ lệ đáp ứng nhu cầu',
    format: (m) => formatPercent(m.demandSatisfactionRate),
  },
  {
    id: 'avgAcademicScore',
    label: '4. Điểm học tập trung bình',
    format: (m) => formatScore(m.avgAcademicScore),
  },
  {
    id: 'hardshipSupportRate',
    label: '5. Tỷ lệ hỗ trợ nhóm khó khăn',
    format: (m) => `${formatPercent(m.hardshipSupportRate)} (${m.hardshipAllocatedCount}/${m.hardshipValidCount})`,
  },
  {
    id: 'freshmanSupportRate',
    label: '6. Tỷ lệ hỗ trợ tân sinh viên',
    format: (m) => `${formatPercent(m.freshmanSupportRate)} (${m.freshmanAllocatedCount}/${m.freshmanValidCount})`,
  },
  {
    id: 'continuingNewSatisfactionRate',
    label: '7. Tỷ lệ đáp ứng SV đang học đăng ký mới',
    format: (m) =>
      `${formatPercent(m.continuingNewSatisfactionRate)} (${m.continuingNewAllocatedCount}/${m.continuingNewValidCount})`,
  },
  {
    id: 'renewalSatisfactionRate',
    label: '8. Tỷ lệ đáp ứng gia hạn',
    format: (m) => `${formatPercent(m.renewalSatisfactionRate)} (${m.renewalAllocatedCount}/${m.renewalValidCount})`,
  },
  {
    id: 'keepOldRoomRate',
    label: '9. Tỷ lệ giữ phòng cũ',
    format: (m) =>
      `${formatPercent(m.keepOldRoomRate)} (${m.renewalKeepRoomMatchedCount}/${m.renewalKeepRoomAllocatedWantedCount})`,
  },
  {
    id: 'transferSatisfactionRate',
    label: '10. Tỷ lệ đáp ứng chuyển phòng',
    format: (m) =>
      `${formatPercent(m.transferSatisfactionRate)} (${m.transferAllocatedCount}/${m.transferValidCount}; đổi phòng: ${m.transferMovedToNewRoomCount})`,
  },
  {
    id: 'genderSatisfactionRate',
    label: '11. Đáp ứng theo giới tính (Nam / Nữ)',
    format: (m) =>
      `Nam: ${formatPercent(m.maleSatisfactionRate)} (${m.maleAllocatedCount}/${m.maleValidCount}) · Nữ: ${formatPercent(m.femaleSatisfactionRate)} (${m.femaleAllocatedCount}/${m.femaleValidCount})`,
  },
  {
    id: 'avgMonthlyPrice',
    label: '12. Giá thuê trung bình',
    format: (m) => formatCurrency(m.avgMonthlyPrice),
  },
  {
    id: 'waitlistedCount',
    label: '13. Danh sách chờ',
    format: (m) => `${m.waitlistedCount}`,
  },
  {
    id: 'noFeasibleRoomCount',
    label: '14. Hồ sơ không có phòng phù hợp',
    format: (m) => `${m.noFeasibleRoomCount}`,
  },
  {
    id: 'avgSuitabilityScore',
    label: '15. Điểm phù hợp phòng trung bình',
    format: (m) => formatScore(m.avgSuitabilityScore),
  },
] as const;
