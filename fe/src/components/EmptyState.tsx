import type { ReactNode } from 'react';
import { Inbox } from 'lucide-react';

interface EmptyStateProps {
  message: string;
  action?: ReactNode;
}

export function EmptyState({ message, action }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center gap-3 rounded-lg border border-dashed border-[#DADCE0] bg-[#F8FAFD]/60 px-6 py-12 text-center">
      <Inbox className="h-8 w-8 text-[#9AA0A6]" />
      <p className="max-w-md text-sm text-[#5F6368]">{message}</p>
      {action}
    </div>
  );
}
