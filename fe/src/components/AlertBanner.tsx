import { AlertCircle, AlertTriangle, CheckCircle2, Info, X } from 'lucide-react';

type AlertTone = 'info' | 'success' | 'warning' | 'error';

interface AlertBannerProps {
  message: string;
  tone?: AlertTone;
  onDismiss?: () => void;
  className?: string;
}

const STYLES: Record<AlertTone, { box: string; icon: typeof Info; iconClass: string }> = {
  info: {
    box: 'border-[#D2E3FC] bg-[#E8F0FE] text-[#174EA6]',
    icon: Info,
    iconClass: 'text-[#1A73E8]',
  },
  success: {
    box: 'border-[#CEEAD6] bg-[#E6F4EA] text-[#137333]',
    icon: CheckCircle2,
    iconClass: 'text-[#1E8E3E]',
  },
  warning: {
    box: 'border-[#FEEFC3] bg-[#FEF7E0] text-[#8A4B00]',
    icon: AlertTriangle,
    iconClass: 'text-[#E37400]',
  },
  error: {
    box: 'border-[#FAD2CF] bg-[#FCE8E6] text-[#A50E0E]',
    icon: AlertCircle,
    iconClass: 'text-[#D93025]',
  },
};

export function AlertBanner({
  message,
  tone = 'info',
  onDismiss,
  className = '',
}: AlertBannerProps) {
  const cfg = STYLES[tone];
  const Icon = cfg.icon;
  return (
    <div
      className={`flex items-start justify-between gap-3 rounded-lg border px-4 py-2.5 text-sm ${cfg.box} ${className}`}
    >
      <div className="flex items-start gap-2.5">
        <Icon className={`mt-0.5 h-4 w-4 shrink-0 ${cfg.iconClass}`} />
        <span>{message}</span>
      </div>
      {onDismiss && (
        <button
          type="button"
          onClick={onDismiss}
          aria-label="Đóng thông báo"
          className="rounded p-0.5 opacity-70 hover:opacity-100 cursor-pointer"
        >
          <X className="h-4 w-4" />
        </button>
      )}
    </div>
  );
}
