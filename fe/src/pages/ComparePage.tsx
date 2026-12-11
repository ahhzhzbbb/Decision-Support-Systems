import { useCallback, useEffect, useMemo, useState } from 'react';
import { GitCompare, RefreshCw } from 'lucide-react';
import { Button } from '../components/Button';
import { DataTable, type TableColumn } from '../components/DataTable';
import { EmptyState } from '../components/EmptyState';
import { ErrorState } from '../components/ErrorState';
import { CheckboxInput, SelectInput, TextInput } from '../components/FormField';
import { KpiTable } from '../components/KpiTable';
import { PageHeader } from '../components/PageHeader';
import { Skeleton } from '../components/Skeleton';
import { StatusLabel } from '../components/StatusLabel';
import { formatScore } from '../constants/kpis';
import {
  BUTTON_LABELS,
  ENUM_LABELS,
  FORM_LABELS,
  PAGE_TITLES,
  SECTION_TITLES,
} from '../constants/labels';
import { MESSAGES } from '../constants/messages';
import { TABLE_COLUMNS } from '../constants/tables';
import { usePeriod } from '../layouts/PeriodContext';
import { analysisService } from '../services/analysis.service';
import { extractErrorMessage } from '../services/httpClient';
import { planService } from '../services/plan.service';
import type { PlanComparisonResponse, StatusChangeRow } from '../types/compare.types';
import type { PlanSummaryResponse } from '../types/plan.types';

const BAR_COLORS = ['#1A73E8', '#E37400', '#1E8E3E', '#7B1FA2', '#00897B', '#C5221F'];

export function ComparePage() {
  const { selectedPeriodId, dataVersion } = usePeriod();

  const [plans, setPlans] = useState<PlanSummaryResponse[]>([]);
  const [loadingPlans, setLoadingPlans] = useState(false);
  const [plansError, setPlansError] = useState<{ message: string; details: string[] } | null>(null);

  const [selectedPlanIds, setSelectedPlanIds] = useState<number[]>([]);
  const [baselinePlanId, setBaselinePlanId] = useState<number | null>(null);

  const [comparison, setComparison] = useState<PlanComparisonResponse | null>(null);
  const [loadingCompare, setLoadingCompare] = useState(false);
  const [compareError, setCompareError] = useState<{ message: string; details: string[] } | null>(
    null,
  );

  const [activeDiffTargetId, setActiveDiffTargetId] = useState<number | null>(null);
  const [transitionFilter, setTransitionFilter] = useState<string>('');
  const [changeSearch, setChangeSearch] = useState<string>('');

  const loadPlans = useCallback(async () => {
    if (selectedPeriodId === null) {
      setPlans([]);
      setSelectedPlanIds([]);
      setBaselinePlanId(null);
      setComparison(null);
      return;
    }
    setLoadingPlans(true);
    setPlansError(null);
    try {
      const list = await planService.listPlans(selectedPeriodId);
      setPlans(list);
      const defaultSelected = list.slice(0, Math.min(3, list.length)).map((p) => p.planId);
      setSelectedPlanIds(defaultSelected);
      setBaselinePlanId(defaultSelected[0] ?? null);
    } catch (err) {
      setPlansError(extractErrorMessage(err));
    } finally {
      setLoadingPlans(false);
    }
  }, [selectedPeriodId]);

  useEffect(() => {
    void loadPlans();
  }, [loadPlans, dataVersion]);

  const runCompare = useCallback(
    async (ids: number[], baseId: number | null) => {
      if (selectedPeriodId === null || ids.length < 2) {
        setComparison(null);
        return;
      }
      setLoadingCompare(true);
      setCompareError(null);
      try {
        const res = await analysisService.comparePlans(
          selectedPeriodId,
          ids,
          baseId ?? undefined,
        );
        setComparison(res);
        setActiveDiffTargetId(res.diffsAgainstBaseline[0]?.targetPlanId ?? null);
      } catch (err) {
        setCompareError(extractErrorMessage(err));
      } finally {
        setLoadingCompare(false);
      }
    },
    [selectedPeriodId],
  );

  useEffect(() => {
    if (selectedPlanIds.length >= 2) {
      const effectiveBase =
        baselinePlanId && selectedPlanIds.includes(baselinePlanId)
          ? baselinePlanId
          : selectedPlanIds[0];
      void runCompare(selectedPlanIds, effectiveBase);
    } else {
      setComparison(null);
    }
  }, [selectedPlanIds, baselinePlanId, runCompare]);

  const togglePlan = (planId: number) => {
    setSelectedPlanIds((prev) => {
      const exists = prev.includes(planId);
      const next = exists ? prev.filter((id) => id !== planId) : [...prev, planId];
      if (!next.includes(baselinePlanId ?? -1)) {
        setBaselinePlanId(next[0] ?? null);
      }
      return next;
    });
  };

  const activeDiff = useMemo(() => {
    if (!comparison) return null;
    return (
      comparison.diffsAgainstBaseline.find((d) => d.targetPlanId === activeDiffTargetId) ??
      comparison.diffsAgainstBaseline[0] ??
      null
    );
  }, [comparison, activeDiffTargetId]);

  const filteredChanges = useMemo(() => {
    if (!activeDiff) return [];
    const q = changeSearch.trim().toLowerCase();
    return activeDiff.changedApplications.filter((row) => {
      if (transitionFilter && row.transitionType !== transitionFilter) return false;
      if (
        q &&
        !row.studentId.toLowerCase().includes(q) &&
        !row.fullName.toLowerCase().includes(q)
      ) {
        return false;
      }
      return true;
    });
  }, [activeDiff, transitionFilter, changeSearch]);

  const tradeoffChartRows = useMemo(() => {
    if (!comparison) return [];
    return [
      {
        label: 'Điểm học tập TB (0–100)',
        values: comparison.plans.map((p) => ({
          plan: p,
          val: p.metrics.avgAcademicScore ?? 0,
          text: p.metrics.avgAcademicScore !== null ? p.metrics.avgAcademicScore.toFixed(1) : 'N/A',
        })),
      },
      {
        label: 'Hỗ trợ SV khó khăn (%)',
        values: comparison.plans.map((p) => ({
          plan: p,
          val: (p.metrics.hardshipSupportRate ?? 0) * 100,
          text:
            p.metrics.hardshipSupportRate !== null
              ? `${(p.metrics.hardshipSupportRate * 100).toFixed(1)}%`
              : 'N/A',
        })),
      },
      {
        label: 'Hỗ trợ Tân sinh viên (%)',
        values: comparison.plans.map((p) => ({
          plan: p,
          val: (p.metrics.freshmanSupportRate ?? 0) * 100,
          text:
            p.metrics.freshmanSupportRate !== null
              ? `${(p.metrics.freshmanSupportRate * 100).toFixed(1)}%`
              : 'N/A',
        })),
      },
      {
        label: 'Đáp ứng Gia hạn (%)',
        values: comparison.plans.map((p) => ({
          plan: p,
          val: (p.metrics.renewalSatisfactionRate ?? 0) * 100,
          text:
            p.metrics.renewalSatisfactionRate !== null
              ? `${(p.metrics.renewalSatisfactionRate * 100).toFixed(1)}%`
              : 'N/A',
        })),
      },
      {
        label: 'Điểm phù hợp phòng TB (0–100)',
        values: comparison.plans.map((p) => ({
          plan: p,
          val: p.metrics.avgSuitabilityScore ?? 0,
          text:
            p.metrics.avgSuitabilityScore !== null
              ? p.metrics.avgSuitabilityScore.toFixed(1)
              : 'N/A',
        })),
      },
    ];
  }, [comparison]);

  const changeColumns: readonly TableColumn<StatusChangeRow>[] = [
    {
      key: 'student',
      header: TABLE_COLUMNS.compareChanges.student,
      render: (r) => (
        <div>
          <div className="font-medium text-[#202124]">{r.fullName}</div>
          <div className="text-xs text-[#5F6368]">
            {r.studentId} · {ENUM_LABELS.gender[r.gender]}
          </div>
        </div>
      ),
    },
    {
      key: 'group',
      header: TABLE_COLUMNS.compareChanges.group,
      render: (r) =>
        `${ENUM_LABELS.applicationType[r.applicationType]} · ${
          ENUM_LABELS.economicStatus[r.economicStatus]
        }`,
    },
    {
      key: 'transition',
      header: TABLE_COLUMNS.compareChanges.transition,
      render: (r) => (
        <StatusLabel
          label={ENUM_LABELS.transitionType[r.transitionType] ?? r.transitionType}
          tone={
            r.transitionType === 'GAINED_SEAT'
              ? 'success'
              : r.transitionType === 'LOST_SEAT'
                ? 'danger'
                : 'info'
          }
        />
      ),
    },
    {
      key: 'baseRoom',
      header: TABLE_COLUMNS.compareChanges.baselineRoom,
      render: (r) => r.baselineRoomLabel ?? ENUM_LABELS.allocationResult.waitlisted,
    },
    {
      key: 'targetRoom',
      header: TABLE_COLUMNS.compareChanges.targetRoom,
      render: (r) => r.targetRoomLabel ?? ENUM_LABELS.allocationResult.waitlisted,
    },
    {
      key: 'priority',
      header: TABLE_COLUMNS.compareChanges.priorityDiff,
      align: 'right',
      render: (r) =>
        `${formatScore(r.baselinePriorityScore)} → ${formatScore(r.targetPriorityScore)}`,
    },
  ];

  return (
    <div>
      <PageHeader
        title={PAGE_TITLES.compare}
        actions={
          <Button variant="secondary" onClick={() => void loadPlans()} disabled={loadingPlans}>
            <RefreshCw className="h-4 w-4" />
            {BUTTON_LABELS.refresh}
          </Button>
        }
      />

      {selectedPeriodId === null ? (
        <EmptyState message={MESSAGES.noPeriodSelected} />
      ) : loadingPlans ? (
        <Skeleton rows={5} />
      ) : plansError ? (
        <ErrorState
          message={plansError.message}
          details={plansError.details}
          onRetry={() => void loadPlans()}
        />
      ) : plans.length < 2 ? (
        <EmptyState message={MESSAGES.emptyCompareSelection} />
      ) : (
        <div className="space-y-6">
          <section className="rounded-lg border border-[#DADCE0] bg-white p-5 space-y-4 shadow-2xs">
            <div className="flex flex-wrap items-end justify-between gap-4">
              <div className="space-y-2">
                <div className="text-xs font-medium text-[#5F6368]">
                  {FORM_LABELS.selectPlansToCompare}
                </div>
                <div className="flex flex-wrap gap-4">
                  {plans.map((p) => (
                    <CheckboxInput
                      key={p.planId}
                      id={`compare-plan-${p.planId}`}
                      label={`#${p.planId} · ${p.planName}`}
                      checked={selectedPlanIds.includes(p.planId)}
                      onChange={() => togglePlan(p.planId)}
                    />
                  ))}
                </div>
              </div>

              <div className="flex items-end gap-2">
                <div className="w-56">
                  <SelectInput
                    id="compare-baseline"
                    label={FORM_LABELS.baselinePlan}
                    value={baselinePlanId ? String(baselinePlanId) : ''}
                    disabled={selectedPlanIds.length < 2}
                    onChange={(e) => setBaselinePlanId(Number(e.target.value))}
                    options={plans
                      .filter((p) => selectedPlanIds.includes(p.planId))
                      .map((p) => ({ value: String(p.planId), label: `#${p.planId} · ${p.planName}` }))}
                  />
                </div>
                <Button
                  variant="primary"
                  disabled={selectedPlanIds.length < 2 || loadingCompare}
                  onClick={() => void runCompare(selectedPlanIds, baselinePlanId)}
                >
                  <GitCompare className="h-4 w-4" />
                  {BUTTON_LABELS.runCompare}
                </Button>
              </div>
            </div>
          </section>

          {selectedPlanIds.length < 2 ? (
            <EmptyState message={MESSAGES.emptyCompareSelection} />
          ) : loadingCompare ? (
            <Skeleton rows={8} />
          ) : compareError ? (
            <ErrorState
              message={compareError.message}
              details={compareError.details}
              onRetry={() => void runCompare(selectedPlanIds, baselinePlanId)}
            />
          ) : comparison ? (
            <>
              {/* Visual Trade-off Comparison Bar Chart */}
              <section className="rounded-lg border border-[#DADCE0] bg-white p-5 space-y-4 shadow-2xs">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h2 className="text-base font-medium text-[#202124]">
                    Biểu đồ đánh đổi giữa các chính sách
                  </h2>
                  <div className="flex flex-wrap items-center gap-3 text-xs">
                    {comparison.plans.map((p, idx) => (
                      <span key={p.planId} className="inline-flex items-center gap-1.5 text-[#3C4043]">
                        <span
                          className="inline-block h-2.5 w-2.5 rounded-full"
                          style={{ backgroundColor: BAR_COLORS[idx % BAR_COLORS.length] }}
                        />
                        #{p.planId} · {p.planName}
                      </span>
                    ))}
                  </div>
                </div>
                <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-5">
                  {tradeoffChartRows.map((metric) => (
                    <div
                      key={metric.label}
                      className="rounded-md border border-[#ECEFF1] bg-[#F8FAFD] p-3 space-y-2"
                    >
                      <div className="text-xs font-medium text-[#3C4043]">{metric.label}</div>
                      <div className="space-y-1.5">
                        {metric.values.map((v, idx) => (
                          <div key={v.plan.planId} className="space-y-0.5">
                            <div className="flex justify-between text-[11px]">
                              <span className="truncate pr-1 text-[#5F6368]">#{v.plan.planId}</span>
                              <span className="font-semibold text-[#202124]">{v.text}</span>
                            </div>
                            <div className="h-2 w-full overflow-hidden rounded-full bg-[#E8EAED]">
                              <div
                                style={{
                                  width: `${Math.max(2, Math.min(100, v.val))}%`,
                                  backgroundColor: BAR_COLORS[idx % BAR_COLORS.length],
                                }}
                                className="h-full rounded-full"
                              />
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  ))}
                </div>
              </section>

              <section className="space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h2 className="text-base font-medium text-[#202124]">
                    {SECTION_TITLES.kpiComparison}
                  </h2>
                  <span className="text-xs text-[#5F6368]">{MESSAGES.zCompareNote}</span>
                </div>

                <div className="overflow-x-auto rounded-lg border border-[#DADCE0] bg-white">
                  <table className="w-full border-collapse text-sm">
                    <thead>
                      <tr className="border-b border-[#DADCE0] bg-[#F8FAFD]">
                        <th className="px-4 py-2.5 text-left text-xs font-semibold text-[#5F6368]">
                          {TABLE_COLUMNS.plans.planName}
                        </th>
                        <th className="px-4 py-2.5 text-left text-xs font-semibold text-[#5F6368]">
                          {TABLE_COLUMNS.plans.weights}
                        </th>
                        <th className="px-4 py-2.5 text-left text-xs font-semibold text-[#5F6368]">
                          {TABLE_COLUMNS.plans.solverStatus}
                        </th>
                        <th className="px-4 py-2.5 text-right text-xs font-semibold text-[#5F6368]">
                          {TABLE_COLUMNS.plans.capacityImpact}
                        </th>
                        <th className="px-4 py-2.5 text-right text-xs font-semibold text-[#5F6368]">
                          {TABLE_COLUMNS.plans.solveTime}
                        </th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#ECEFF1]">
                      {comparison.plans.map((p) => (
                        <tr key={p.planId}>
                          <td className="px-4 py-2.5 font-medium text-[#202124]">
                            #{p.planId} · {p.planName}
                          </td>
                          <td className="px-4 py-2.5 font-mono text-xs text-[#5F6368]">
                            {`${Math.round(p.academicWeight * 100)}/${Math.round(
                              p.hardshipWeight * 100,
                            )}/${Math.round(p.distanceWeight * 100)}/${Math.round(
                              p.freshmanWeight * 100,
                            )}/${Math.round(p.renewalWeight * 100)}/${Math.round(
                              p.suitabilityWeight * 100,
                            )}%`}
                          </td>
                          <td className="px-4 py-2.5">
                            <StatusLabel
                              label={ENUM_LABELS.solverStatus[p.solverStatus]}
                              tone={
                                p.solverStatus === 'OPTIMAL'
                                  ? 'success'
                                  : p.solverStatus === 'FEASIBLE'
                                    ? 'warning'
                                    : 'danger'
                              }
                            />
                          </td>
                          <td className="px-4 py-2.5 text-right text-[#202124]">
                            {p.baselineCapacityK0 !== null &&
                            p.allocatedCountK !== null &&
                            p.capacityLossDueToQuotas !== null &&
                            p.capacityLossDueToQuotas > 0
                              ? MESSAGES.quotaCapacityLoss(
                                  p.baselineCapacityK0,
                                  p.allocatedCountK,
                                  p.capacityLossDueToQuotas,
                                )
                              : `${p.metrics.allocatedCount}`}
                          </td>
                          <td className="px-4 py-2.5 text-right text-[#5F6368]">
                            {p.solveTimeMs !== null ? `${p.solveTimeMs} ms` : FORM_LABELS.notApplicable}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                <KpiTable
                  columns={comparison.plans.map((p) => ({
                    id: String(p.planId),
                    label: `#${p.planId} · ${p.planName}`,
                    metrics: p.metrics,
                  }))}
                />
              </section>

              {activeDiff && (
                <section className="space-y-3">
                  <div className="flex flex-wrap items-end justify-between gap-3">
                    <div className="flex flex-wrap items-center gap-3">
                      <h2 className="text-base font-medium text-[#202124]">
                        {SECTION_TITLES.statusChanges}
                      </h2>
                      <div className="flex flex-wrap gap-2">
                        {comparison.diffsAgainstBaseline.map((d) => (
                          <button
                            key={d.targetPlanId}
                            type="button"
                            onClick={() => setActiveDiffTargetId(d.targetPlanId)}
                            className={`rounded-full px-3 py-1 text-xs font-medium cursor-pointer ${
                              activeDiff.targetPlanId === d.targetPlanId
                                ? 'border border-[#1A73E8] bg-[#E8F0FE] text-[#1A73E8]'
                                : 'border border-[#DADCE0] bg-white text-[#5F6368] hover:bg-[#F1F3F4]'
                            }`}
                          >
                            {`#${d.baselinePlanId} → #${d.targetPlanId} (${d.targetPlanName})`}
                          </button>
                        ))}
                      </div>
                    </div>

                    <div className="flex flex-wrap items-end gap-2">
                      <div className="w-52">
                        <TextInput
                          id="compare-change-search"
                          label={FORM_LABELS.search}
                          placeholder="Tìm mã SV, họ tên..."
                          value={changeSearch}
                          onChange={(e) => setChangeSearch(e.target.value)}
                        />
                      </div>
                      <div className="w-48">
                        <SelectInput
                          id="transition-filter"
                          label={FORM_LABELS.transitionFilter}
                          value={transitionFilter}
                          onChange={(e) => setTransitionFilter(e.target.value)}
                          options={[
                            { value: '', label: FORM_LABELS.all },
                            { value: 'GAINED_SEAT', label: ENUM_LABELS.transitionType.GAINED_SEAT },
                            { value: 'LOST_SEAT', label: ENUM_LABELS.transitionType.LOST_SEAT },
                            { value: 'ROOM_CHANGED', label: ENUM_LABELS.transitionType.ROOM_CHANGED },
                          ]}
                        />
                      </div>
                    </div>
                  </div>

                  <div className="flex flex-wrap gap-3 rounded-lg border border-[#DADCE0] bg-[#F8FAFD] px-4 py-3 text-sm">
                    <StatusLabel
                      tone="success"
                      label={`${ENUM_LABELS.transitionType.GAINED_SEAT}: ${activeDiff.gainedSeatCount}`}
                    />
                    <StatusLabel
                      tone="danger"
                      label={`${ENUM_LABELS.transitionType.LOST_SEAT}: ${activeDiff.lostSeatCount}`}
                    />
                    <StatusLabel
                      tone="info"
                      label={`${ENUM_LABELS.transitionType.ROOM_CHANGED}: ${activeDiff.roomChangedCount}`}
                    />
                  </div>

                  <DataTable
                    columns={changeColumns}
                    rows={filteredChanges}
                    rowKey={(r) => r.applicationId}
                    emptyMessage={MESSAGES.emptyStatusChanges}
                  />
                </section>
              )}
            </>
          ) : null}
        </div>
      )}
    </div>
  );
}
