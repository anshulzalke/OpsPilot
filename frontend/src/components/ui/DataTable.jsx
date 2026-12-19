import { TableSkeleton } from './Skeleton';
import EmptyState from './EmptyState';

export default function DataTable({
  columns,
  rows,
  loading = false,
  emptyTitle = 'No data found',
  emptyDescription,
  keyExtractor = (row) => row.id,
  onRowClick,
}) {
  if (loading) {
    return <TableSkeleton rows={5} cols={columns.length} />;
  }

  if (!rows || rows.length === 0) {
    return <EmptyState title={emptyTitle} description={emptyDescription} />;
  }

  return (
    <div className="overflow-x-auto">
      <table className="w-full text-left border-collapse">
        <thead>
          <tr className="border-b border-slate-200 bg-slate-50/80 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
            {columns.map((col) => (
              <th key={col.key} className={`px-5 py-3.5 ${col.headerClassName || ''}`}>
                {col.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100 text-sm text-slate-700">
          {rows.map((row) => (
            <tr
              key={keyExtractor(row)}
              onClick={onRowClick ? () => onRowClick(row) : undefined}
              className={onRowClick ? 'hover:bg-blue-50/40 cursor-pointer transition-colors' : 'hover:bg-slate-50/60'}
            >
              {columns.map((col) => (
                <td key={col.key} className={`px-5 py-3.5 align-middle ${col.cellClassName || ''}`}>
                  {col.render ? col.render(row) : row[col.key]}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
