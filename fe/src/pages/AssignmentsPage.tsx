import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { CheckCircle2, Download, HelpCircle, RefreshCw } from 'lucide-react';
import { AlertBanner } from '../components/AlertBanner';
import { Button } from '../components/Button';
import { DataTable, type TableColumn } from '../components/DataTable';
import { EmptyState } from '../components/EmptyState';
import { ErrorState } from '../components/ErrorState';
import { CheckboxInput, SelectInput, TextInput } from '../components/FormField';
import { KpiTable } from '../components/KpiTable';
import { Modal } from '../components/Modal';
import { PageHeader } from '../components/PageHeader';
import { Skeleton } from '../components/Skeleton';
import { StatusLabel } from '../components/StatusLabel';
import { Tabs, type TabItem } from '../components/Tabs';
import { buildPlanAssignmentsPath } from '../config/routes.config';
import { formatCurrency, formatPercent, formatScore } from '../constants/kpis';
import {
  BUTTON_LABELS,
  ENUM_LABELS,
  FORM_LABELS,
  MODAL_TITLES,
  PAGE_TITLES,
  SECTION_TITLES,
  TAB_LABELS,
} from '../constants/labels';
import { MESSAGES } from '../constants/messages';
import { TABLE_COLUMNS } from '../constants/tables';
import { useDebounce } from '../hooks/useDebounce';
import { usePeriod } from '../layouts/PeriodContext';
import { assignmentService } from '../services/assignment.service';
import { extractErrorMessage } from '../services/httpClient';
import { inputService } from '../services/input.service';
import { planService } from '../services/plan.service';
import type {
  ApplicationExplanationResponse,
  AssignmentRowResponse,
  PlanAssignmentsResponse,
  RoomAllocationGroup,
} from '../types/assignment.types';
import type { ApplicationType, BuildingDto, Gender } from '../types/input.types';
import type { ExportScope, PlanSummaryResponse } from '../types/plan.types';

type AssignmentViewTab = 'byRoom' | 'allocated' | 'waitlisted';

export function AssignmentsPage() {
  const { planId: routePlanIdParam } = useParams();
  const navigate = useNavigate();
  const { selectedPeriodId, dataVersion, bumpDataVersion } = usePeriod();

  const routePlanId = routePlanIdParam ? Number(routePlanIdParam) : null;

  const [plans, setPlans] = useState<PlanSummaryResponse[]>([]);
  const [buildings, setBuildings] = useState<BuildingDto[]>([]);
  const [selectedPlanId, setSelectedPlanId] = useState<number | null>(
    routePlanId && Number.isFinite(routePlanId) ? routePlanId : null,
  );
  const [planDetail, setPlanDetail] = useState<PlanSummaryResponse | null>(null);
  const [assignmentsData, setAssignmentsData] = useState<PlanAssignmentsResponse | null>(null);

  const [loadingPlans, setLoadingPlans] = useState(false);
  const [loadingData, setLoadingData] = useState(false);
  const [error, setError] = useState<{ message: string; details: string[] } | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [activeTab, setActiveTab] = useState<AssignmentViewTab>('byRoom');
  const [filterBuildingId, setFilterBuildingId] = useState('');
  const [filterGender, setFilterGender] = useState('');
  const [filterAppType, setFilterAppType] = useState('');
  const [filterSearch, setFilterSearch] = useState('');
  const debouncedSearch = useDebounce(filterSearch, 300);

  const [approveModalOpen, setApproveModalOpen] = useState(false);
  const [confirmFeasible, setConfirmFeasible] = useState(false);
  const [approving, setApproving] = useState(false);
  const [approveError, setApproveError] = useState<{ message: string; details: string[] } | null>(
    null,
  );
  const [exportingScope, setExportingScope] = useState<ExportScope | null>(null);

  const [explainOpen, setExplainOpen] = useState(false);
  const [explainLoading, setExplainLoading] = useState(false);
  const [explainError, setExplainError] = useState<{ message: string; details: string[] } | null>(
    null,
  );
  const [explainData, setExplainData] = useState<ApplicationExplanationResponse | null>(null);

  useEffect(() => {
    if (routePlanId && Number.isFinite(routePlanId)) {
      setSelectedPlanId(routePlanId);
    }
  }, [routePlanId]);

  const loadPlansAndBuildings = useCallback(async () => {
    if (selectedPeriodId === null) {
      setPlans([]);
      setSelectedPlanId(null);
      setPlanDetail(null);
      setAssignmentsData(null);
      return;
    }
    setLoadingPlans(true);
    try {
      const [planList, buildingList] = await Promise.all([
        planService.listPlans(selectedPeriodId),
        inputService.listBuildings(),
      ]);
      setPlans(planList);
      setBuildings(buildingList);
      setSelectedPlanId((current) => {
        if (current && planList.some((p) => p.planId === current)) {
          return current;
        }
        return planList[0]?.planId ?? null;
      });
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoadingPlans(false);
    }
  }, [selectedPeriodId]);

  useEffect(() => {
    void loadPlansAndBuildings();
  }, [loadPlansAndBuildings, dataVersion]);

  const loadPlanContent = useCallback(async () => {
    if (selectedPlanId === null) {
      setPlanDetail(null);
      setAssignmentsData(null);
      return;
    }
    setLoadingData(true);
    setError(null);
    try {
      const allocatedOnly =
        activeTab === 'allocated' ? true : activeTab === 'waitlisted' ? false : undefined;
      const [detail, asgs] = await Promise.all([
        planService.getPlanDetail(selectedPlanId),
        assignmentService.getPlanAssignments(selectedPlanId, {
          allocatedOnly,
          buildingId: filterBuildingId ? Number(filterBuildingId) : undefined,
          gender: (filterGender as Gender) || undefined,
          applicationType: (filterAppType as ApplicationType) || undefined,
          search: debouncedSearch.trim() || undefined,
        }),
      ]);
      setPlanDetail(detail);
      setAssignmentsData(asgs);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoadingData(false);
    }
  }, [selectedPlanId, activeTab, filterBuildingId, filterGender, filterAppType, debouncedSearch]);

  useEffect(() => {
    void loadPlanContent();
  }, [loadPlanContent]);

  const handleSelectPlan = (planId: number) => {
    setSelectedPlanId(planId);
    setNotice(null);
    navigate(buildPlanAssignmentsPath(planId), { replace: true });
  };

  const handleOpenExplain = async (applicationId: number) => {
    if (selectedPlanId === null) return;
    setExplainOpen(true);
    setExplainLoading(true);
    setExplainError(null);
    setExplainData(null);
    try {
      const data = await assignmentService.explainApplication(selectedPlanId, applicationId);
      setExplainData(data);
    } catch (err) {
      setExplainError(extractErrorMessage(err));
    } finally {
      setExplainLoading(false);
    }
  };

  const handleApprove = async () => {
    if (!planDetail) return;
    setApproving(true);
    setApproveError(null);
    setNotice(null);
    try {
      const updated = await planService.approvePlan(planDetail.planId, confirmFeasible);
      setPlanDetail(updated);
      setApproveModalOpen(false);
      setConfirmFeasible(false);
      setNotice(`${MESSAGES.approveSuccess} (#${updated.planId} · ${updated.planName})`);
      bumpDataVersion();
      await loadPlansAndBuildings();
    } catch (err) {
      setApproveError(extractErrorMessage(err));
    } finally {
      setApproving(false);
    }
  };

  const handleExport = async (scope: ExportScope) => {
    if (selectedPlanId === null) return;
    setExportingScope(scope);
    setError(null);
    try {
      await planService.exportPlanCsv(selectedPlanId, scope);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setExportingScope(null);
    }
  };

  const canApprove =
    planDetail !== null &&
    planDetail.status !== 'APPROVED' &&
    (planDetail.solverStatus === 'OPTIMAL' || planDetail.solverStatus === 'FEASIBLE');

  const filteredRoomGroups = useMemo(() => {
    const groups = assignmentsData?.roomGroups ?? [];
    const q = debouncedSearch.trim().toLowerCase();
    return groups.filter((g) => {
      if (filterAppType) {
        const hasType = g.occupants.some((o) => o.applicationType === filterAppType);
        if (!hasType) return false;
      }
      if (q) {
        const roomLabel = `${g.buildingName} ${g.roomNumber}`.toLowerCase();
        const matchesRoom = roomLabel.includes(q);
        const matchesOccupant = g.occupants.some(
          (o) => o.studentId.toLowerCase().includes(q) || o.fullName.toLowerCase().includes(q),
        );
        if (!matchesRoom && !matchesOccupant) return false;
      }
      return true;
    });
  }, [assignmentsData?.roomGroups, debouncedSearch, filterAppType]);

  const tabs: readonly TabItem<AssignmentViewTab>[] = useMemo(
    () => [
      {
        key: 'byRoom',
        label: TAB_LABELS.assignments.byRoom,
        count: filteredRoomGroups.length,
      },
      {
        key: 'allocated',
        label: TAB_LABELS.assignments.allocated,
        count: assignmentsData?.allocatedCount,
      },
      {
        key: 'waitlisted',
        label: TAB_LABELS.assignments.waitlisted,
        count: assignmentsData?.waitlistedCount,
      },
    ],
    [assignmentsData, filteredRoomGroups.length],
  );

  const assignmentColumns: readonly TableColumn<AssignmentRowResponse>[] = [
    {
      key: 'student',
      header: TABLE_COLUMNS.assignments.student,
      render: (r) => (
        <div>
          <div className="font-medium text-[#202124]">{r.fullName}</div>
          <div className="text-xs text-[#5F6368]">
            {r.studentId} · {ENUM_LABELS.gender[r.gender]} ·{' '}
            {ENUM_LABELS.economicStatus[r.economicStatus]}
          </div>
        </div>
      ),
    },
    {
      key: 'type',
      header: TABLE_COLUMNS.assignments.type,
      render: (r) => ENUM_LABELS.applicationType[r.applicationType],
    },
    {
      key: 'room',
      header: TABLE_COLUMNS.assignments.room,
      render: (r) =>
        r.allocated && r.buildingName && r.roomNumber
          ? `${r.buildingName} - ${r.roomNumber}`
          : FORM_LABELS.notApplicable,
    },
    {
      key: 'price',
      header: TABLE_COLUMNS.assignments.monthlyPrice,
      align: 'right',
      render: (r) => formatCurrency(r.roomMonthlyPrice),
    },
    {
      key: 'priority',
      header: TABLE_COLUMNS.assignments.priorityScore,
      align: 'right',
      render: (r) => formatScore(r.priorityScore),
    },
    {
      key: 'suitability',
      header: TABLE_COLUMNS.assignments.suitabilityScore,
      align: 'right',
      render: (r) => formatScore(r.suitabilityScore),
    },
    {
      key: 'status',
      header: TABLE_COLUMNS.assignments.status,
      render: (r) => (
        <StatusLabel
          label={
            r.allocated
              ? ENUM_LABELS.allocationResult.allocated
              : ENUM_LABELS.allocationResult.waitlisted
          }
          tone={r.allocated ? 'success' : 'neutral'}
        />
      ),
    },
    {
      key: 'actions',
      header: TABLE_COLUMNS.assignments.actions,
      align: 'right',
      render: (r) => (
        <Button
          variant="secondary"
          size="sm"
          onClick={() => void handleOpenExplain(r.applicationId)}
        >
          <HelpCircle className="h-3.5 w-3.5" />
          {BUTTON_LABELS.explain}
        </Button>
      ),
    },
  ];

  const roomGroupColumns: readonly TableColumn<RoomAllocationGroup>[] = [
    {
      key: 'room',
      header: TABLE_COLUMNS.roomGroups.room,
      render: (g) => {
        const tags: string[] = [];
        if (g.hasAirConditioner) tags.push('Điều hòa');
        if (g.isAccessible) tags.push('Dễ tiếp cận');
        return (
          <div>
            <div className="font-medium text-[#202124]">
              {g.buildingName} - {g.roomNumber}
            </div>
            {tags.length > 0 && <div className="text-xs text-[#5F6368]">{tags.join(' · ')}</div>}
          </div>
        );
      },
    },
    {
      key: 'gender',
      header: TABLE_COLUMNS.roomGroups.genderType,
      render: (g) => ENUM_LABELS.gender[g.genderType],
    },
    {
      key: 'occupancy',
      header: TABLE_COLUMNS.roomGroups.occupancy,
      render: (g) => {
        const pct =
          g.availableSlots > 0 ? Math.min(100, Math.round((g.allocatedCount / g.availableSlots) * 100)) : 0;
        return (
          <div className="min-w-[120px] space-y-1">
            <div className="flex justify-between text-xs">
              <span className="font-medium text-[#202124]">
                {g.allocatedCount} / {g.availableSlots}
              </span>
              <span className="text-[#5F6368]">SC {g.capacity}</span>
            </div>
            <div className="h-1.5 w-full overflow-hidden rounded-full bg-[#E8EAED]">
              <div
                style={{ width: `${pct}%` }}
                className={`h-full rounded-full ${pct >= 100 ? 'bg-[#1E8E3E]' : 'bg-[#1A73E8]'}`}
              />
            </div>
          </div>
        );
      },
    },
    {
      key: 'reserved',
      header: TABLE_COLUMNS.roomGroups.reserved,
      align: 'right',
      render: (g) => g.reservedSlots,
    },
    {
      key: 'price',
      header: TABLE_COLUMNS.roomGroups.monthlyPrice,
      align: 'right',
      render: (g) => formatCurrency(g.monthlyPrice),
    },
    {
      key: 'occupants',
      header: TABLE_COLUMNS.roomGroups.occupants,
      render: (g) =>
        g.occupants.length === 0 ? (
          <span className="text-xs text-[#5F6368]">{FORM_LABELS.notApplicable}</span>
        ) : (
          <div className="flex flex-wrap gap-1.5">
            {g.occupants.map((occ) => (
              <button
                key={occ.applicationId}
                type="button"
                onClick={() => void handleOpenExplain(occ.applicationId)}
                className="rounded-full border border-[#DADCE0] bg-[#F8FAFD] px-2.5 py-0.5 text-xs text-[#202124] hover:border-[#1A73E8] hover:text-[#1A73E8] cursor-pointer"
              >
                {occ.studentId} · {occ.fullName}
              </button>
            ))}
          </div>
        ),
    },
  ];

  return (
    <div>
      <PageHeader
        title={PAGE_TITLES.assignments}
        actions={
          <>
            <Button
              variant="secondary"
              disabled={selectedPlanId === null || exportingScope !== null}
              onClick={() => void handleExport('PUBLIC')}
            >
              <Download className="h-4 w-4" />
              {BUTTON_LABELS.exportPublic}
            </Button>
            <Button
              variant="secondary"
              disabled={selectedPlanId === null || exportingScope !== null}
              onClick={() => void handleExport('INTERNAL')}
            >
              <Download className="h-4 w-4" />
              {BUTTON_LABELS.exportInternal}
            </Button>
            <Button
              variant="primary"
              disabled={!canApprove}
              onClick={() => {
                setApproveError(null);
                setConfirmFeasible(false);
                setApproveModalOpen(true);
              }}
            >
              <CheckCircle2 className="h-4 w-4" />
              {BUTTON_LABELS.approvePlan}
            </Button>
          </>
        }
      />

      {selectedPeriodId === null ? (
        <EmptyState message={MESSAGES.noPeriodSelected} />
      ) : loadingPlans ? (
        <Skeleton rows={5} />
      ) : plans.length === 0 ? (
        <EmptyState message={MESSAGES.emptyPlans} />
      ) : (
        <div className="space-y-6">
          {notice && (
            <AlertBanner tone="success" message={notice} onDismiss={() => setNotice(null)} />
          )}

          <div className="flex flex-wrap items-end justify-between gap-4 rounded-lg border border-[#DADCE0] bg-white p-4">
            <div className="w-full sm:w-80">
              <SelectInput
                id="assignment-plan-select"
                label={FORM_LABELS.planSelector}
                value={selectedPlanId ? String(selectedPlanId) : ''}
                onChange={(e) => handleSelectPlan(Number(e.target.value))}
                options={plans.map((p) => ({
                  value: String(p.planId),
                  label: `#${p.planId} · ${p.planName} (${ENUM_LABELS.planStatus[p.status]})`,
                }))}
              />
            </div>

            {planDetail && (
              <div className="flex flex-wrap items-center gap-2">
                <StatusLabel
                  label={ENUM_LABELS.planStatus[planDetail.status]}
                  tone={
                    planDetail.status === 'APPROVED'
                      ? 'success'
                      : planDetail.status === 'DRAFT'
                        ? 'info'
                        : 'neutral'
                  }
                />
                <StatusLabel
                  label={ENUM_LABELS.solverStatus[planDetail.solverStatus]}
                  tone={
                    planDetail.solverStatus === 'OPTIMAL'
                      ? 'success'
                      : planDetail.solverStatus === 'FEASIBLE'
                        ? 'warning'
                        : 'danger'
                  }
                />
                {planDetail.baselineCapacityK0 !== null &&
                  planDetail.allocatedCountK !== null &&
                  planDetail.capacityLossDueToQuotas !== null &&
                  planDetail.capacityLossDueToQuotas > 0 && (
                    <StatusLabel
                      tone="warning"
                      label={MESSAGES.quotaCapacityLoss(
                        planDetail.baselineCapacityK0,
                        planDetail.allocatedCountK,
                        planDetail.capacityLossDueToQuotas,
                      )}
                    />
                  )}
                <Button variant="secondary" size="sm" onClick={() => void loadPlanContent()}>
                  <RefreshCw className="h-3.5 w-3.5" />
                  {BUTTON_LABELS.refresh}
                </Button>
              </div>
            )}
          </div>

          {error && (
            <ErrorState
              message={error.message}
              details={error.details}
              onRetry={() => void loadPlanContent()}
            />
          )}

          {planDetail && (
            <section className="space-y-3">
              <h2 className="text-base font-medium text-[#202124]">{SECTION_TITLES.planMetrics}</h2>
              {planDetail.allocatedCountK === 0 && (
                <div className="rounded-md border border-[#DADCE0] bg-[#F8FAFD] px-4 py-2.5 text-sm text-[#202124]">
                  {MESSAGES.quotaZeroWarning}
                </div>
              )}
              <KpiTable
                columns={[
                  {
                    id: String(planDetail.planId),
                    label: `#${planDetail.planId} · ${planDetail.planName}`,
                    metrics: planDetail.metrics,
                  },
                ]}
              />
            </section>
          )}

          <section className="space-y-4">
            <Tabs items={tabs} activeKey={activeTab} onChange={setActiveTab} />

            <div className="grid grid-cols-1 gap-3 rounded-lg border border-[#DADCE0] bg-[#F8FAFD] p-4 sm:grid-cols-2 lg:grid-cols-5">
              <SelectInput
                id="asg-building"
                label={FORM_LABELS.building}
                value={filterBuildingId}
                onChange={(e) => setFilterBuildingId(e.target.value)}
                options={[
                  { value: '', label: FORM_LABELS.all },
                  ...buildings.map((b) => ({
                    value: String(b.buildingId),
                    label: b.buildingName,
                  })),
                ]}
              />
              <SelectInput
                id="asg-gender"
                label={FORM_LABELS.gender}
                value={filterGender}
                onChange={(e) => setFilterGender(e.target.value)}
                options={[
                  { value: '', label: FORM_LABELS.all },
                  { value: 'MALE', label: ENUM_LABELS.gender.MALE },
                  { value: 'FEMALE', label: ENUM_LABELS.gender.FEMALE },
                ]}
              />
              <SelectInput
                id="asg-type"
                label={FORM_LABELS.applicationType}
                value={filterAppType}
                onChange={(e) => setFilterAppType(e.target.value)}
                options={[
                  { value: '', label: FORM_LABELS.all },
                  { value: 'NEW', label: ENUM_LABELS.applicationType.NEW },
                  { value: 'RENEWAL', label: ENUM_LABELS.applicationType.RENEWAL },
                  { value: 'TRANSFER', label: ENUM_LABELS.applicationType.TRANSFER },
                ]}
              />
              <TextInput
                id="asg-search"
                label={FORM_LABELS.search}
                placeholder="Mã SV, họ tên, số phòng..."
                value={filterSearch}
                onChange={(e) => setFilterSearch(e.target.value)}
              />
              <div className="flex items-end">
                <Button
                  variant="secondary"
                  className="w-full"
                  onClick={() => {
                    setFilterBuildingId('');
                    setFilterGender('');
                    setFilterAppType('');
                    setFilterSearch('');
                  }}
                >
                  {BUTTON_LABELS.clearFilter}
                </Button>
              </div>
            </div>

            {activeTab === 'byRoom' ? (
              <DataTable
                columns={roomGroupColumns}
                rows={filteredRoomGroups}
                rowKey={(g) => g.roomId}
                loading={loadingData}
                emptyMessage={MESSAGES.emptyAssignments}
              />
            ) : (
              <DataTable
                columns={assignmentColumns}
                rows={assignmentsData?.assignments ?? []}
                rowKey={(r) => r.applicationId}
                loading={loadingData}
                emptyMessage={
                  activeTab === 'waitlisted' ? MESSAGES.emptyWaitlist : MESSAGES.emptyAssignments
                }
              />
            )}
          </section>
        </div>
      )}

      <Modal
        open={approveModalOpen}
        title={MODAL_TITLES.approvePlan}
        onClose={() => setApproveModalOpen(false)}
        footer={
          <>
            <Button
              variant="secondary"
              onClick={() => setApproveModalOpen(false)}
              disabled={approving}
            >
              {BUTTON_LABELS.cancel}
            </Button>
            <Button
              variant="primary"
              disabled={
                approving ||
                (planDetail?.solverStatus === 'FEASIBLE' && !confirmFeasible)
              }
              onClick={() => void handleApprove()}
            >
              {BUTTON_LABELS.confirmApprove}
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <p className="text-sm text-[#202124]">
            {planDetail?.solverStatus === 'FEASIBLE'
              ? MESSAGES.approveConfirmFeasible
              : MESSAGES.approveConfirmOptimal}
          </p>
          {planDetail?.solverStatus === 'FEASIBLE' && (
            <CheckboxInput
              id="confirm-feasible-checkbox"
              label={FORM_LABELS.confirmFeasibleCheckbox}
              checked={confirmFeasible}
              onChange={(e) => setConfirmFeasible(e.target.checked)}
            />
          )}
          {approveError && (
            <ErrorState message={approveError.message} details={approveError.details} />
          )}
        </div>
      </Modal>

      <Modal
        open={explainOpen}
        title={MODAL_TITLES.explainApplication}
        size="lg"
        onClose={() => setExplainOpen(false)}
        footer={
          <Button variant="secondary" onClick={() => setExplainOpen(false)}>
            {BUTTON_LABELS.close}
          </Button>
        }
      >
        {explainLoading ? (
          <Skeleton rows={5} />
        ) : explainError ? (
          <ErrorState message={explainError.message} details={explainError.details} />
        ) : explainData ? (
          <div className="space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#DADCE0] pb-3">
              <div>
                <div className="text-base font-medium text-[#202124]">
                  {explainData.studentId} · {explainData.fullName}
                </div>
                <div className="text-xs text-[#5F6368]">
                  {ENUM_LABELS.gender[explainData.gender]} ·{' '}
                  {ENUM_LABELS.applicationType[explainData.applicationType]} ·{' '}
                  {ENUM_LABELS.economicStatus[explainData.economicStatus]} ·{' '}
                  {formatCurrency(explainData.maxBudget)}
                </div>
              </div>
              <StatusLabel
                label={
                  explainData.allocated
                    ? ENUM_LABELS.allocationResult.allocated
                    : ENUM_LABELS.allocationResult.waitlisted
                }
                highlighted={explainData.allocated}
              />
            </div>

            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 text-sm">
              <div className="rounded-md border border-[#DADCE0] p-3">
                <div className="text-xs text-[#5F6368]">{TABLE_COLUMNS.assignments.priorityScore}</div>
                <div className="mt-1 font-medium text-[#202124]">
                  {formatScore(explainData.displayPriorityScore)}
                </div>
              </div>
              <div className="rounded-md border border-[#DADCE0] p-3">
                <div className="text-xs text-[#5F6368]">{TABLE_COLUMNS.assignments.suitabilityScore}</div>
                <div className="mt-1 font-medium text-[#202124]">
                  {formatScore(explainData.suitabilityScore)}
                </div>
              </div>
              <div className="rounded-md border border-[#DADCE0] p-3">
                <div className="text-xs text-[#5F6368]">{FORM_LABELS.qiScore}</div>
                <div className="mt-1 font-medium text-[#202124]">
                  {formatScore(explainData.qiScore)}
                </div>
              </div>
              <div className="rounded-md border border-[#DADCE0] p-3">
                <div className="text-xs text-[#5F6368]">{FORM_LABELS.objectiveContribution}</div>
                <div className="mt-1 font-medium text-[#202124]">
                  {formatScore(explainData.totalObjectiveContribution)}
                </div>
              </div>
            </div>

            <div>
              <h3 className="mb-2 text-sm font-medium text-[#202124]">
                {SECTION_TITLES.criteriaScores}
              </h3>
              <div className="overflow-x-auto rounded-lg border border-[#DADCE0]">
                <table className="w-full border-collapse text-sm">
                  <thead>
                    <tr className="border-b border-[#DADCE0] bg-[#F8FAFD]">
                      <th className="px-3 py-2 text-left text-xs font-medium text-[#5F6368]">
                        {TABLE_COLUMNS.explainCriteria.criterion}
                      </th>
                      <th className="px-3 py-2 text-right text-xs font-medium text-[#5F6368]">
                        {TABLE_COLUMNS.explainCriteria.rawScore}
                      </th>
                      <th className="px-3 py-2 text-right text-xs font-medium text-[#5F6368]">
                        {TABLE_COLUMNS.explainCriteria.weight}
                      </th>
                      <th className="px-3 py-2 text-right text-xs font-medium text-[#5F6368]">
                        {TABLE_COLUMNS.explainCriteria.contribution}
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#DADCE0]">
                    {explainData.criteriaBreakdown.map((item) => (
                      <tr key={item.criterion}>
                        <td className="px-3 py-2 text-[#202124]">
                          {ENUM_LABELS.criteria[item.criterion] ?? item.criterion}
                        </td>
                        <td className="px-3 py-2 text-right">{formatScore(item.rawScore)}</td>
                        <td className="px-3 py-2 text-right">{formatPercent(item.weight)}</td>
                        <td className="px-3 py-2 text-right font-medium">
                          {formatScore(item.weightedContribution)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            {explainData.assignedRoom && (
              <div className="space-y-2">
                <h3 className="text-sm font-medium text-[#202124]">
                  {SECTION_TITLES.assignedRoomInfo}: {explainData.assignedRoom.buildingName} -{' '}
                  {explainData.assignedRoom.roomNumber} ({formatCurrency(explainData.assignedRoom.monthlyPrice)})
                </h3>
                {explainData.assignedRoom.suitabilityBreakdown && (
                  <div className="overflow-x-auto rounded-lg border border-[#DADCE0]">
                    <table className="w-full border-collapse text-sm">
                      <thead>
                        <tr className="border-b border-[#DADCE0] bg-[#F8FAFD]">
                          <th className="px-3 py-2 text-left text-xs font-medium text-[#5F6368]">
                            {TABLE_COLUMNS.explainSuitability.component}
                          </th>
                          <th className="px-3 py-2 text-right text-xs font-medium text-[#5F6368]">
                            {TABLE_COLUMNS.explainSuitability.score}
                          </th>
                          <th className="px-3 py-2 text-right text-xs font-medium text-[#5F6368]">
                            {TABLE_COLUMNS.explainSuitability.weightUsed}
                          </th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-[#DADCE0]">
                        <tr>
                          <td className="px-3 py-2">{ENUM_LABELS.suitabilityComponents.location}</td>
                          <td className="px-3 py-2 text-right">
                            {formatScore(explainData.assignedRoom.suitabilityBreakdown.locationScore)}
                          </td>
                          <td className="px-3 py-2 text-right">
                            {formatPercent(explainData.assignedRoom.suitabilityBreakdown.locationWeightUsed)}
                          </td>
                        </tr>
                        <tr>
                          <td className="px-3 py-2">{ENUM_LABELS.suitabilityComponents.price}</td>
                          <td className="px-3 py-2 text-right">
                            {formatScore(explainData.assignedRoom.suitabilityBreakdown.priceScore)}
                          </td>
                          <td className="px-3 py-2 text-right">
                            {formatPercent(explainData.assignedRoom.suitabilityBreakdown.priceWeightUsed)}
                          </td>
                        </tr>
                        {explainData.assignedRoom.suitabilityBreakdown.capacityScore !== null && (
                          <tr>
                            <td className="px-3 py-2">{ENUM_LABELS.suitabilityComponents.capacity}</td>
                            <td className="px-3 py-2 text-right">
                              {formatScore(explainData.assignedRoom.suitabilityBreakdown.capacityScore)}
                            </td>
                            <td className="px-3 py-2 text-right">
                              {formatPercent(explainData.assignedRoom.suitabilityBreakdown.capacityWeightUsed)}
                            </td>
                          </tr>
                        )}
                        {explainData.assignedRoom.suitabilityBreakdown.airConditionerScore !== null && (
                          <tr>
                            <td className="px-3 py-2">{ENUM_LABELS.suitabilityComponents.airConditioner}</td>
                            <td className="px-3 py-2 text-right">
                              {formatScore(explainData.assignedRoom.suitabilityBreakdown.airConditionerScore)}
                            </td>
                            <td className="px-3 py-2 text-right">
                              {formatPercent(explainData.assignedRoom.suitabilityBreakdown.airConditionerWeightUsed)}
                            </td>
                          </tr>
                        )}
                        {explainData.assignedRoom.suitabilityBreakdown.residencyScore !== null && (
                          <tr>
                            <td className="px-3 py-2">{ENUM_LABELS.suitabilityComponents.residency}</td>
                            <td className="px-3 py-2 text-right">
                              {formatScore(explainData.assignedRoom.suitabilityBreakdown.residencyScore)}
                            </td>
                            <td className="px-3 py-2 text-right">
                              {formatPercent(explainData.assignedRoom.suitabilityBreakdown.residencyWeightUsed)}
                            </td>
                          </tr>
                        )}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            )}

            {explainData.waitlistAnalysis && (
              <div className="space-y-3 rounded-lg border border-[#DADCE0] bg-[#F8FAFD] p-4">
                <div className="flex items-center justify-between gap-2">
                  <h3 className="text-sm font-medium text-[#202124]">
                    {SECTION_TITLES.waitlistAnalysis}
                  </h3>
                  <StatusLabel
                    tone={
                      explainData.waitlistAnalysis.category === 'NO_FEASIBLE_ROOM'
                        ? 'danger'
                        : 'warning'
                    }
                    label={
                      ENUM_LABELS.waitlistCategory[explainData.waitlistAnalysis.category] ??
                      explainData.waitlistAnalysis.category
                    }
                  />
                </div>
                <p className="text-sm text-[#202124]">{explainData.waitlistAnalysis.summary}</p>
                {explainData.waitlistAnalysis.minAllocatedPriorityInFeasibleRooms !== null && (
                  <div className="text-xs text-[#5F6368]">
                    {FORM_LABELS.feasibleRoomsPriorityRange}:{' '}
                    {formatScore(explainData.waitlistAnalysis.minAllocatedPriorityInFeasibleRooms)} /{' '}
                    {formatScore(explainData.waitlistAnalysis.avgAllocatedPriorityInFeasibleRooms)}
                  </div>
                )}
                {Object.keys(explainData.waitlistAnalysis.hardConstraintRejectionCounts).length > 0 && (
                  <ul className="space-y-1 text-xs text-[#202124]">
                    {Object.entries(explainData.waitlistAnalysis.hardConstraintRejectionCounts).map(
                      ([key, count]) => (
                        <li key={key} className="flex items-center justify-between border-t border-[#DADCE0] pt-1">
                          <span>{ENUM_LABELS.rejectionReasons[key] ?? key}</span>
                          <span className="font-medium">{count}</span>
                        </li>
                      ),
                    )}
                  </ul>
                )}
              </div>
            )}
          </div>
        ) : null}
      </Modal>
    </div>
  );
}
