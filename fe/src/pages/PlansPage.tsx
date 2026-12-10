import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowRight, GitCompare, Pencil, Play, RefreshCw, Trash2 } from 'lucide-react';
import { AlertBanner } from '../components/AlertBanner';
import { Button } from '../components/Button';
import { ConfirmDeleteModal } from '../components/ConfirmDeleteModal';
import { DataTable, type TableColumn } from '../components/DataTable';
import { EmptyState } from '../components/EmptyState';
import { ErrorState } from '../components/ErrorState';
import { CheckboxInput, TextInput } from '../components/FormField';
import { PageHeader } from '../components/PageHeader';
import { StatusLabel } from '../components/StatusLabel';
import { WeightSliders } from '../components/WeightSliders';
import { APP_CONFIG } from '../config/app.config';
import { buildPlanAssignmentsPath, ROUTES } from '../config/routes.config';
import { formatPercent } from '../constants/kpis';
import {
  BUTTON_LABELS,
  ENUM_LABELS,
  FORM_LABELS,
  MODAL_TITLES,
  PAGE_TITLES,
  SECTION_TITLES,
} from '../constants/labels';
import { MESSAGES } from '../constants/messages';
import { TABLE_COLUMNS } from '../constants/tables';
import { usePeriod } from '../layouts/PeriodContext';
import { extractErrorMessage } from '../services/httpClient';
import { planService } from '../services/plan.service';
import type { PlanSummaryResponse, PolicyPreset } from '../types/plan.types';

interface PolicyFormState {
  planName: string;
  academicPct: number;
  hardshipPct: number;
  distancePct: number;
  freshmanPct: number;
  renewalPct: number;
  suitabilityPct: number;
  minFreshmanPct: number;
  minHardshipPct: number;
  enableSuitabilityTieBreaker: boolean;
  timeLimitSeconds: number;
}

const DEFAULT_POLICY_FORM: PolicyFormState = {
  planName: '',
  academicPct: 15,
  hardshipPct: 20,
  distancePct: 15,
  freshmanPct: 15,
  renewalPct: 15,
  suitabilityPct: 20,
  minFreshmanPct: 0,
  minHardshipPct: 0,
  enableSuitabilityTieBreaker: true,
  timeLimitSeconds: APP_CONFIG.defaultSolverTimeLimitSeconds,
};

export function PlansPage() {
  const navigate = useNavigate();
  const { selectedPeriodId, dataVersion } = usePeriod();

  const [presets, setPresets] = useState<PolicyPreset[]>([]);
  const [selectedPresetCode, setSelectedPresetCode] = useState<string>('');
  const [form, setForm] = useState<PolicyFormState>(DEFAULT_POLICY_FORM);

  const [plans, setPlans] = useState<PlanSummaryResponse[]>([]);
  const [loadingPlans, setLoadingPlans] = useState(false);
  const [plansError, setPlansError] = useState<{ message: string; details: string[] } | null>(null);

  const [solving, setSolving] = useState(false);
  const [solveError, setSolveError] = useState<{ message: string; details: string[] } | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [deleteTarget, setDeleteTarget] = useState<PlanSummaryResponse | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const applyPreset = useCallback((preset: PolicyPreset) => {
    setSelectedPresetCode(preset.code);
    setForm((prev) => ({
      ...prev,
      planName: preset.name,
      academicPct: Math.round(preset.parameters.academicWeight * 10000) / 100,
      hardshipPct: Math.round(preset.parameters.hardshipWeight * 10000) / 100,
      distancePct: Math.round(preset.parameters.distanceWeight * 10000) / 100,
      freshmanPct: Math.round(preset.parameters.freshmanWeight * 10000) / 100,
      renewalPct: Math.round(preset.parameters.renewalWeight * 10000) / 100,
      suitabilityPct: Math.round(preset.parameters.suitabilityWeight * 10000) / 100,
      minFreshmanPct: Math.round(preset.parameters.minFreshmanRatio * 10000) / 100,
      minHardshipPct: Math.round(preset.parameters.minHardshipRatio * 10000) / 100,
    }));
  }, []);

  const loadPlanToForm = (plan: PlanSummaryResponse) => {
    setSelectedPresetCode('');
    setForm((prev) => ({
      ...prev,
      planName: `${plan.planName} (chỉnh sửa)`,
      academicPct: Math.round(plan.academicWeight * 10000) / 100,
      hardshipPct: Math.round(plan.hardshipWeight * 10000) / 100,
      distancePct: Math.round(plan.distanceWeight * 10000) / 100,
      freshmanPct: Math.round(plan.freshmanWeight * 10000) / 100,
      renewalPct: Math.round(plan.renewalWeight * 10000) / 100,
      suitabilityPct: Math.round(plan.suitabilityWeight * 10000) / 100,
      minFreshmanPct: Math.round(plan.minFreshmanRatio * 10000) / 100,
      minHardshipPct: Math.round(plan.minHardshipRatio * 10000) / 100,
    }));
    setNotice(`Đã nạp tham số của phương án #${plan.planId} lên biểu mẫu để chỉnh sửa và chạy lại.`);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  useEffect(() => {
    let active = true;
    planService
      .listPresets()
      .then((list) => {
        if (!active) return;
        setPresets(list);
        const balanced = list.find((p) => p.code === 'BALANCED') ?? list[0];
        if (balanced) {
          applyPreset(balanced);
        }
      })
      .catch(() => {
        // Fallback to manual weights
      });
    return () => {
      active = false;
    };
  }, [applyPreset]);

  const loadPlans = useCallback(async () => {
    if (selectedPeriodId === null) {
      setPlans([]);
      return;
    }
    setLoadingPlans(true);
    setPlansError(null);
    try {
      const list = await planService.listPlans(selectedPeriodId);
      setPlans(list);
    } catch (err) {
      setPlansError(extractErrorMessage(err));
    } finally {
      setLoadingPlans(false);
    }
  }, [selectedPeriodId]);

  useEffect(() => {
    void loadPlans();
  }, [loadPlans, dataVersion]);

  const weightSumPct = useMemo(
    () =>
      Number(
        (
          form.academicPct +
          form.hardshipPct +
          form.distancePct +
          form.freshmanPct +
          form.renewalPct +
          form.suitabilityPct
        ).toFixed(2),
      ),
    [form],
  );

  const isWeightSumValid = Math.abs(weightSumPct - 100) <= 0.01;

  const handleSolve = async (event: FormEvent) => {
    event.preventDefault();
    if (selectedPeriodId === null) return;
    setSolveError(null);
    setNotice(null);

    if (!isWeightSumValid) {
      setSolveError({ message: MESSAGES.weightSumInvalid, details: [] });
      return;
    }

    setSolving(true);
    try {
      const created = await planService.solvePlan(selectedPeriodId, {
        planName: form.planName.trim(),
        academicWeight: form.academicPct / 100,
        hardshipWeight: form.hardshipPct / 100,
        distanceWeight: form.distancePct / 100,
        freshmanWeight: form.freshmanPct / 100,
        renewalWeight: form.renewalPct / 100,
        suitabilityWeight: form.suitabilityPct / 100,
        minFreshmanRatio: form.minFreshmanPct / 100,
        minHardshipRatio: form.minHardshipPct / 100,
        enableSuitabilityTieBreaker: form.enableSuitabilityTieBreaker,
        timeLimitSeconds: form.timeLimitSeconds,
      });
      await loadPlans();
      const quotaInfo =
        created.baselineCapacityK0 !== null &&
        created.allocatedCountK !== null &&
        created.capacityLossDueToQuotas !== null &&
        created.capacityLossDueToQuotas > 0
          ? ` · ${MESSAGES.quotaCapacityLoss(
              created.baselineCapacityK0,
              created.allocatedCountK,
              created.capacityLossDueToQuotas,
            )}`
          : '';
      setNotice(`${MESSAGES.solveSuccess} (#${created.planId} · ${created.solverStatus}${quotaInfo})`);
    } catch (err) {
      setSolveError(extractErrorMessage(err));
    } finally {
      setSolving(false);
    }
  };

  const handleDeletePlan = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setDeleteError(null);
    try {
      await planService.deletePlan(deleteTarget.planId);
      setDeleteTarget(null);
      setNotice(`${MESSAGES.deletePlanSuccess} (#${deleteTarget.planId} · ${deleteTarget.planName})`);
      await loadPlans();
    } catch (err) {
      setDeleteError(extractErrorMessage(err).message);
    } finally {
      setDeleting(false);
    }
  };

  const planColumns: readonly TableColumn<PlanSummaryResponse>[] = [
    {
      key: 'name',
      header: TABLE_COLUMNS.plans.planName,
      render: (p) => (
        <div>
          <div className="font-medium text-[#202124]">
            #{p.planId} · {p.planName}
          </div>
          {p.solverNote && <div className="mt-0.5 text-xs text-[#5F6368]">{p.solverNote}</div>}
        </div>
      ),
    },
    {
      key: 'weights',
      header: TABLE_COLUMNS.plans.weights,
      render: (p) => (
        <span className="font-mono text-xs text-[#3C4043]">
          {`${Math.round(p.academicWeight * 100)}/${Math.round(p.hardshipWeight * 100)}/${Math.round(
            p.distanceWeight * 100,
          )}/${Math.round(p.freshmanWeight * 100)}/${Math.round(p.renewalWeight * 100)}/${Math.round(
            p.suitabilityWeight * 100,
          )}%`}
        </span>
      ),
    },
    {
      key: 'quotas',
      header: TABLE_COLUMNS.plans.quotas,
      render: (p) => `${formatPercent(p.minFreshmanRatio)} / ${formatPercent(p.minHardshipRatio)}`,
    },
    {
      key: 'capacity',
      header: TABLE_COLUMNS.plans.capacityImpact,
      align: 'right',
      render: (p) => {
        const k0 = p.baselineCapacityK0 ?? p.metrics.allocatedCount;
        const k = p.allocatedCountK ?? p.metrics.allocatedCount;
        const loss = p.capacityLossDueToQuotas ?? 0;
        return loss > 0 ? (
          <StatusLabel label={MESSAGES.quotaCapacityLoss(k0, k, loss)} tone="warning" />
        ) : (
          <span className="font-medium">
            {k} / {p.metrics.totalAvailableSlots}
          </span>
        );
      },
    },
    {
      key: 'solver',
      header: TABLE_COLUMNS.plans.solverStatus,
      render: (p) => (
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
      ),
    },
    {
      key: 'status',
      header: TABLE_COLUMNS.plans.status,
      render: (p) => (
        <StatusLabel
          label={ENUM_LABELS.planStatus[p.status]}
          tone={
            p.status === 'APPROVED'
              ? 'success'
              : p.status === 'DRAFT'
                ? 'info'
                : 'neutral'
          }
        />
      ),
    },
    {
      key: 'time',
      header: TABLE_COLUMNS.plans.solveTime,
      align: 'right',
      render: (p) => (p.solveTimeMs !== null ? `${p.solveTimeMs} ms` : FORM_LABELS.notApplicable),
    },
    {
      key: 'actions',
      header: TABLE_COLUMNS.plans.actions,
      align: 'right',
      render: (p) => (
        <div className="inline-flex items-center justify-end gap-1">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => navigate(buildPlanAssignmentsPath(p.planId))}
          >
            {BUTTON_LABELS.viewAssignments}
            <ArrowRight className="h-3.5 w-3.5" />
          </Button>
          <Button
            variant="ghost"
            size="sm"
            title="Nạp bộ trọng số của phương án này lên form để sửa và chạy lại"
            onClick={() => loadPlanToForm(p)}
          >
            <Pencil className="h-3.5 w-3.5" />
            {BUTTON_LABELS.edit}
          </Button>
          <Button
            variant="dangerGhost"
            size="sm"
            disabled={p.status === 'APPROVED'}
            title={
              p.status === 'APPROVED'
                ? 'Không thể xóa phương án đang ở trạng thái Đã phê duyệt'
                : 'Xóa phương án'
            }
            onClick={() => {
              setDeleteError(null);
              setDeleteTarget(p);
            }}
          >
            <Trash2 className="h-3.5 w-3.5" />
            {BUTTON_LABELS.delete}
          </Button>
        </div>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title={PAGE_TITLES.plans}
        actions={
          <>
            <Button variant="secondary" onClick={() => navigate(ROUTES.compare)}>
              <GitCompare className="h-4 w-4" />
              {BUTTON_LABELS.compareSelected}
            </Button>
            <Button variant="secondary" onClick={() => void loadPlans()} disabled={loadingPlans}>
              <RefreshCw className="h-4 w-4" />
              {BUTTON_LABELS.refresh}
            </Button>
          </>
        }
      />

      {selectedPeriodId === null ? (
        <EmptyState message={MESSAGES.noPeriodSelected} />
      ) : (
        <div className="space-y-6">
          {notice && (
            <AlertBanner tone="success" message={notice} onDismiss={() => setNotice(null)} />
          )}

          <section className="rounded-lg border border-[#DADCE0] bg-white p-5 shadow-2xs">
            <h2 className="mb-4 text-base font-medium text-[#202124]">{SECTION_TITLES.policySetup}</h2>

            {presets.length > 0 && (
              <div className="mb-4 flex flex-wrap gap-2">
                {presets.map((preset) => {
                  const active = selectedPresetCode === preset.code;
                  return (
                    <button
                      key={preset.code}
                      type="button"
                      title={preset.description}
                      onClick={() => applyPreset(preset)}
                      className={`rounded-full px-3.5 py-1.5 text-xs font-medium transition-colors cursor-pointer ${
                        active
                          ? 'border border-[#1A73E8] bg-[#E8F0FE] text-[#1A73E8]'
                          : 'border border-[#DADCE0] bg-white text-[#202124] hover:bg-[#F1F3F4]'
                      }`}
                    >
                      {preset.name}
                    </button>
                  );
                })}
              </div>
            )}

            <form onSubmit={handleSolve} className="space-y-4">
              {solveError && (
                <ErrorState message={solveError.message} details={solveError.details} />
              )}

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                <TextInput
                  id="plan-name"
                  label={FORM_LABELS.planName}
                  value={form.planName}
                  onChange={(e) => setForm({ ...form, planName: e.target.value })}
                  required
                />
                <TextInput
                  id="min-freshman"
                  label={FORM_LABELS.minFreshmanRatio}
                  type="number"
                  min={0}
                  max={100}
                  step={1}
                  value={form.minFreshmanPct}
                  onChange={(e) => setForm({ ...form, minFreshmanPct: Number(e.target.value) })}
                />
                <TextInput
                  id="min-hardship"
                  label={FORM_LABELS.minHardshipRatio}
                  type="number"
                  min={0}
                  max={100}
                  step={1}
                  value={form.minHardshipPct}
                  onChange={(e) => setForm({ ...form, minHardshipPct: Number(e.target.value) })}
                />
              </div>

              <WeightSliders
                idPrefix="plan-w"
                values={{
                  academicPct: form.academicPct,
                  hardshipPct: form.hardshipPct,
                  distancePct: form.distancePct,
                  freshmanPct: form.freshmanPct,
                  renewalPct: form.renewalPct,
                  suitabilityPct: form.suitabilityPct,
                }}
                onChange={(next) => {
                  setSelectedPresetCode('');
                  setForm((prev) => ({ ...prev, ...next }));
                }}
              />

              <div className="flex flex-wrap items-end justify-between gap-4 border-t border-[#ECEFF1] pt-4">
                <div className="flex flex-wrap items-end gap-5">
                  <div className="w-44">
                    <TextInput
                      id="solver-time-limit"
                      label={FORM_LABELS.timeLimitSeconds}
                      type="number"
                      min={1}
                      max={300}
                      value={form.timeLimitSeconds}
                      onChange={(e) => setForm({ ...form, timeLimitSeconds: Number(e.target.value) })}
                    />
                  </div>
                  <div className="pb-2">
                    <CheckboxInput
                      id="tie-breaker"
                      label={FORM_LABELS.enableSuitabilityTieBreaker}
                      checked={form.enableSuitabilityTieBreaker}
                      onChange={(e) =>
                        setForm({ ...form, enableSuitabilityTieBreaker: e.target.checked })
                      }
                    />
                  </div>
                </div>

                <Button variant="primary" type="submit" disabled={solving || !isWeightSumValid}>
                  <Play className="h-4 w-4" />
                  {solving ? BUTTON_LABELS.solving : BUTTON_LABELS.solvePlan}
                </Button>
              </div>
            </form>
          </section>

          <section>
            <h2 className="mb-3 text-base font-medium text-[#202124]">
              {SECTION_TITLES.savedPlans} ({plans.length})
            </h2>
            <DataTable
              columns={planColumns}
              rows={plans}
              rowKey={(p) => p.planId}
              loading={loadingPlans}
              error={plansError}
              onRetry={() => void loadPlans()}
              emptyMessage={MESSAGES.emptyPlans}
            />
          </section>
        </div>
      )}

      <ConfirmDeleteModal
        open={deleteTarget !== null}
        title={MODAL_TITLES.deletePlan}
        targetName={deleteTarget ? `#${deleteTarget.planId} · ${deleteTarget.planName}` : ''}
        description={MESSAGES.deletePlanConfirm}
        loading={deleting}
        error={deleteError}
        onCancel={() => setDeleteTarget(null)}
        onConfirm={() => void handleDeletePlan()}
      />
    </div>
  );
}
