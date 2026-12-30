import React from 'react';

const STATUS_STYLES = {
  PENDING: 'bg-amber-50 text-amber-800 ring-amber-200',
  ACCEPTED: 'bg-emerald-50 text-emerald-800 ring-emerald-200',
  REJECTED: 'bg-rose-50 text-rose-800 ring-rose-200',
  COMPLETED: 'bg-brand-50 text-brand-700 ring-brand-100',
  CANCELLED: 'bg-slate-100 text-slate-600 ring-slate-200',
};

const PROFICIENCY_STYLES = {
  EXPERT: 'bg-indigo-50 text-indigo-700 ring-indigo-200',
  INTERMEDIATE: 'bg-sky-50 text-sky-700 ring-sky-200',
  BEGINNER: 'bg-slate-100 text-slate-700 ring-slate-200',
};

export function StatusBadge({ status }) {
  const style = STATUS_STYLES[status] || STATUS_STYLES.PENDING;
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${style}`}>
      {status}
    </span>
  );
}

export function ProficiencyBadge({ level }) {
  const style = PROFICIENCY_STYLES[level] || PROFICIENCY_STYLES.BEGINNER;
  return (
    <span className={`inline-flex items-center rounded-md px-2 py-0.5 text-[11px] font-medium ring-1 ring-inset ${style}`}>
      {level}
    </span>
  );
}

export function StarRating({ value = 0, count }) {
  const numeric = Number(value || 0);
  return (
    <span className="inline-flex items-center gap-1 text-sm text-slate-700">
      <span className="text-amber-500" aria-hidden="true">★</span>
      <span className="font-semibold tabular-nums">{numeric.toFixed(2)}</span>
      {count !== undefined && <span className="text-xs text-slate-500">({count})</span>}
    </span>
  );
}
