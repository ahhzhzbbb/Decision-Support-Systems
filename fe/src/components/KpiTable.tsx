import { KPI_DEFINITIONS } from '../constants/kpis';
import { TABLE_COLUMNS } from '../constants/tables';
import type { PlanMetrics } from '../types/plan.types';

interface KpiColumnItem {
  id: string;
  label: string;
  metrics: PlanMetrics;
}

interface KpiTableProps {
  columns: readonly KpiColumnItem[];
}

export function KpiTable({ columns }: KpiTableProps) {
  return (
    <div className="overflow-x-auto rounded-lg border border-[#DADCE0] bg-white">
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-[#DADCE0] bg-[#F8FAFD]">
            <th className="px-4 py-3 text-left text-xs font-medium text-[#5F6368]">
              {TABLE_COLUMNS.kpi.indicator}
            </th>
            {columns.map((col) => (
              <th
                key={col.id}
                className="px-4 py-3 text-right text-xs font-medium text-[#5F6368] whitespace-nowrap"
              >
                {col.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-[#DADCE0]">
          {KPI_DEFINITIONS.map((kpi) => (
            <tr key={kpi.id} className="hover:bg-[#F8FAFD]">
              <td className="px-4 py-2.5 text-[#202124]">{kpi.label}</td>
              {columns.map((col) => (
                <td
                  key={`${kpi.id}-${col.id}`}
                  className="px-4 py-2.5 text-right font-medium text-[#202124] whitespace-nowrap"
                >
                  {kpi.format(col.metrics)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
