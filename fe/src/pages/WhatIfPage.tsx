import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { Play, Plus, RotateCcw, Trash2 } from 'lucide-react';
import { Button } from '../components/Button';
import { EmptyState } from '../components/EmptyState';
import { ErrorState } from '../components/ErrorState';
import { CheckboxInput, SelectInput, TextInput } from '../components/FormField';
import { KpiTable } from '../components/KpiTable';
import { PageHeader } from '../components/PageHeader';
import { Skeleton } from '../components/Skeleton';
import { StatusLabel } from '../components/StatusLabel';
import { WeightSliders } from '../components/WeightSliders';
import { APP_CONFIG } from '../config/app.config';
import { formatSignedDelta } from '../constants/kpis';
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
import { inputService } from '../services/input.service';
import { planService } from '../services/plan.service';
import type { BuildingDto, RoomDto } from '../types/input.types';
import type { PlanSummaryResponse, PolicyPreset } from '../types/plan.types';
import type { WhatIfResponse } from '../types/whatif.types';

interface ReservedAdjustmentRow {
  roomId: number;
  delta: number;
}

export function WhatIfPage() {
  const { selectedPeriodId, dataVersion } = usePeriod();

  const [plans, setPlans] = useState<PlanSummaryResponse[]>([]);
  const [presets, setPresets] = useState<PolicyPreset[]>([]);
  const [buildings, setBuildings] = useState<BuildingDto[]>([]);
  const [rooms, setRooms] = useState<RoomDto[]>([]);
  const [loadingInit, setLoadingInit] = useState(false);

  const [baselinePlanId, setBaselinePlanId] = useState<string>('');
  const [academicPct, setAcademicPct] = useState(15);
  const [hardshipPct, setHardshipPct] = useState(20);
  const [distancePct, setDistancePct] = useState(15);
  const [freshmanPct, setFreshmanPct] = useState(15);
  const [renewalPct, setRenewalPct] = useState(15);
  const [suitabilityPct, setSuitabilityPct] = useState(20);
  const [minFreshmanPct, setMinFreshmanPct] = useState(0);
  const [minHardshipPct, setMinHardshipPct] = useState(0);
  const [priceIncreasePct, setPriceIncreasePct] = useState(0);
  const [maintenanceRoomIds, setMaintenanceRoomIds] = useState<number[]>([]);
  const [maintBuildingFilter, setMaintBuildingFilter] = useState<string>('');
  const [maintRoomSearch, setMaintRoomSearch] = useState<string>('');
  const [reservedAdjustments, setReservedAdjustments] = useState<ReservedAdjustmentRow[]>([]);
  const [timeLimitSeconds, setTimeLimitSeconds] = useState<number>(
    APP_CONFIG.defaultSolverTimeLimitSeconds,
  );

  const [running, setRunning] = useState(false);
  const [error, setError] = useState<{ message: string; details: string[] } | null>(null);
  const [result, setResult] = useState<WhatIfResponse | null>(null);

  const loadContext = useCallback(async () => {
    if (selectedPeriodId === null) {
      setPlans([]);
      setRooms([]);
      setBuildings([]);
      setResult(null);
      return;
    }
    setLoadingInit(true);
    try {
      const [planList, presetList, buildingList, roomList] = await Promise.all([
        planService.listPlans(selectedPeriodId),
        planService.listPresets(),
        inputService.listBuildings(),
        inputService.listRooms(),
      ]);
      setPlans(planList);
      setPresets(presetList);
      setBuildings(buildingList);
      setRooms(roomList);
      if (planList[0]) {
        const first = planList[0];
        setBaselinePlanId(String(first.planId));
        setAcademicPct(Math.round(first.academicWeight * 10000) / 100);
        setHardshipPct(Math.round(first.hardshipWeight * 10000) / 100);
        setDistancePct(Math.round(first.distanceWeight * 10000) / 100);
        setFreshmanPct(Math.round(first.freshmanWeight * 10000) / 100);
        setRenewalPct(Math.round(first.renewalWeight * 10000) / 100);
        setSuitabilityPct(Math.round(first.suitabilityWeight * 10000) / 100);
        setMinFreshmanPct(Math.round(first.minFreshmanRatio * 10000) / 100);
        setMinHardshipPct(Math.round(first.minHardshipRatio * 10000) / 100);
      } else {
        setBaselinePlanId('');
      }
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoadingInit(false);
    }
  }, [selectedPeriodId]);

  useEffect(() => {
    void loadContext();
  }, [loadContext, dataVersion]);

  const activeRooms = useMemo(() => rooms.filter((r) => r.status === 'ACTIVE'), [rooms]);

  const filteredMaintenanceRooms = useMemo(() => {
    const q = maintRoomSearch.trim().toLowerCase();
    return activeRooms.filter((r) => {
      if (maintBuildingFilter && String(r.buildingId) !== maintBuildingFilter) return false;
      if (q) {
        const label = `${r.buildingName ?? ''} ${r.roomNumber}`.toLowerCase();
        if (!label.includes(q)) return false;
      }
      return true;
    });
  }, [activeRooms, maintBuildingFilter, maintRoomSearch]);

  const weightSumPct = Number(
    (academicPct + hardshipPct + distancePct + freshmanPct + renewalPct + suitabilityPct).toFixed(
      2,
    ),
  );
  const isWeightSumValid = Math.abs(weightSumPct - 100) <= 0.01;

  const applyBaselineWeights = (planIdStr: string) => {
    setBaselinePlanId(planIdStr);
    const plan = plans.find((p) => String(p.planId) === planIdStr);
    if (!plan) return;
    setAcademicPct(Math.round(plan.academicWeight * 10000) / 100);
    setHardshipPct(Math.round(plan.hardshipWeight * 10000) / 100);
    setDistancePct(Math.round(plan.distanceWeight * 10000) / 100);
    setFreshmanPct(Math.round(plan.freshmanWeight * 10000) / 100);
    setRenewalPct(Math.round(plan.renewalWeight * 10000) / 100);
    setSuitabilityPct(Math.round(plan.suitabilityWeight * 10000) / 100);
    setMinFreshmanPct(Math.round(plan.minFreshmanRatio * 10000) / 100);
    setMinHardshipPct(Math.round(plan.minHardshipRatio * 10000) / 100);
  };

  const applyPreset = (preset: PolicyPreset) => {
    setAcademicPct(Math.round(preset.parameters.academicWeight * 10000) / 100);
    setHardshipPct(Math.round(preset.parameters.hardshipWeight * 10000) / 100);
    setDistancePct(Math.round(preset.parameters.distanceWeight * 10000) / 100);
    setFreshmanPct(Math.round(preset.parameters.freshmanWeight * 10000) / 100);
    setRenewalPct(Math.round(preset.parameters.renewalWeight * 10000) / 100);
    setSuitabilityPct(Math.round(preset.parameters.suitabilityWeight * 10000) / 100);
  };

  const toggleMaintenanceRoom = (roomId: number) => {
    setMaintenanceRoomIds((prev) =>
      prev.includes(roomId) ? prev.filter((id) => id !== roomId) : [...prev, roomId],
    );
  };

  const addReservedRow = () => {
    const firstRoom = activeRooms[0]?.roomId;
    if (!firstRoom) return;
    setReservedAdjustments((prev) => [...prev, { roomId: firstRoom, delta: 1 }]);
  };

  const handleReset = () => {
    setPriceIncreasePct(0);
    setMaintenanceRoomIds([]);
    setMaintBuildingFilter('');
    setMaintRoomSearch('');
    setReservedAdjustments([]);
    setResult(null);
    setError(null);
    if (baselinePlanId) {
      applyBaselineWeights(baselinePlanId);
    }
  };

  const handleRunWhatIf = async (event: FormEvent) => {
    event.preventDefault();
    if (selectedPeriodId === null) return;
    setError(null);

    if (!isWeightSumValid) {
      setError({ message: MESSAGES.weightSumInvalid, details: [] });
      return;
    }

    const reservedMap: Record<number, number> = {};
    for (const row of reservedAdjustments) {
      if (row.delta !== 0) {
        reservedMap[row.roomId] = (reservedMap[row.roomId] ?? 0) + row.delta;
      }
    }

    setRunning(true);
    try {
      const response = await analysisService.simulateWhatIf(selectedPeriodId, {
        baselinePlanId: baselinePlanId ? Number(baselinePlanId) : null,
        academicWeight: academicPct / 100,
        hardshipWeight: hardshipPct / 100,
        distanceWeight: distancePct / 100,
        freshmanWeight: freshmanPct / 100,
        renewalWeight: renewalPct / 100,
        suitabilityWeight: suitabilityPct / 100,
        minFreshmanRatio: minFreshmanPct / 100,
        minHardshipRatio: minHardshipPct / 100,
        priceMultiplier: priceIncreasePct !== 0 ? 1 + priceIncreasePct / 100 : null,
        additionalMaintenanceRoomIds: maintenanceRoomIds,
        additionalReservedSlotsByRoom: reservedMap,
        roomOverrides: [],
        timeLimitSeconds,
      });
      setResult(response);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setRunning(false);
    }
  };

  return (
    <div>
      <PageHeader
        title={PAGE_TITLES.whatIf}
        actions={
          <div className="flex items-center gap-2">
            <StatusLabel label={FORM_LABELS.inMemoryBadge} tone="info" />
            <Button variant="secondary" onClick={handleReset}>
              <RotateCcw className="h-4 w-4" />
              {BUTTON_LABELS.resetWhatIf}
            </Button>
          </div>
        }
      />

      {selectedPeriodId === null ? (
        <EmptyState message={MESSAGES.noPeriodSelected} />
      ) : loadingInit ? (
        <Skeleton rows={6} />
      ) : (
        <div className="space-y-6">
          <section className="rounded-lg border border-[#DADCE0] bg-white p-5 shadow-2xs">
            <h2 className="mb-4 text-base font-medium text-[#202124]">
              {SECTION_TITLES.whatIfConfig}
            </h2>

            {presets.length > 0 && (
              <div className="mb-4 flex flex-wrap gap-2">
                {presets.map((preset) => (
                  <button
                    key={preset.code}
                    type="button"
                    onClick={() => applyPreset(preset)}
                    className="rounded-full border border-[#DADCE0] bg-white px-3 py-1 text-xs font-medium text-[#202124] hover:bg-[#F1F3F4] cursor-pointer"
                  >
                    {preset.name}
                  </button>
                ))}
              </div>
            )}

            <form onSubmit={handleRunWhatIf} className="space-y-5">
              {error && <ErrorState message={error.message} details={error.details} />}

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <SelectInput
                  id="whatif-baseline"
                  label={FORM_LABELS.baselinePlan}
                  value={baselinePlanId}
                  onChange={(e) => applyBaselineWeights(e.target.value)}
                  options={[
                    { value: '', label: FORM_LABELS.notApplicable },
                    ...plans.map((p) => ({
                      value: String(p.planId),
                      label: `#${p.planId} · ${p.planName}`,
                    })),
                  ]}
                />
                <TextInput
                  id="whatif-price"
                  label={FORM_LABELS.priceIncreasePercent}
                  type="number"
                  step={1}
                  min={-90}
                  max={500}
                  value={priceIncreasePct}
                  onChange={(e) => setPriceIncreasePct(Number(e.target.value))}
                />
                <TextInput
                  id="whatif-alpha"
                  label={FORM_LABELS.minFreshmanRatio}
                  type="number"
                  min={0}
                  max={100}
                  value={minFreshmanPct}
                  onChange={(e) => setMinFreshmanPct(Number(e.target.value))}
                />
                <TextInput
                  id="whatif-beta"
                  label={FORM_LABELS.minHardshipRatio}
                  type="number"
                  min={0}
                  max={100}
                  value={minHardshipPct}
                  onChange={(e) => setMinHardshipPct(Number(e.target.value))}
                />
              </div>

              <WeightSliders
                idPrefix="wi-w"
                values={{
                  academicPct,
                  hardshipPct,
                  distancePct,
                  freshmanPct,
                  renewalPct,
                  suitabilityPct,
                }}
                onChange={(next) => {
                  setAcademicPct(next.academicPct);
                  setHardshipPct(next.hardshipPct);
                  setDistancePct(next.distancePct);
                  setFreshmanPct(next.freshmanPct);
                  setRenewalPct(next.renewalPct);
                  setSuitabilityPct(next.suitabilityPct);
                }}
              />

              <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
                <div className="rounded-md border border-[#DADCE0] p-3 space-y-2.5">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-medium text-[#5F6368]">
                      {FORM_LABELS.additionalMaintenanceRooms} ({maintenanceRoomIds.length})
                    </span>
                    {maintenanceRoomIds.length > 0 && (
                      <Button
                        variant="dangerGhost"
                        size="sm"
                        onClick={() => setMaintenanceRoomIds([])}
                      >
                        Bỏ chọn tất cả
                      </Button>
                    )}
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <SelectInput
                      id="wi-maint-bld"
                      label={FORM_LABELS.building}
                      value={maintBuildingFilter}
                      onChange={(e) => setMaintBuildingFilter(e.target.value)}
                      options={[
                        { value: '', label: FORM_LABELS.all },
                        ...buildings.map((b) => ({
                          value: String(b.buildingId),
                          label: b.buildingName,
                        })),
                      ]}
                    />
                    <TextInput
                      id="wi-maint-search"
                      label="Lọc số phòng"
                      placeholder="VD: 101, 203..."
                      value={maintRoomSearch}
                      onChange={(e) => setMaintRoomSearch(e.target.value)}
                    />
                  </div>
                  <div className="max-h-44 space-y-1.5 overflow-y-auto pr-1">
                    {filteredMaintenanceRooms.map((room) => (
                      <div key={room.roomId}>
                        <CheckboxInput
                          id={`wi-maint-${room.roomId}`}
                          label={`${room.buildingName ?? ''} - ${room.roomNumber} (${
                            ENUM_LABELS.gender[room.genderType]
                          }, ${room.availableSlots ?? 0}/${room.capacity})`}
                          checked={maintenanceRoomIds.includes(room.roomId!)}
                          onChange={() => toggleMaintenanceRoom(room.roomId!)}
                        />
                      </div>
                    ))}
                  </div>
                </div>

                <div className="rounded-md border border-[#DADCE0] p-3 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-medium text-[#5F6368]">
                      {FORM_LABELS.additionalReservedSlots}
                    </span>
                    <Button
                      variant="secondary"
                      size="sm"
                      disabled={activeRooms.length === 0}
                      onClick={addReservedRow}
                    >
                      <Plus className="h-3.5 w-3.5" />
                      {BUTTON_LABELS.addRoomAdjustment}
                    </Button>
                  </div>
                  <div className="max-h-56 space-y-2 overflow-y-auto pr-1">
                    {reservedAdjustments.length === 0 && (
                      <p className="py-4 text-center text-xs text-[#5F6368]">
                        Chưa có điều chỉnh chỗ cam kết nào. Bấm &ldquo;{BUTTON_LABELS.addRoomAdjustment}&rdquo; để thêm.
                      </p>
                    )}
                    {reservedAdjustments.map((adj, idx) => (
                      <div key={idx} className="grid grid-cols-12 items-end gap-2">
                        <div className="col-span-7">
                          <SelectInput
                            id={`wi-res-room-${idx}`}
                            label={FORM_LABELS.room}
                            value={String(adj.roomId)}
                            onChange={(e) =>
                              setReservedAdjustments((prev) =>
                                prev.map((item, i) =>
                                  i === idx ? { ...item, roomId: Number(e.target.value) } : item,
                                ),
                              )
                            }
                            options={activeRooms.map((r) => ({
                              value: String(r.roomId),
                              label: `${r.buildingName ?? ''} - ${r.roomNumber}`,
                            }))}
                          />
                        </div>
                        <div className="col-span-3">
                          <TextInput
                            id={`wi-res-delta-${idx}`}
                            label={FORM_LABELS.deltaReservedSlots}
                            type="number"
                            value={adj.delta}
                            onChange={(e) =>
                              setReservedAdjustments((prev) =>
                                prev.map((item, i) =>
                                  i === idx ? { ...item, delta: Number(e.target.value) } : item,
                                ),
                              )
                            }
                          />
                        </div>
                        <div className="col-span-2">
                          <Button
                            variant="dangerGhost"
                            size="sm"
                            aria-label="Xóa dòng điều chỉnh"
                            onClick={() =>
                              setReservedAdjustments((prev) => prev.filter((_, i) => i !== idx))
                            }
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </Button>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              </div>

              <div className="flex flex-wrap items-end justify-between gap-4 border-t border-[#ECEFF1] pt-4">
                <div className="w-44">
                  <TextInput
                    id="wi-time"
                    label={FORM_LABELS.timeLimitSeconds}
                    type="number"
                    min={1}
                    max={300}
                    value={timeLimitSeconds}
                    onChange={(e) => setTimeLimitSeconds(Number(e.target.value))}
                  />
                </div>

                <Button variant="primary" type="submit" disabled={running || !isWeightSumValid}>
                  <Play className="h-4 w-4" />
                  {running ? BUTTON_LABELS.runningWhatIf : BUTTON_LABELS.runWhatIf}
                </Button>
              </div>
            </form>
          </section>

          {result ? (
            <section className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-base font-medium text-[#202124]">
                  {SECTION_TITLES.whatIfResult}
                </h2>
                <div className="flex flex-wrap items-center gap-2">
                  <StatusLabel
                    label={ENUM_LABELS.solverStatus[result.solverStatus]}
                    tone={
                      result.solverStatus === 'OPTIMAL'
                        ? 'success'
                        : result.solverStatus === 'FEASIBLE'
                          ? 'warning'
                          : 'danger'
                    }
                  />
                  <StatusLabel
                    tone={result.capacityLossDueToQuotas > 0 ? 'warning' : 'info'}
                    label={
                      result.capacityLossDueToQuotas > 0
                        ? MESSAGES.quotaCapacityLoss(
                            result.baselineCapacityK0,
                            result.allocatedCountK,
                            result.capacityLossDueToQuotas,
                          )
                        : `${result.allocatedCountK} / ${result.simulatedMetrics.totalAvailableSlots} chỗ`
                    }
                  />
                  <StatusLabel label={`${result.solveTimeMs} ms`} />
                </div>
              </div>

              {result.deltaSummary && (
                <div className="rounded-lg border border-[#DADCE0] bg-[#F8FAFD] p-4">
                  <div className="mb-3 text-sm font-medium text-[#202124]">
                    {SECTION_TITLES.whatIfDelta}: #{result.deltaSummary.baselinePlanId} ·{' '}
                    {result.deltaSummary.baselinePlanName}
                  </div>
                  <div className="grid grid-cols-2 gap-3 text-sm sm:grid-cols-3 lg:grid-cols-6">
                    <DeltaCell
                      label="Số SV được cấp"
                      raw={result.deltaSummary.allocatedCountDelta}
                      value={formatSignedDelta(result.deltaSummary.allocatedCountDelta, 'count')}
                    />
                    <DeltaCell
                      label={FORM_LABELS.availableSlots}
                      raw={result.deltaSummary.availableSlotsDelta}
                      value={formatSignedDelta(result.deltaSummary.availableSlotsDelta, 'count')}
                    />
                    <DeltaCell
                      label={ENUM_LABELS.criteria.ACADEMIC}
                      raw={result.deltaSummary.avgAcademicScoreDelta}
                      value={formatSignedDelta(result.deltaSummary.avgAcademicScoreDelta, 'score')}
                    />
                    <DeltaCell
                      label={ENUM_LABELS.criteria.HARDSHIP}
                      raw={result.deltaSummary.hardshipSupportRateDelta}
                      value={formatSignedDelta(result.deltaSummary.hardshipSupportRateDelta, 'percent')}
                    />
                    <DeltaCell
                      label={ENUM_LABELS.criteria.FRESHMAN}
                      raw={result.deltaSummary.freshmanSupportRateDelta}
                      value={formatSignedDelta(result.deltaSummary.freshmanSupportRateDelta, 'percent')}
                    />
                    <DeltaCell
                      label="Biến động (+nhận / -chờ / ⇄đổi)"
                      raw={null}
                      value={`+${result.deltaSummary.gainedSeatCount} / -${result.deltaSummary.lostSeatCount} / ⇄${result.deltaSummary.roomChangedCount}`}
                    />
                  </div>
                </div>
              )}

              <KpiTable
                columns={
                  result.baselineMetrics
                    ? [
                        {
                          id: 'baseline',
                          label: TABLE_COLUMNS.kpi.baseline,
                          metrics: result.baselineMetrics,
                        },
                        {
                          id: 'simulated',
                          label: TABLE_COLUMNS.kpi.simulated,
                          metrics: result.simulatedMetrics,
                        },
                      ]
                    : [
                        {
                          id: 'simulated',
                          label: TABLE_COLUMNS.kpi.simulated,
                          metrics: result.simulatedMetrics,
                        },
                      ]
                }
              />
            </section>
          ) : (
            <EmptyState message={MESSAGES.emptyWhatIfResult} />
          )}
        </div>
      )}
    </div>
  );
}

function DeltaCell({
  label,
  raw,
  value,
}: {
  label: string;
  raw: number | null;
  value: string;
}) {
  const colorClass =
    raw === null || Math.abs(raw) < 1e-6
      ? 'text-[#202124]'
      : raw > 0
        ? 'text-[#137333]'
        : 'text-[#C5221F]';
  return (
    <div className="rounded-md border border-[#DADCE0] bg-white p-2.5">
      <div className="truncate text-xs text-[#5F6368]" title={label}>
        {label}
      </div>
      <div className={`mt-1 font-semibold ${colorClass}`}>{value}</div>
    </div>
  );
}
