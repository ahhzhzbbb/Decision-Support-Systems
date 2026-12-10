export type StatusTone = 'neutral' | 'info' | 'success' | 'warning' | 'danger';

interface StatusLabelProps {
  label: string;
  highlighted?: boolean;
  tone?: StatusTone;
}

const TONE_CLASSES: Record<StatusTone, string> = {
  neutral: 'border border-[#DADCE0] bg-[#F8FAFD] text-[#5F6368]',
  info: 'border border-[#D2E3FC] bg-[#E8F0FE] text-[#1967D2]',
  success: 'border border-[#CEEAD6] bg-[#E6F4EA] text-[#137333]',
  warning: 'border border-[#FEEFC3] bg-[#FEF7E0] text-[#B06000]',
  danger: 'border border-[#FAD2CF] bg-[#FCE8E6] text-[#C5221F]',
};

export function StatusLabel({ label, highlighted = false, tone }: StatusLabelProps) {
  const effectiveTone: StatusTone = tone ?? (highlighted ? 'info' : 'neutral');
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium whitespace-nowrap ${TONE_CLASSES[effectiveTone]}`}
    >
      {label}
    </span>
  );
}
