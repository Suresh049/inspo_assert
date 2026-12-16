import React, { useState } from 'react';
import { Lock, MapPin, Plus, ShieldCheck } from 'lucide-react';
import { LocationZone } from '../types';

interface Props {
  mode: 'locations' | 'security';
  zones: LocationZone[];
  onCreateZone: (z: Partial<LocationZone>) => Promise<void>;
}

export const LocationAndAdminView: React.FC<Props> = ({ mode, zones, onCreateZone }) => {
  const [zoneCode, setZoneCode] = useState('');
  const [buildingName, setBuildingName] = useState('Stanbic House HQ (Gaborone)');
  const [floorName, setFloorName] = useState('Level 3');
  const [areaName, setAreaName] = useState('');
  const [restricted, setRestricted] = useState(false);
  const [exitGate, setExitGate] = useState(false);

  const [telemetryDays, setTelemetryDays] = useState(90);
  const [auditDays, setAuditDays] = useState(2555);

  if (mode === 'security') {
    return (
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-3">
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
            <Lock className="w-5 h-5 text-[#72c052]" /> Data Security & Access Controls (EOI Sec 3)
          </h3>
          <div className="text-xs text-slate-600 space-y-2">
            <div className="p-3 rounded-lg bg-slate-50 border border-slate-200">
              <div className="font-bold text-slate-800">Role-Based Access Control (RBAC)</div>
              <div>Roles: Security Operations, Internal Audit Officer, Facilities Manager, System Admin.</div>
            </div>
            <div className="p-3 rounded-lg bg-slate-50 border border-slate-200">
              <div className="font-bold text-slate-800">Transport & Database Encryption</div>
              <div>TLS 1.3 / WSS WebSocket encryption + PostgreSQL parameterized persistence with full actor attribution.</div>
            </div>
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-4">
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
            <ShieldCheck className="w-5 h-5 text-[#3da639]" /> Data Retention & Operational Resilience
          </h3>
          <div className="grid grid-cols-2 gap-3 text-xs">
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Telemetry Retention (Days)</label>
              <input type="number" value={telemetryDays} onChange={(e) => setTelemetryDays(Number(e.target.value))} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
            </div>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Audit Trail Retention (Days)</label>
              <input type="number" value={auditDays} onChange={(e) => setAuditDays(Number(e.target.value))} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
            </div>
          </div>
          <div className="p-3 rounded-lg bg-emerald-50 border border-emerald-200 text-xs text-emerald-900">
            Gateway Heartbeat Watchdog & Duplicate-Alert Suppression: <strong>Active</strong>
          </div>
        </div>
      </div>
    );
  }

  const addZone = async (e: React.FormEvent) => {
    e.preventDefault();
    await onCreateZone({ zoneCode, buildingName, floorName, areaName, restricted, exitGate, externalPremises: false });
    setZoneCode('');
    setAreaName('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-4 items-stretch lg:min-h-[calc(100vh-80px)]">
      <div className="lg:col-span-2 bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h3 className="text-base font-bold text-slate-800 flex items-center gap-2 mb-3">
          <MapPin className="w-5 h-5 text-[#72c052]" /> Location Master (Building → Floor → Designated Area)
        </h3>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
              <tr>
                <th className="py-2 px-3">Zone Code</th>
                <th className="py-2 px-3">Building</th>
                <th className="py-2 px-3">Floor</th>
                <th className="py-2 px-3">Designated Area</th>
                <th className="py-2 px-3">Security Flags</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {zones.map((z) => (
                <tr key={z.id}>
                  <td className="py-2 px-3 font-mono font-semibold text-slate-900">{z.zoneCode}</td>
                  <td className="py-2 px-3 text-slate-700">{z.buildingName}</td>
                  <td className="py-2 px-3 text-slate-700">{z.floorName}</td>
                  <td className="py-2 px-3 font-semibold text-slate-800">{z.areaName}</td>
                  <td className="py-2 px-3 space-x-1">
                    {z.restricted && <span className="px-2 py-0.5 rounded bg-blue-100 text-blue-800 text-[10px] font-bold">RESTRICTED</span>}
                    {z.exitGate && <span className="px-2 py-0.5 rounded bg-red-100 text-red-800 text-[10px] font-bold">EXIT GATE</span>}
                    {z.externalPremises && <span className="px-2 py-0.5 rounded bg-rose-100 text-rose-800 text-[10px] font-bold">EXTERNAL</span>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={addZone} className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-3 text-xs h-fit">
        <h4 className="font-bold text-sm text-slate-800 flex items-center gap-1.5">
          <Plus className="w-4 h-4 text-[#72c052]" /> Add Building / Floor / Zone
        </h4>
        <input required placeholder="Zone Code (e.g. SBB-HQ-L3-IT)" value={zoneCode} onChange={(e) => setZoneCode(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
        <input required placeholder="Building Name" value={buildingName} onChange={(e) => setBuildingName(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
        <input required placeholder="Floor Name" value={floorName} onChange={(e) => setFloorName(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
        <input required placeholder="Designated Area Name" value={areaName} onChange={(e) => setAreaName(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
        <label className="flex items-center gap-2"><input type="checkbox" checked={restricted} onChange={(e) => setRestricted(e.target.checked)} /> Restricted Security Zone</label>
        <label className="flex items-center gap-2"><input type="checkbox" checked={exitGate} onChange={(e) => setExitGate(e.target.checked)} /> Premises Exit Gate</label>
        <button type="submit" className="w-full py-2 rounded-lg bg-[#72c052] text-white font-semibold hover:bg-[#5fa842]">Add Location Zone</button>
      </form>
    </div>
  );
};
