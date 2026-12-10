import { useEffect, useMemo, useState, type ReactNode } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { Button } from './Button';
import { EmptyState } from './EmptyState';
import { ErrorState } from './ErrorState';
import { Skeleton } from './Skeleton';

export interface TableColumn<T> {
  key: string;
  header: string;
  align?: 'left' | 'right' | 'center';
  render: (row: T) => ReactNode;
}

interface DataTableProps<T> {
  columns: readonly TableColumn<T>[];
  rows: readonly T[];
  rowKey: (row: T) => string | number;
  loading?: boolean;
  error?: { message: string; details?: string[] } | null;
  onRetry?: () => void;
  emptyMessage: string;
  emptyAction?: ReactNode;
  defaultPageSize?: number;
  disablePagination?: boolean;
}

const ALIGN_CLASSES = {
  left: 'text-left',
  right: 'text-right',
  center: 'text-center',
} as const;

const PAGE_SIZE_OPTIONS = [20, 50, 100] as const;

export function DataTable<T>({
  columns,
  rows,
  rowKey,
  loading = false,
  error = null,
  onRetry,
  emptyMessage,
  emptyAction,
  defaultPageSize = 20,
  disablePagination = false,
}: DataTableProps<T>) {
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(defaultPageSize);

  const totalItems = rows.length;
  const totalPages = Math.max(1, Math.ceil(totalItems / pageSize));

  useEffect(() => {
    setPage((current) => (current > totalPages ? 1 : current));
  }, [totalPages, totalItems]);

  const showPagination = !disablePagination && totalItems > defaultPageSize;

  const visibleRows = useMemo(() => {
    if (!showPagination) return rows;
    const start = (page - 1) * pageSize;
    return rows.slice(start, start + pageSize);
  }, [rows, showPagination, page, pageSize]);

  if (loading) {
    return <Skeleton rows={6} />;
  }

  if (error) {
    return <ErrorState message={error.message} details={error.details} onRetry={onRetry} />;
  }

  if (rows.length === 0) {
    return <EmptyState message={emptyMessage} action={emptyAction} />;
  }

  const startIdx = (page - 1) * pageSize + 1;
  const endIdx = Math.min(page * pageSize, totalItems);

  return (
    <div className="overflow-hidden rounded-lg border border-[#DADCE0] bg-white shadow-2xs">
      <div className="overflow-x-auto">
        <table className="w-full border-collapse text-sm">
          <thead>
            <tr className="border-b border-[#DADCE0] bg-[#F8FAFD]">
              {columns.map((column) => (
                <th
                  key={column.key}
                  className={`px-3.5 py-3 text-xs font-semibold tracking-wide text-[#5F6368] whitespace-nowrap ${
                    ALIGN_CLASSES[column.align ?? 'left']
                  }`}
                >
                  {column.header}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-[#ECEFF1]">
            {visibleRows.map((row) => (
              <tr key={rowKey(row)} className="transition-colors hover:bg-[#F8FAFD]">
                {columns.map((column) => (
                  <td
                    key={column.key}
                    className={`px-3.5 py-2.5 text-[#202124] ${ALIGN_CLASSES[column.align ?? 'left']}`}
                  >
                    {column.render(row)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {showPagination && (
        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[#DADCE0] bg-[#F8FAFD] px-4 py-2.5 text-xs text-[#5F6368]">
          <div className="flex items-center gap-3">
            <span>
              Hiển thị <strong className="text-[#202124]">{startIdx}–{endIdx}</strong> /{' '}
              <strong className="text-[#202124]">{totalItems.toLocaleString('vi-VN')}</strong> bản ghi
            </span>
            <label className="inline-flex items-center gap-1.5">
              <span>Dòng/trang:</span>
              <select
                value={pageSize}
                onChange={(e) => {
                  setPageSize(Number(e.target.value));
                  setPage(1);
                }}
                className="h-7 rounded border border-[#DADCE0] bg-white px-2 text-xs text-[#202124] focus:border-[#1A73E8] focus:outline-none"
              >
                {PAGE_SIZE_OPTIONS.map((size) => (
                  <option key={size} value={size}>
                    {size}
                  </option>
                ))}
              </select>
            </label>
          </div>

          <div className="flex items-center gap-1.5">
            <Button
              variant="secondary"
              size="sm"
              disabled={page <= 1}
              onClick={() => setPage((p) => Math.max(1, p - 1))}
            >
              <ChevronLeft className="h-3.5 w-3.5" />
              Trước
            </Button>
            <span className="px-2 font-medium text-[#202124]">
              Trang {page} / {totalPages}
            </span>
            <Button
              variant="secondary"
              size="sm"
              disabled={page >= totalPages}
              onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
            >
              Sau
              <ChevronRight className="h-3.5 w-3.5" />
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}
