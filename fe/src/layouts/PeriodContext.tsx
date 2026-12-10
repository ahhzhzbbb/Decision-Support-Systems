import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { extractErrorMessage } from '../services/httpClient';
import { periodService } from '../services/period.service';
import type { PeriodDto } from '../types/period.types';

interface PeriodContextValue {
  periods: PeriodDto[];
  selectedPeriodId: number | null;
  selectedPeriod: PeriodDto | null;
  setSelectedPeriodId: (periodId: number | null) => void;
  loadingPeriods: boolean;
  periodsError: { message: string; details: string[] } | null;
  refreshPeriods: (preferredPeriodId?: number) => Promise<void>;
  dataVersion: number;
  bumpDataVersion: () => void;
}

const PeriodContext = createContext<PeriodContextValue | null>(null);

export function PeriodProvider({ children }: { children: ReactNode }) {
  const [periods, setPeriods] = useState<PeriodDto[]>([]);
  const [selectedPeriodId, setSelectedPeriodId] = useState<number | null>(null);
  const [loadingPeriods, setLoadingPeriods] = useState(true);
  const [periodsError, setPeriodsError] = useState<{ message: string; details: string[] } | null>(null);
  const [dataVersion, setDataVersion] = useState(0);

  const bumpDataVersion = useCallback(() => {
    setDataVersion((prev) => prev + 1);
  }, []);

  const refreshPeriods = useCallback(async (preferredPeriodId?: number) => {
    setLoadingPeriods(true);
    setPeriodsError(null);
    try {
      const list = await periodService.listPeriods();
      setPeriods(list);
      setSelectedPeriodId((current) => {
        if (preferredPeriodId !== undefined && list.some((p) => p.periodId === preferredPeriodId)) {
          return preferredPeriodId;
        }
        if (current !== null && list.some((p) => p.periodId === current)) {
          return current;
        }
        return list[0]?.periodId ?? null;
      });
    } catch (error) {
      setPeriodsError(extractErrorMessage(error));
    } finally {
      setLoadingPeriods(false);
    }
  }, []);

  useEffect(() => {
    void refreshPeriods();
  }, [refreshPeriods]);

  const selectedPeriod = useMemo(
    () => periods.find((p) => p.periodId === selectedPeriodId) ?? null,
    [periods, selectedPeriodId],
  );

  const value = useMemo<PeriodContextValue>(
    () => ({
      periods,
      selectedPeriodId,
      selectedPeriod,
      setSelectedPeriodId,
      loadingPeriods,
      periodsError,
      refreshPeriods,
      dataVersion,
      bumpDataVersion,
    }),
    [
      periods,
      selectedPeriodId,
      selectedPeriod,
      loadingPeriods,
      periodsError,
      refreshPeriods,
      dataVersion,
      bumpDataVersion,
    ],
  );

  return <PeriodContext.Provider value={value}>{children}</PeriodContext.Provider>;
}

export function usePeriod(): PeriodContextValue {
  const ctx = useContext(PeriodContext);
  if (!ctx) {
    throw new Error('usePeriod must be used within PeriodProvider');
  }
  return ctx;
}
