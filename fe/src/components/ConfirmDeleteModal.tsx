import { AlertTriangle } from 'lucide-react';
import { BUTTON_LABELS } from '../constants/labels';
import { AlertBanner } from './AlertBanner';
import { Button } from './Button';
import { Modal } from './Modal';

interface ConfirmDeleteModalProps {
  open: boolean;
  title: string;
  targetName: string;
  description: string;
  loading?: boolean;
  error?: string | null;
  onCancel: () => void;
  onConfirm: () => void;
}

export function ConfirmDeleteModal({
  open,
  title,
  targetName,
  description,
  loading = false,
  error = null,
  onCancel,
  onConfirm,
}: ConfirmDeleteModalProps) {
  return (
    <Modal
      open={open}
      title={title}
      onClose={onCancel}
      footer={
        <>
          <Button variant="secondary" onClick={onCancel} disabled={loading}>
            {BUTTON_LABELS.cancel}
          </Button>
          <Button variant="danger" onClick={onConfirm} disabled={loading}>
            {loading ? 'Đang xóa...' : BUTTON_LABELS.delete}
          </Button>
        </>
      }
    >
      <div className="space-y-3">
        <div className="flex items-start gap-3 rounded-lg border border-[#FAD2CF] bg-[#FCE8E6]/60 p-3.5">
          <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-[#D93025]" />
          <div className="space-y-1 text-sm text-[#202124]">
            <p className="font-medium">
              Đối tượng xóa: <span className="text-[#A50E0E]">{targetName}</span>
            </p>
            <p className="text-xs text-[#5F6368]">{description}</p>
          </div>
        </div>
        {error && <AlertBanner tone="error" message={error} />}
      </div>
    </Modal>
  );
}
