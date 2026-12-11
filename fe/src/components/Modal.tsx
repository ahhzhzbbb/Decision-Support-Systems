import { useEffect, type ReactNode } from 'react';
import { X } from 'lucide-react';
import { BUTTON_LABELS } from '../constants/labels';

interface ModalProps {
  open: boolean;
  title: string;
  onClose: () => void;
  footer?: ReactNode;
  size?: 'md' | 'lg';
  children: ReactNode;
}

export function Modal({
  open,
  title,
  onClose,
  footer,
  size = 'md',
  children,
}: ModalProps) {
  useEffect(() => {
    if (!open) return;
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  const widthClass = size === 'lg' ? 'max-w-3xl' : 'max-w-xl';

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4"
      onClick={onClose}
    >
      <div
        className={`flex max-h-[90vh] w-full flex-col rounded-lg border border-[#DADCE0] bg-white ${widthClass}`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between border-b border-[#DADCE0] px-5 py-4">
          <h2 className="text-base font-medium text-[#202124]">{title}</h2>
          <button
            type="button"
            onClick={onClose}
            aria-label={BUTTON_LABELS.close}
            className="rounded-full p-1 text-[#5F6368] hover:bg-[#F1F3F4] hover:text-[#202124] cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
        <div className="overflow-y-auto px-5 py-4">{children}</div>
        {footer && (
          <div className="flex items-center justify-end gap-2 border-t border-[#DADCE0] px-5 py-3">
            {footer}
          </div>
        )}
      </div>
    </div>
  );
}
