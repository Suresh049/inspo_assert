import React, { useState } from 'react';
import { Activity, AlertTriangle, Building2, CheckCircle2, Play, Radio, ShieldAlert, Wifi } from 'lucide-react';
import { DashboardSummary, FixedAsset, LiveEventMessage, LocationZone } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  summary: DashboardSummary | null;
  assets: FixedAsset[];
  zones: LocationZone[];
  liveEvents: LiveEventMessage[];
  onSimulate: (scenario: string, assetTag?: string) => Promise<void>;
}

export const LiveDashboard: React.FC<Props> = ({ summary, assets, zones, liveEvents, onSimulate }) => {
  const [selectedAsset, setSelectedAsset] = useState<string>('');
  const [busy, setBusy] = useState(false);

  const buildings = Array.from(new Set(zones.map((z) => z.buildingName)));

  const handleSim = async (scenario: string) => {
    setBusy(true);
    try {
      await onSimulate(scenario, selectedAsset || undefined);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <KpiCard icon={<Activity className="w-5 h-5 text-[#4eb849]" />} label="Total Tagged Assets" value={summary?.totalAssets ?? 0} sub="Linked to Register" />
        <KpiCard icon={<Wifi className="w-5 h-5 text-emerald-600" />} label="Live Signal Online" value={summary?.onlineAssets ?? 0} sub="Active RFID / BLE" />
        <KpiCard icon={<CheckCircle2 className="w-5 h-5 text-emerald-600" />} label="Verified In-Place" value={summary?.inPlaceAssets ?? 0} sub="Matches Register" />
        <KpiCard icon={<ShieldAlert className="w-5 h-5 text-red-600" />} label="Open Alerts" value={summary?.openAlerts ?? 0} sub="Requires Attention" highlight={(summary?.openAlerts ?? 0) > 0} />
        <KpiCard icon={<Radio className="w-5 h-5 text-[#4eb849]" />} label="Gateways Online" value={`${summary?.onlineReaders ?? 0}/${summary?.totalReaders ?? 0}`} sub={`${summary?.openExceptions ?? 0} Recon Exceptions`} />
      </div>

      {/* Executive Asset Analytics (InspoAsset Dashboard Breakdown) */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
          <div className="text-xs font-bold text-slate-700 mb-2">Portfolio Book Value (BWP)</div>
          <div className="text-xl font-extrabold text-[#3da639]">
            BWP {assets.reduce((acc, a) => acc + Number(a.bookValueBwp || 0), 0).toLocaleString()}
          </div>
          <div className="text-[11px] text-slate-500 mt-1">Across {buildings.length} monitored facilities</div>
        </div>
        <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
          <div className="text-xs font-bold text-slate-700 mb-2">Assets by Category</div>
          <div className="flex flex-wrap gap-1.5">
            {Object.entries(
              assets.reduce<Record<string, number>>((acc, a) => {
                const k = a.category || 'Other';
                acc[k] = (acc[k] || 0) + 1;
                return acc;
              }, {}),
            ).map(([cat, count]) => (
              <span key={cat} className="px-2 py-0.5 rounded bg-slate-100 text-[11px] font-semibold text-slate-700">
                {cat}: {count}
              </span>
            ))}
          </div>
        </div>
        <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
          <div className="text-xs font-bold text-slate-700 mb-2">Assets by Department</div>
          <div className="flex flex-wrap gap-1.5">
            {Object.entries(
              assets.reduce<Record<string, number>>((acc, a) => {
                const k = a.department || 'Unassigned';
                acc[k] = (acc[k] || 0) + 1;
                return acc;
              }, {}),
            ).map(([dept, count]) => (
              <span key={dept} className="px-2 py-0.5 rounded bg-[#eaf7eb] text-[11px] font-semibold text-[#3da639]">
                {dept}: {count}
              </span>
            ))}
          </div>
        </div>
      </div>

      {/* Simulator Bar */}
      <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h3 className="text-sm font-bold text-slate-800 flex items-center gap-2">
              <Play className="w-4 h-4 text-[#0033A1]" /> Live RFID / BLE Event Simulator (POC Demo)
            </h3>
            <p className="text-xs text-slate-500">Trigger real-time movement, premises breach, signal loss, or recovery events via WebSocket.</p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <select
              value={selectedAsset}
              onChange={(e) => setSelectedAsset(e.target.value)}
              className="text-xs border border-slate-300 rounded-lg px-2.5 py-1.5 bg-white"
            >
              <option value="">Random Asset</option>
              {assets.map((a) => (
                <option key={a.id} value={a.assetTag}>
                  {a.assetTag} — {a.assetName}
                </option>
              ))}
            </select>
            <button disabled={busy} onClick={() => handleSim('UNAUTHORISED_MOVE')} className="px-3 py-1.5 text-xs font-semibold rounded-lg bg-amber-600 text-white hover:bg-amber-700 disabled:opacity-50">
              Unauthorised Move
            </button>
            <button disabled={busy} onClick={() => handleSim('PREMISES_REMOVAL')} className="px-3 py-1.5 text-xs font-semibold rounded-lg bg-red-600 text-white hover:bg-red-700 disabled:opacity-50">
              Premises Removal
            </button>
            <button disabled={busy} onClick={() => handleSim('SIGNAL_LOSS')} className="px-3 py-1.5 text-xs font-semibold rounded-lg bg-rose-700 text-white hover:bg-rose-800 disabled:opacity-50">
              Signal Loss
            </button>
            <button disabled={busy} onClick={() => handleSim('RESTORE_IN_PLACE')} className="px-3 py-1.5 text-xs font-semibold rounded-lg bg-emerald-600 text-white hover:bg-emerald-700 disabled:opacity-50">
              Restore In-Place
            </button>
          </div>
        </div>
      </div>

      {/* Building -> Floor -> Designated Area Live Map + Live Stream */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-4">
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
            <Building2 className="w-5 h-5 text-[#0033A1]" /> Live Location Visibility (Building / Floor / Designated Area)
          </h3>
          {buildings.map((building) => {
            const buildingZones = zones.filter((z) => z.buildingName === building);
            return (
              <div key={building} className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
                <div className="font-bold text-sm text-[#3da639] mb-3 pb-2 border-b border-slate-100">{building}</div>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  {buildingZones.map((z) => {
                    const zoneAssets = assets.filter((a) => a.observedZone?.id === z.id);
                    return (
                      <div
                        key={z.id}
                        className={`rounded-lg border p-3 ${
                          z.externalPremises || z.exitGate
                            ? 'border-red-200 bg-red-50/40'
                            : z.restricted
                            ? 'border-blue-200 bg-blue-50/30'
                            : 'border-slate-200 bg-slate-50/60'
                        }`}
                      >
                        <div className="flex items-center justify-between mb-2">
                          <div>
                            <div className="text-xs font-bold text-slate-800">{z.areaName}</div>
                            <div className="text-[11px] text-slate-500">{z.floorName} • {z.zoneCode}</div>
                          </div>
                          <span className="text-xs font-bold px-2 py-0.5 rounded bg-white border border-slate-200 text-slate-700">
                            {zoneAssets.length} assets
                          </span>
                        </div>
                        {zoneAssets.length === 0 ? (
                          <div className="text-[11px] text-slate-400 italic">No assets currently detected</div>
                        ) : (
                          <div className="space-y-1.5">
                            {zoneAssets.map((a) => (
                              <div key={a.id} className="flex items-center justify-between bg-white px-2.5 py-1.5 rounded border border-slate-200 text-xs">
                                <div className="truncate pr-2">
                                  <span className="font-semibold text-slate-800">{a.assetTag}</span>{' '}
                                  <span className="text-slate-500">{a.assetName}</span>
                                </div>
                                <StatusBadge value={a.trackingStatus} />
                              </div>
                            ))}
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </div>

        {/* Real-time WebSocket Stream */}
        <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm flex flex-col max-h-[680px]">
          <h3 className="text-sm font-bold text-slate-800 flex items-center gap-2 mb-3 pb-2 border-b border-slate-100">
            <AlertTriangle className="w-4 h-4 text-[#0033A1]" /> Live WebSocket Telemetry Stream
          </h3>
          <div className="flex-1 overflow-y-auto space-y-2 pr-1">
            {liveEvents.length === 0 ? (
              <div className="text-xs text-slate-400 text-center py-8">
                Listening on <code>/topic/live-events</code>...
              </div>
            ) : (
              liveEvents.map((ev, idx) => (
                <div key={idx} className="p-2.5 rounded-lg border border-slate-100 bg-slate-50 text-xs">
                  <div className="flex items-center justify-between mb-1">
                    <StatusBadge value={ev.type} />
                    <span className="text-[10px] text-slate-400">{new Date(ev.timestamp).toLocaleTimeString()}</span>
                  </div>
                  <div className="text-slate-700 font-medium">{ev.summary}</div>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

const KpiCard: React.FC<{ icon: React.ReactNode; label: string; value: number | string; sub: string; highlight?: boolean }> = ({
  icon,
  label,
  value,
  sub,
  highlight,
}) => (
  <div className={`bg-white rounded-xl p-4 border shadow-sm ${highlight ? 'border-red-300 bg-red-50/30' : 'border-slate-200'}`}>
    <div className="flex items-center justify-between mb-2">
      <span className="text-xs font-semibold text-slate-500">{label}</span>
      {icon}
    </div>
    <div className="text-2xl font-extrabold text-slate-900">{value}</div>
    <div className="text-[11px] text-slate-500 mt-0.5">{sub}</div>
  </div>
);
