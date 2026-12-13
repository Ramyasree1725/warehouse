/**
 * Display formatting and CSV serialization helpers for Enterprise WMS views.
 */

export function formatCurrencyInr(value) {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return '₹0.00';
  return `₹${num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

export function formatInteger(value) {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return '0';
  return Math.round(num).toLocaleString('en-IN');
}

export function formatPercent(value, decimals = 1) {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return '0.0%';
  return `${num.toFixed(decimals)}%`;
}

export function formatDateTime(value) {
  if (!value) return '-';
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return String(value);
  return parsed.toLocaleString('en-IN', {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

const STATUS_STYLE_MAP = {
  CRITICAL: { background: '#450a0a', color: '#fca5a5', border: '1px solid #991b1b' },
  STOCKOUT: { background: '#450a0a', color: '#fecaca', border: '1px solid #dc2626' },
  OVERFLOW_RISK: { background: '#450a0a', color: '#fca5a5', border: '1px solid #991b1b' },
  QUARANTINED: { background: '#451a03', color: '#fcd34d', border: '1px solid #b45309' },
  UNDER_INSPECTION: { background: '#1e1b4b', color: '#c4b5fd', border: '1px solid #4f46e5' },
  WARNING: { background: '#451a03', color: '#fde68a', border: '1px solid #d97706' },
  REORDER_NOW: { background: '#451a03', color: '#fde68a', border: '1px solid #d97706' },
  HIGH_DENSITY: { background: '#451a03', color: '#fde68a', border: '1px solid #d97706' },
  PLANNED: { background: '#1e293b', color: '#93c5fd', border: '1px solid #334155' },
  DRAFT: { background: '#1e293b', color: '#cbd5e1', border: '1px solid #334155' },
  PENDING: { background: '#1e293b', color: '#cbd5e1', border: '1px solid #334155' },
  SCHEDULED: { background: '#172554', color: '#93c5fd', border: '1px solid #1d4ed8' },
  IN_PROGRESS: { background: '#172554', color: '#60a5fa', border: '1px solid #2563eb' },
  PICKING: { background: '#172554', color: '#60a5fa', border: '1px solid #2563eb' },
  RELEASED: { background: '#064e3b', color: '#6ee7b7', border: '1px solid #059669' },
  RECONCILED: { background: '#064e3b', color: '#6ee7b7', border: '1px solid #059669' },
  COMPLETED: { background: '#064e3b', color: '#6ee7b7', border: '1px solid #059669' },
  DISPATCHED: { background: '#064e3b', color: '#6ee7b7', border: '1px solid #059669' },
  OPTIMAL: { background: '#064e3b', color: '#6ee7b7', border: '1px solid #059669' },
  PLATINUM: { background: '#1e1b4b', color: '#a5b4fc', border: '1px solid #6366f1' },
  GOLD: { background: '#422006', color: '#fde047', border: '1px solid #ca8a04' },
  SILVER: { background: '#1e293b', color: '#e2e8f0', border: '1px solid #64748b' },
  BRONZE: { background: '#431407', color: '#fdba74', border: '1px solid #9a3412' },
  CLASS_A: { background: '#064e3b', color: '#6ee7b7', border: '1px solid #059669' },
  CLASS_B: { background: '#172554', color: '#93c5fd', border: '1px solid #2563eb' },
  CLASS_C: { background: '#1e293b', color: '#cbd5e1', border: '1px solid #475569' },
  CANCELLED: { background: '#3f3f46', color: '#a1a1aa', border: '1px solid #52525b' },
  SCRAPPED: { background: '#450a0a', color: '#fca5a5', border: '1px solid #991b1b' },
};

export function getStatusBadgeStyle(status) {
  const key = String(status || '').toUpperCase();
  return STATUS_STYLE_MAP[key] || { background: '#1e293b', color: '#93c5fd', border: '1px solid #334155' };
}

export function buildCsvDocument(headers, rows) {
  const escapeCell = (val) => {
    const str = String(val ?? '');
    if (str.includes(',') || str.includes('"') || str.includes('\n')) {
      return `"${str.replace(/"/g, '""')}"`;
    }
    return str;
  };
  const headerLine = headers.map(escapeCell).join(',');
  const bodyLines = rows.map((row) => row.map(escapeCell).join(','));
  return [headerLine, ...bodyLines].join('\n');
}

export function triggerCsvDownload(filename, csvContent) {
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  anchor.click();
  URL.revokeObjectURL(url);
}
