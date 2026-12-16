import React from 'react';
import { Download, FileText, History } from 'lucide-react';
import { AuditTrailEvent } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  events: AuditTrailEvent[];
  report: Record<string, unknown> | null;
}

export const AuditAndReportsView: React.FC<Props> = ({ events, report }) => {
  const exportCsv = () => {
    const header = 'Timestamp,EventType,AssetTag,AssetName,FromLocation,ToLocation,Actor,Severity,Details\n';
    const rows = events
      .map((e) =>
        [
          e.occurredAt,
          e.eventType,
          e.assetTag,
          `"${(e.assetName || '').replace(/"/g, '""')}"`,
          `"${(e.fromLocation || '').replace(/"/g, '""')}"`,
          `"${(e.toLocation || '').replace(/"/g, '""')}"`,
          e.actor,
          e.severity,
          `"${(e.details || '').replace(/"/g, '""')}"`,
        ].join(','),
      )
      .join('\n');
    const blob = new Blob([header + rows], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `stanbic-asset-audit-trail-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      {/* Governance Summary */}
      {report && (
        <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
          <div className="flex items-center justify-between mb-3">
            <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
              <FileText className="w-5 h-5 text-[#0033A1]" /> Asset Verification & Governance Summary (EOI 2.5)
            </h3>
            <div className="flex items-center gap-2">
              <button
                onClick={() => window.print()}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-300 bg-white text-slate-700 text-xs font-semibold hover:bg-slate-50"
              >
                Print / PDF Pack
              </button>
              <button
                onClick={exportCsv}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[#52b847] text-white text-xs font-semibold hover:bg-[#45a33b]"
              >
                <Download className="w-4 h-4" /> Export Audit CSV
              </button>
            </div>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3 text-xs">
            <Stat label="Total Assets" val={String(report.totalAssets ?? 0)} />
            <Stat label="Verified In-Place" val={String(report.verifiedInPlace ?? 0)} />
            <Stat label="Total Alerts" val={String(report.totalAlerts ?? 0)} />
            <Stat label="Resolved Alerts" val={String(report.resolvedAlerts ?? 0)} />
            <Stat label="Recon Exceptions" val={String(report.totalExceptions ?? 0)} />
            <Stat label="Resolved Recon" val={String(report.resolvedExceptions ?? 0)} />
          </div>
        </div>
      )}

      {/* Traceable Audit Trail */}
      <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h3 className="text-base font-bold text-slate-800 flex items-center gap-2 mb-3">
          <History className="w-5 h-5 text-[#0033A1]" /> Traceable Movement, Alert & Resolution Audit Trail
        </h3>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
              <tr>
                <th className="py-2.5 px-3">Timestamp</th>
                <th className="py-2.5 px-3">Event Type</th>
                <th className="py-2.5 px-3">Asset</th>
                <th className="py-2.5 px-3">From → To</th>
                <th className="py-2.5 px-3">Actor</th>
                <th className="py-2.5 px-3">Details</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {events.map((ev) => (
                <tr key={ev.id}>
                  <td className="py-2.5 px-3 text-slate-500 whitespace-nowrap">{new Date(ev.occurredAt).toLocaleString()}</td>
                  <td className="py-2.5 px-3"><StatusBadge value={ev.eventType} /></td>
                  <td className="py-2.5 px-3 font-semibold text-slate-900">{ev.assetTag}</td>
                  <td className="py-2.5 px-3 text-slate-600">{ev.fromLocation || '—'} → {ev.toLocation || '—'}</td>
                  <td className="py-2.5 px-3 font-mono text-[11px] text-slate-700">{ev.actor}</td>
                  <td className="py-2.5 px-3 text-slate-700">{ev.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};

const Stat: React.FC<{ label: string; val: string }> = ({ label, val }) => (
  <div className="p-3 rounded-lg bg-slate-50 border border-slate-200">
    <div className="text-slate-500 text-[11px]">{label}</div>
    <div className="text-lg font-extrabold text-slate-900">{val}</div>
  </div>
);
