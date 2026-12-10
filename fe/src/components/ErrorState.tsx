import { AlertCircle } from 'lucide-react';
import { BUTTON_LABELS } from '../constants/labels';
import { Button } from './Button';

interface ErrorStateProps {
  message: string;
  details?: string[];
  onRetry?: () => void;
}

export function ErrorState({ message, details = [], onRetry }: ErrorStateProps) {
  return (
    <div className="rounded-lg border border-[#FAD2CF] bg-[#FCE8E6]/70 px-4 py-3.5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="flex items-start gap-2.5">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C5221F]" />
          <div className="space-y-1">
            <p className="text-sm font-medium text-[#A50E0E]">{message}</p>
            {details.length > 0 && (
              <ul className="list-disc space-y-0.5 pl-4 text-xs text-[#A50E0E]/90">
                {details.map((item, idx) => (
                  <li key={idx}>{item}</li>
                ))}
              </ul>
            )}
          </div>
        </div>
        {onRetry && (
          <Button variant="secondary" size="sm" onClick={onRetry}>
            {BUTTON_LABELS.retry}
          </Button>
        )}
      </div>
    </div>
  );
}
