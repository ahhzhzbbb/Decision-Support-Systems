import { useCallback, useEffect, useState } from 'react';
import {
  AlertTriangle,
  BedDouble,
  CheckCircle2,
  Database,
  RefreshCw,
  Users,
} from 'lucide-react';
import { AlertBanner } from '../components/AlertBanner';
import { Button } from '../components/Button';
import { DataTable, type TableColumn } from '../components/DataTable';
import { EmptyState } from '../components/EmptyState';
import { ErrorState } from '../components/ErrorState';
import { TextInput } from '../components/FormField';
import { Modal } from '../components/Modal';
import { PageHeader } from '../components/PageHeader';
import { Skeleton } from '../components/Skeleton';
import { StatusLabel } from '../components/StatusLabel';
import { APP_CONFIG } from '../config/app.config';
import {
  BUTTON_LABELS,
  FORM_LABELS,
  MODAL_TITLES,
  OVERVIEW_LABELS,
  PAGE_TITLES,
  SECTION_TITLES,
} from '../constants/labels';
import { MESSAGES } from '../constants/messages';
import { TABLE_COLUMNS } from '../constants/tables';
import { usePeriod } from '../layouts/PeriodContext';
import { extractErrorMessage } from '../services/httpClient';
import { periodService } from '../services/period.service';
import type {
  InvalidApplicationRecord,
  PeriodOverviewResponse,
} from '../types/period.types';

interface GenderBalanceRow {
  key: string;
  group: string;
  supply: number;
  demand: number;
  deficit: number;
}

export function OverviewPage() {
  const {
    selectedPeriodId,
    loadingPeriods,
    periodsError,
    refreshPeriods,
    dataVersion,
    bumpDataVersion,
  } = usePeriod();

  const [overview, setOverview] = useState<PeriodOverviewResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<{ message: string; details: string[] } | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [seedModalMode, setSeedModalMode] = useState<'main-1200' | 'small-demo' | null>(null);
  const [seedInput, setSeedInput] = useState(String(APP_CONFIG.defaultSeedNumber));
  const [seeding, setSeeding] = useState(false);
  const [seedError, setSeedError] = useState<string | null>(null);

  const loadOverview = useCallback(async () => {
    if (selectedPeriodId === null) {
      setOverview(null);
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const data = await periodService.getOverview(selectedPeriodId);
      setOverview(data);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [selectedPeriodId]);

  useEffect(() => {
    void loadOverview();
  }, [loadOverview, dataVersion]);

  const handleConfirmSeed = async () => {
    if (!seedModalMode) return;
    setSeeding(true);
    setSeedError(null);
    setNotice(null);
    try {
      const parsedSeed = Number(seedInput);
      const summary =
        seedModalMode === 'main-1200'
          ? await periodService.seedMain1200(Number.isFinite(parsedSeed) ? parsedSeed : undefined)
          : await periodService.seedSmallDemo();
      setSeedModalMode(null);
      await refreshPeriods(summary.periodId);
      bumpDataVersion();
      setNotice(
        `${MESSAGES.seedSuccess} (${summary.dataset} · ${summary.roomCount} phòng · ${summary.availableSlots} chỗ khả dụng · ${summary.validApplications.toLocaleString('vi-VN')} hồ sơ hợp lệ)`,
      );
    } catch (err) {
      setSeedError(extractErrorMessage(err).message);
    } finally {
      setSeeding(false);
    }
  };

  const genderColumns: readonly TableColumn<GenderBalanceRow>[] = [
    {
      key: 'group',
      header: TABLE_COLUMNS.genderBalance.group,
      render: (row) => <span className="font-medium text-[#202124]">{row.group}</span>,
    },
    {
      key: 'supply',
      header: TABLE_COLUMNS.genderBalance.supply,
      align: 'right',
      render: (row) => row.supply.toLocaleString('vi-VN'),
    },
    {
      key: 'demand',
      header: TABLE_COLUMNS.genderBalance.demand,
      align: 'right',
      render: (row) => row.demand.toLocaleString('vi-VN'),
    },
    {
      key: 'ratio',
      header: 'Mức đáp ứng tối đa',
      render: (row) => {
        const pct = row.demand > 0 ? Math.min(100, Math.round((row.supply / row.demand) * 100)) : 100;
        return (
          <div className="flex items-center gap-2 min-w-[140px]">
            <div className="h-2 flex-1 overflow-hidden rounded-full bg-[#E8EAED]">
              <div
                style={{ width: `${pct}%` }}
                className={`h-full rounded-full ${
                  pct >= 100 ? 'bg-[#1E8E3E]' : pct >= 70 ? 'bg-[#1A73E8]' : 'bg-[#E37400]'
                }`}
              />
            </div>
            <span className="w-10 text-right text-xs font-medium text-[#5F6368]">{pct}%</span>
          </div>
        );
      },
    },
    {
      key: 'deficit',
      header: TABLE_COLUMNS.genderBalance.deficit,
      align: 'right',
      render: (row) => (
        <StatusLabel
          label={row.deficit > 0 ? `Thiếu ${row.deficit}` : 'Đủ chỗ'}
          tone={row.deficit > 0 ? 'warning' : 'success'}
        />
      ),
    },
  ];

  const invalidColumns: readonly TableColumn<InvalidApplicationRecord>[] = [
    { key: 'id', header: TABLE_COLUMNS.invalidApplications.applicationId, render: (r) => `#${r.applicationId}` },
    {
      key: 'studentId',
      header: TABLE_COLUMNS.invalidApplications.studentId,
      render: (r) => <span className="font-mono text-xs">{r.studentId}</span>,
    },
    { key: 'fullName', header: TABLE_COLUMNS.invalidApplications.fullName, render: (r) => r.fullName },
    {
      key: 'reasons',
      header: TABLE_COLUMNS.invalidApplications.reasons,
      render: (r) => <span className="text-[#A50E0E]">{r.reasons.join('; ')}</span>,
    },
  ];

  const genderRows: GenderBalanceRow[] = overview
    ? [
        {
          key: 'male',
          group: OVERVIEW_LABELS.maleRow,
          supply: overview.roomSupply.maleAvailableSlots,
          demand: overview.applicationDemand.maleValidCount,
          deficit: overview.maleDeficit,
        },
        {
          key: 'female',
          group: OVERVIEW_LABELS.femaleRow,
          supply: overview.roomSupply.femaleAvailableSlots,
          demand: overview.applicationDemand.femaleValidCount,
          deficit: overview.femaleDeficit,
        },
        {
          key: 'total',
          group: OVERVIEW_LABELS.totalRow,
          supply: overview.roomSupply.availableSlots,
          demand: overview.applicationDemand.validApplications,
          deficit: overview.overallDeficit,
        },
      ]
    : [];

  const demandGroups = overview
    ? [
        { label: OVERVIEW_LABELS.freshmanNew, count: overview.applicationDemand.freshmanNewCount, color: '#1A73E8' },
        { label: OVERVIEW_LABELS.continuingNew, count: overview.applicationDemand.continuingNewCount, color: '#00897B' },
        { label: OVERVIEW_LABELS.renewal, count: overview.applicationDemand.renewalCount, color: '#7B1FA2' },
        { label: OVERVIEW_LABELS.transfer, count: overview.applicationDemand.transferCount, color: '#E37400' },
      ]
    : [];

  return (
    <div>
      <PageHeader
        title={PAGE_TITLES.overview}
        actions={
          <>
            <Button
              variant="secondary"
              onClick={() => {
                setSeedError(null);
                setSeedModalMode('small-demo');
              }}
            >
              <Database className="h-4 w-4" />
              {BUTTON_LABELS.seedSmallDemo}
            </Button>
            <Button
              variant="primary"
              onClick={() => {
                setSeedError(null);
                setSeedModalMode('main-1200');
              }}
            >
              <Database className="h-4 w-4" />
              {BUTTON_LABELS.seedMain1200}
            </Button>
            <Button variant="secondary" onClick={() => void loadOverview()} disabled={loading}>
              <RefreshCw className="h-4 w-4" />
              {BUTTON_LABELS.refresh}
            </Button>
          </>
        }
      />

      {notice && (
        <AlertBanner
          tone="success"
          message={notice}
          onDismiss={() => setNotice(null)}
          className="mb-4"
        />
      )}

      {loadingPeriods || loading ? (
        <Skeleton rows={7} />
      ) : periodsError ? (
        <ErrorState
          message={periodsError.message}
          details={periodsError.details}
          onRetry={() => void refreshPeriods()}
        />
      ) : error ? (
        <ErrorState message={error.message} details={error.details} onRetry={() => void loadOverview()} />
      ) : !overview ? (
        <EmptyState
          message={MESSAGES.noPeriodSelected}
          action={
            <Button variant="primary" onClick={() => setSeedModalMode('main-1200')}>
              {BUTTON_LABELS.seedMain1200}
            </Button>
          }
        />
      ) : (
        <div className="space-y-6">
          {/* Top 4 Highlight KPI Cards */}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <SummaryCard
              icon={<BedDouble className="h-5 w-5 text-[#1A73E8]" />}
              iconBg="bg-[#E8F0FE]"
              label={OVERVIEW_LABELS.availableSlots}
              value={overview.roomSupply.availableSlots.toLocaleString('vi-VN')}
              subtext={`Thiết kế: ${overview.roomSupply.designCapacity} · Bảo trì: ${overview.roomSupply.maintenanceSlots} · Cam kết: ${overview.roomSupply.reservedSlots}`}
            />
            <SummaryCard
              icon={<Users className="h-5 w-5 text-[#00897B]" />}
              iconBg="bg-[#E0F2F1]"
              label={OVERVIEW_LABELS.validApplications}
              value={overview.applicationDemand.validApplications.toLocaleString('vi-VN')}
              subtext={`Tổng: ${overview.applicationDemand.totalApplications} · Không hợp lệ: ${overview.applicationDemand.invalidApplications}`}
            />
            <SummaryCard
              icon={
                <AlertTriangle
                  className={`h-5 w-5 ${
                    overview.overallDeficit > 0 ? 'text-[#E37400]' : 'text-[#1E8E3E]'
                  }`}
                />
              }
              iconBg={overview.overallDeficit > 0 ? 'bg-[#FEF7E0]' : 'bg-[#E6F4EA]'}
              label={OVERVIEW_LABELS.overallDeficit}
              value={overview.overallDeficit.toLocaleString('vi-VN')}
              subtext={`Nam thiếu ${overview.maleDeficit} · Nữ thiếu ${overview.femaleDeficit} · Cặp khả thi: ${overview.feasiblePairCount.toLocaleString('vi-VN')}`}
            />
            <SummaryCard
              icon={<CheckCircle2 className="h-5 w-5 text-[#1E8E3E]" />}
              iconBg="bg-[#E6F4EA]"
              label={OVERVIEW_LABELS.approvedPlan}
              value={overview.approvedPlanName ?? 'Chưa phê duyệt'}
              subtext={`Đã lưu ${overview.savedPlanCount} phương án · ${overview.academicYear} HK${overview.semester}`}
            />
          </div>

          {/* Period info bar */}
          <section className="rounded-lg border border-[#DADCE0] bg-white p-5">
            <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-base font-medium text-[#202124]">{SECTION_TITLES.periodInfo}</h2>
              {overview.approvedPlanName ? (
                <StatusLabel label={`Chính thức: ${overview.approvedPlanName}`} tone="success" />
              ) : (
                <StatusLabel label="Chưa phê duyệt phương án chính thức" tone="warning" />
              )}
            </div>
            <div className="grid grid-cols-1 gap-4 text-sm sm:grid-cols-2 lg:grid-cols-4">
              <MetricItem
                label={FORM_LABELS.academicYear}
                value={`${overview.academicYear} · HK${overview.semester}`}
              />
              <MetricItem
                label={OVERVIEW_LABELS.registrationWindow}
                value={`${overview.registrationStart} → ${overview.registrationEnd}`}
              />
              <MetricItem
                label={OVERVIEW_LABELS.stayWindow}
                value={`${overview.stayStart} → ${overview.stayEnd}`}
              />
              <MetricItem
                label={OVERVIEW_LABELS.noFeasibleRoom}
                value={`${overview.applicationDemand.noFeasibleRoomCount} hồ sơ`}
              />
            </div>
          </section>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <section className="rounded-lg border border-[#DADCE0] bg-white p-5">
              <h2 className="mb-4 text-base font-medium text-[#202124]">{SECTION_TITLES.roomSupply}</h2>
              <dl className="grid grid-cols-2 gap-x-4 gap-y-3 text-sm">
                <MetricItem label={OVERVIEW_LABELS.totalBuildings} value={overview.roomSupply.totalBuildings} />
                <MetricItem label={OVERVIEW_LABELS.totalRooms} value={overview.roomSupply.totalRooms} />
                <MetricItem label={OVERVIEW_LABELS.activeRooms} value={overview.roomSupply.activeRooms} />
                <MetricItem label={OVERVIEW_LABELS.maintenanceRooms} value={overview.roomSupply.maintenanceRooms} />
                <MetricItem label={OVERVIEW_LABELS.designCapacity} value={overview.roomSupply.designCapacity} />
                <MetricItem label={OVERVIEW_LABELS.maintenanceSlots} value={overview.roomSupply.maintenanceSlots} />
                <MetricItem label={OVERVIEW_LABELS.reservedSlots} value={overview.roomSupply.reservedSlots} />
                <MetricItem label={OVERVIEW_LABELS.availableSlots} value={overview.roomSupply.availableSlots} />
                <MetricItem label={OVERVIEW_LABELS.accessibleRooms} value={overview.roomSupply.accessibleActiveRooms} />
                <MetricItem label={OVERVIEW_LABELS.accessibleSlots} value={overview.roomSupply.accessibleAvailableSlots} />
              </dl>
            </section>

            <section className="rounded-lg border border-[#DADCE0] bg-white p-5 space-y-4">
              <h2 className="text-base font-medium text-[#202124]">{SECTION_TITLES.applicationDemand}</h2>

              {/* Visual breakdown of 4 application groups */}
              <div className="space-y-2.5">
                {demandGroups.map((g) => {
                  const pct =
                    overview.applicationDemand.validApplications > 0
                      ? Math.round((g.count / overview.applicationDemand.validApplications) * 100)
                      : 0;
                  return (
                    <div key={g.label} className="space-y-1">
                      <div className="flex items-center justify-between text-xs">
                        <span className="text-[#3C4043]">{g.label}</span>
                        <span className="font-medium text-[#202124]">
                          {g.count.toLocaleString('vi-VN')} ({pct}%)
                        </span>
                      </div>
                      <div className="h-2 w-full overflow-hidden rounded-full bg-[#E8EAED]">
                        <div
                          style={{ width: `${pct}%`, backgroundColor: g.color }}
                          className="h-full rounded-full"
                        />
                      </div>
                    </div>
                  );
                })}
              </div>

              <dl className="grid grid-cols-2 gap-x-4 gap-y-3 border-t border-[#ECEFF1] pt-3 text-sm">
                <MetricItem label={OVERVIEW_LABELS.hardshipValid} value={overview.applicationDemand.hardshipValidCount} />
                <MetricItem label={OVERVIEW_LABELS.policyPriority} value={overview.applicationDemand.policyPriorityCount} />
                <MetricItem label={OVERVIEW_LABELS.needsAccessible} value={overview.applicationDemand.needsAccessibleCount} />
                <MetricItem label={OVERVIEW_LABELS.noFeasibleRoom} value={overview.applicationDemand.noFeasibleRoomCount} />
              </dl>
            </section>
          </div>

          <section>
            <h2 className="mb-3 text-base font-medium text-[#202124]">{SECTION_TITLES.genderBalance}</h2>
            <DataTable
              columns={genderColumns}
              rows={genderRows}
              rowKey={(r) => r.key}
              emptyMessage={MESSAGES.emptyOverview}
              disablePagination
            />
          </section>

          <section>
            <h2 className="mb-3 text-base font-medium text-[#202124]">
              {SECTION_TITLES.invalidApplications} ({overview.invalidApplications.length})
            </h2>
            <DataTable
              columns={invalidColumns}
              rows={overview.invalidApplications}
              rowKey={(r) => r.applicationId}
              emptyMessage={MESSAGES.emptyInvalidApplications}
            />
          </section>
        </div>
      )}

      <Modal
        open={seedModalMode !== null}
        title={
          seedModalMode === 'main-1200'
            ? MODAL_TITLES.seedMain1200
            : MODAL_TITLES.seedSmallDemo
        }
        onClose={() => setSeedModalMode(null)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setSeedModalMode(null)} disabled={seeding}>
              {BUTTON_LABELS.cancel}
            </Button>
            <Button variant="primary" onClick={() => void handleConfirmSeed()} disabled={seeding}>
              {seeding ? 'Đang nạp...' : BUTTON_LABELS.seedAction}
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <AlertBanner tone="warning" message={MESSAGES.seedWarning} />
          {seedModalMode === 'main-1200' && (
            <TextInput
              id="seed-number-input"
              label={FORM_LABELS.seedNumber}
              type="number"
              value={seedInput}
              onChange={(e) => setSeedInput(e.target.value)}
            />
          )}
          {seedError && <AlertBanner tone="error" message={seedError} />}
        </div>
      </Modal>
    </div>
  );
}

function SummaryCard({
  icon,
  iconBg,
  label,
  value,
  subtext,
}: {
  icon: React.ReactNode;
  iconBg: string;
  label: string;
  value: string;
  subtext: string;
}) {
  return (
    <div className="rounded-lg border border-[#DADCE0] bg-white p-4 shadow-2xs">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <div className="text-xs font-medium text-[#5F6368]">{label}</div>
          <div className="mt-1 truncate text-xl font-semibold text-[#202124]" title={value}>
            {value}
          </div>
        </div>
        <span className={`inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-lg ${iconBg}`}>
          {icon}
        </span>
      </div>
      <div className="mt-2 text-xs text-[#5F6368]">{subtext}</div>
    </div>
  );
}

function MetricItem({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="border-b border-[#ECEFF1] pb-2">
      <dt className="text-xs text-[#5F6368]">{label}</dt>
      <dd className="mt-0.5 text-sm font-medium text-[#202124]">{value}</dd>
    </div>
  );
}
