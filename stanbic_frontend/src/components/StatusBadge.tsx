import React from 'react';

const STYLES: Record<string, string> = {
  IN_PLACE: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  ONLINE: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  RESOLVED: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  IN_TRANSIT: 'bg-blue-100 text-blue-800 border-blue-200',
  ACKNOWLEDGED: 'bg-amber-100 text-amber-800 border-amber-200',
  WEAK: 'bg-amber-100 text-amber-800 border-amber-200',
  MEDIUM: 'bg-amber-100 text-amber-800 border-amber-200',
  HIGH: 'bg-orange-100 text-orange-800 border-orange-200',
  UNAUTHORISED_MOVE: 'bg-red-100 text-red-800 border-red-200',
  REMOVED_FROM_PREMISES: 'bg-red-100 text-red-800 border-red-200',
  MISSING: 'bg-rose-100 text-rose-800 border-rose-200',
  SIGNAL_LOST: 'bg-rose-100 text-rose-800 border-rose-200',
  CRITICAL: 'bg-red-100 text-red-800 border-red-200',
  OPEN: 'bg-red-100 text-red-800 border-red-200',
};

export const StatusBadge: React.FC<{ value: string }> = ({ value }) => {
  const cls = STYLES[value] || 'bg-slate-100 text-slate-700 border-slate-200';
  return (
    <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold border ${cls}`}>
      {value.replace(/_/g, ' ')}
    </span>
  );
};
