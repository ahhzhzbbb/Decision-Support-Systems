import { Scale } from 'lucide-react';
import { FORM_LABELS } from '../constants/labels';
import { Button } from './Button';

export interface PolicyWeightValues {
  academicPct: number;
  hardshipPct: number;
  distancePct: number;
  freshmanPct: number;
  renewalPct: number;
  suitabilityPct: number;
}

interface WeightSlidersProps {
  values: PolicyWeightValues;
  onChange: (next: PolicyWeightValues) => void;
  idPrefix: string;
}

const ITEMS: Array<{
  key: keyof PolicyWeightValues;
  label: string;
  color: string;
  accent: string;
}> = [
  { key: 'academicPct', label: FORM_LABELS.weightAcademic, color: '#1A73E8', accent: 'accent-[#1A73E8]' },
  { key: 'hardshipPct', label: FORM_LABELS.weightHardship, color: '#E37400', accent: 'accent-[#E37400]' },
  { key: 'distancePct', label: FORM_LABELS.weightDistance, color: '#00897B', accent: 'accent-[#00897B]' },
  { key: 'freshmanPct', label: FORM_LABELS.weightFreshman, color: '#7B1FA2', accent: 'accent-[#7B1FA2]' },
  { key: 'renewalPct', label: FORM_LABELS.weightRenewal, color: '#3949AB', accent: 'accent-[#3949AB]' },
  { key: 'suitabilityPct', label: FORM_LABELS.weightSuitability, color: '#1E8E3E', accent: 'accent-[#1E8E3E]' },
];

export function WeightSliders({ values, onChange, idPrefix }: WeightSlidersProps) {
  const sum = Number(
    (
      values.academicPct +
      values.hardshipPct +
      values.distancePct +
      values.freshmanPct +
      values.renewalPct +
      values.suitabilityPct
    ).toFixed(2),
  );
  const isValid = Math.abs(sum - 100) <= 0.01;

  const updateKey = (key: keyof PolicyWeightValues, raw: number) => {
    const clamped = Number.isFinite(raw) ? Math.max(0, Math.min(100, raw)) : 0;
    onChange({ ...values, [key]: clamped });
  };

  const handleNormalize = () => {
    if (sum <= 0) {
      onChange({
        academicPct: 17,
        hardshipPct: 17,
        distancePct: 17,
        freshmanPct: 17,
        renewalPct: 16,
        suitabilityPct: 16,
      });
      return;
    }
    const keys = ITEMS.map((i) => i.key);
    const scaled = keys.map((k) => Math.floor((values[k] / sum) * 100));
    let remainder = 100 - scaled.reduce((a, b) => a + b, 0);
    // Distribute rounding remainder to keys with largest fractional parts
    const fractions = keys
      .map((k, idx) => ({ idx, frac: (values[k] / sum) * 100 - scaled[idx] }))
      .sort((a, b) => b.frac - a.frac);
    for (let i = 0; i < remainder; i++) {
      scaled[fractions[i % fractions.length].idx] += 1;
    }
    onChange({
      academicPct: scaled[0],
      hardshipPct: scaled[1],
      distancePct: scaled[2],
      freshmanPct: scaled[3],
      renewalPct: scaled[4],
      suitabilityPct: scaled[5],
    });
  };

  return (
    <div className="space-y-3 rounded-lg border border-[#DADCE0] bg-[#F8FAFD]/70 p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2 text-xs font-medium text-[#5F6368]">
          <span>Phân bổ 6 trọng số mục tiêu</span>
          <span
            className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-semibold ${
              isValid
                ? 'bg-[#E6F4EA] text-[#137333]'
                : 'bg-[#FCE8E6] text-[#C5221F]'
            }`}
          >
            Tổng: {sum}% {!isValid && '(cần bằng 100%)'}
          </span>
        </div>
        {!isValid && (
          <Button variant="secondary" size="sm" onClick={handleNormalize}>
            <Scale className="h-3.5 w-3.5" />
            Chuẩn hóa về 100%
          </Button>
        )}
      </div>

      {/* Visual stacked distribution bar */}
      <div className="flex h-2.5 w-full overflow-hidden rounded-full bg-[#E8EAED]">
        {ITEMS.map((item) => {
          const pct = sum > 0 ? (values[item.key] / Math.max(100, sum)) * 100 : 0;
          if (pct <= 0) return null;
          return (
            <div
              key={item.key}
              title={`${item.label}: ${values[item.key]}%`}
              style={{ width: `${pct}%`, backgroundColor: item.color }}
              className="h-full transition-all duration-150"
            />
          );
        })}
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
        {ITEMS.map((item) => {
          const val = values[item.key];
          return (
            <div
              key={item.key}
              className="rounded-md border border-[#DADCE0] bg-white p-3 space-y-2"
            >
              <div className="flex items-center justify-between gap-2">
                <label
                  htmlFor={`${idPrefix}-${item.key}`}
                  className="flex items-center gap-1.5 text-xs font-medium text-[#202124]"
                >
                  <span
                    className="inline-block h-2.5 w-2.5 shrink-0 rounded-full"
                    style={{ backgroundColor: item.color }}
                  />
                  <span>{item.label}</span>
                </label>
                <div className="flex items-center gap-1">
                  <input
                    id={`${idPrefix}-${item.key}`}
                    type="number"
                    min={0}
                    max={100}
                    step={1}
                    value={val}
                    onChange={(e) => updateKey(item.key, Number(e.target.value))}
                    className="h-7 w-16 rounded border border-[#DADCE0] bg-white px-2 text-right text-xs font-semibold text-[#202124] focus:border-[#1A73E8] focus:outline-none"
                  />
                  <span className="text-xs text-[#5F6368]">%</span>
                </div>
              </div>
              <input
                type="range"
                min={0}
                max={100}
                step={1}
                value={val}
                aria-label={item.label}
                onChange={(e) => updateKey(item.key, Number(e.target.value))}
                className={`h-1.5 w-full cursor-pointer rounded-lg bg-[#E8EAED] ${item.accent}`}
              />
            </div>
          );
        })}
      </div>
    </div>
  );
}
