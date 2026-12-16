import React, { useState } from 'react';
import { Bell, CheckSquare, FileCheck2, RefreshCw, ShieldAlert } from 'lucide-react';
import { AlertRule, AssetAlert, FixedAsset, LocationZone, MovementApproval, ReconciliationException } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  mode: 'alerts' | 'reconciliation';
  alerts: AssetAlert[];
  rules: AlertRule[];
  approvals: MovementApproval[];
  exceptions: ReconciliationException[];
  assets: FixedAsset[];
  zones: LocationZone[];
  onUpdateAlert: (id: number, status: string, notes: string) => Promise<void>;
  onToggleRule: (rule: AlertRule) => Promise<void>;
  onCreateApproval: (assetId: number, toZoneId: number, reason: string) => Promise<void>;
  onRunReconciliation: () => Promise<void>;
  onResolveException: (id: number, action: string, notes: string) => Promise<void>;
}

export const AlertsAndReconciliationView: React.FC<Props> = ({
  mode,
  alerts,
  rules,
  approvals,
  exceptions,
  assets,
  zones,
  onUpdateAlert,
  onToggleRule,
  onCreateApproval,
  onRunReconciliation,
  onResolveException,
}) => {
  const [resolvingAlert, setResolvingAlert] = useState<AssetAlert | null>(null);
  const [alertNotes, setAlertNotes] = useState('');
  const [resolvingEx, setResolvingEx] = useState<ReconciliationException | null>(null);
  const [exAction, setExAction] = useState('UPDATE_REGISTER');
  const [exNotes, setExNotes] = useState('');

  const [passAssetId, setPassAssetId] = useState<number>(assets[0]?.id || 0);
  const [passZoneId, setPassZoneId] = useState<number>(zones[0]?.id || 0);
  const [passReason, setPassReason] = useState('Scheduled Maintenance Transfer');

  if (mode === 'alerts') {
    return (
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4 items-stretch lg:min-h-[calc(100vh-80px)]">
        {/* Active & Historical Alerts */}
        <div className="lg:col-span-2 bg-white border border-slate-200 rounded-xl p-4 shadow-sm flex flex-col">
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2 mb-3">
            <ShieldAlert className="w-5 h-5 text-red-600" /> Movement & Tracking Alerts (EOI 2.3)
          </h3>
          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
                <tr>
                  <th className="py-2.5 px-3">Type / Severity</th>
                  <th className="py-2.5 px-3">Asset</th>
                  <th className="py-2.5 px-3">Movement / Details</th>
                  <th className="py-2.5 px-3">Triggered</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {alerts.map((al) => (
                  <tr key={al.id}>
                    <td className="py-2.5 px-3 space-y-1">
                      <div className="font-bold text-slate-800">{al.alertType.replace(/_/g, ' ')}</div>
                      <StatusBadge value={al.severity} />
                    </td>
                    <td className="py-2.5 px-3">
                      <div className="font-semibold text-slate-900">{al.asset?.assetTag}</div>
                      <div className="text-slate-500">{al.asset?.assetName}</div>
                    </td>
                    <td className="py-2.5 px-3 text-slate-700 max-w-md">{al.message}</td>
                    <td className="py-2.5 px-3 text-slate-500">{new Date(al.triggeredAt).toLocaleString()}</td>
                    <td className="py-2.5 px-3"><StatusBadge value={al.status} /></td>
                    <td className="py-2.5 px-3 space-x-2">
                      {al.status === 'OPEN' && (
                        <button onClick={() => onUpdateAlert(al.id, 'ACKNOWLEDGED', '')} className="text-amber-700 font-semibold hover:underline">
                          Acknowledge
                        </button>
                      )}
                      {al.status !== 'RESOLVED' && (
                        <button onClick={() => { setResolvingAlert(al); setAlertNotes(''); }} className="text-[#3da639] font-semibold hover:underline">
                          Resolve
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Configurable Alert Rules + Movement Gate Passes (Right Side Section) */}
        <div className="lg:col-span-1 grid grid-rows-2 gap-4">
          <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm flex flex-col">
            <h3 className="text-sm font-bold text-slate-800 flex items-center gap-2 mb-3">
              <Bell className="w-4 h-4 text-[#3da639]" /> Configurable Alert Rules
            </h3>
            <div className="space-y-3">
              {rules.map((r) => (
                <div key={r.id} className="flex items-center justify-between p-3 rounded-lg border border-slate-200 bg-slate-50/50">
                  <div className="pr-3">
                    <div className="text-xs font-bold text-slate-800 flex items-center gap-2">
                      {r.name} <StatusBadge value={r.severity} />
                    </div>
                    <div className="text-[11px] text-slate-500 mt-0.5">{r.description}</div>
                  </div>
                  <button
                    onClick={() => onToggleRule(r)}
                    className={`px-3 py-1 rounded-full text-xs font-bold ${
                      r.enabled ? 'bg-emerald-600 text-white' : 'bg-slate-300 text-slate-700'
                    }`}
                  >
                    {r.enabled ? 'Enabled' : 'Disabled'}
                  </button>
                </div>
              ))}
            </div>
          </div>

          <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm space-y-4 flex flex-col">
            <h3 className="text-sm font-bold text-slate-800 flex items-center gap-2">
              <FileCheck2 className="w-4 h-4 text-[#3da639]" /> Authorised Movement Passes (Gate Passes)
            </h3>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2 text-xs">
              <select value={passAssetId || assets[0]?.id} onChange={(e) => setPassAssetId(Number(e.target.value))} className="border border-slate-300 rounded-lg px-2 py-1.5">
                {assets.map((a) => <option key={a.id} value={a.id}>{a.assetTag}</option>)}
              </select>
              <select value={passZoneId || zones[0]?.id} onChange={(e) => setPassZoneId(Number(e.target.value))} className="border border-slate-300 rounded-lg px-2 py-1.5">
                {zones.map((z) => <option key={z.id} value={z.id}>{z.areaName}</option>)}
              </select>
              <button
                onClick={() => onCreateApproval(passAssetId || assets[0]?.id, passZoneId || zones[0]?.id, passReason)}
                className="bg-[#52b847] text-white font-semibold rounded-lg px-3 py-1.5 hover:bg-[#45a33b]"
              >
                Issue Gate Pass
              </button>
            </div>
            <div className="space-y-2 max-h-56 overflow-y-auto">
              {approvals.map((p) => (
                <div key={p.id} className="p-2.5 rounded-lg border border-slate-200 text-xs flex justify-between items-center">
                  <div>
                    <span className="font-bold text-[#3da639]">{p.passNumber}</span> • {p.asset?.assetTag} → <span className="font-semibold">{p.toZone?.areaName}</span>
                    <div className="text-[11px] text-slate-500">{p.reason} ({p.approvedBy})</div>
                  </div>
                  <StatusBadge value={p.active ? 'ONLINE' : 'RESOLVED'} />
                </div>
              ))}
            </div>
          </div>
        </div>

        {resolvingAlert && (
          <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4">
            <div className="bg-white rounded-xl p-5 w-full max-w-md space-y-3 shadow-xl">
              <h4 className="font-bold text-sm">Resolve Alert — {resolvingAlert.asset?.assetTag}</h4>
              <textarea
                rows={3}
                value={alertNotes}
                onChange={(e) => setAlertNotes(e.target.value)}
                placeholder="Investigation & resolution notes..."
                className="w-full text-xs border border-slate-300 rounded-lg p-2.5"
              />
              <div className="flex justify-end gap-2">
                <button onClick={() => setResolvingAlert(null)} className="px-3 py-1.5 text-xs border rounded-lg">Cancel</button>
                <button
                  onClick={async () => {
                    await onUpdateAlert(resolvingAlert.id, 'RESOLVED', alertNotes);
                    setResolvingAlert(null);
                  }}
                  className="px-3 py-1.5 text-xs bg-[#3da639] text-white font-semibold rounded-lg"
                >
                  Confirm Resolution
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div>
            <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
              <CheckSquare className="w-5 h-5 text-[#3da639]" /> Fixed Asset Register Reconciliation (EOI 2.4)
            </h3>
            <p className="text-xs text-slate-500">Compares observed live location & status against recorded location, assigned custodian, and department.</p>
          </div>
          <button
            onClick={onRunReconciliation}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#52b847] text-white text-xs font-semibold hover:bg-[#45a33b]"
          >
            <RefreshCw className="w-4 h-4" /> Run Reconciliation Check
          </button>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
              <tr>
                <th className="py-2.5 px-3">Asset</th>
                <th className="py-2.5 px-3">Exception Type</th>
                <th className="py-2.5 px-3">Custodian / Dept</th>
                <th className="py-2.5 px-3">Recorded Location</th>
                <th className="py-2.5 px-3">Observed Location</th>
                <th className="py-2.5 px-3">Status</th>
                <th className="py-2.5 px-3">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {exceptions.map((ex) => (
                <tr key={ex.id}>
                  <td className="py-2.5 px-3">
                    <div className="font-bold text-slate-900">{ex.asset?.assetTag}</div>
                    <div className="text-slate-500">{ex.asset?.assetName}</div>
                  </td>
                  <td className="py-2.5 px-3 font-semibold text-amber-800">{ex.exceptionType.replace(/_/g, ' ')}</td>
                  <td className="py-2.5 px-3">
                    <div className="font-medium text-slate-800">{ex.recordedCustodian}</div>
                    <div className="text-slate-500">{ex.recordedDepartment}</div>
                  </td>
                  <td className="py-2.5 px-3 text-slate-600">{ex.recordedLocation}</td>
                  <td className="py-2.5 px-3 font-semibold text-red-700">{ex.observedLocation}</td>
                  <td className="py-2.5 px-3"><StatusBadge value={ex.status} /></td>
                  <td className="py-2.5 px-3">
                    {ex.status !== 'RESOLVED' ? (
                      <button onClick={() => { setResolvingEx(ex); setExNotes(''); }} className="text-[#3da639] font-semibold hover:underline">
                        Investigate & Resolve
                      </button>
                    ) : (
                      <span className="text-[11px] text-slate-400">{ex.resolutionAction}</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {resolvingEx && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-xl p-5 w-full max-w-md space-y-3 shadow-xl">
            <h4 className="font-bold text-sm">Resolve Reconciliation Exception — {resolvingEx.asset?.assetTag}</h4>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Resolution Action</label>
              <select value={exAction} onChange={(e) => setExAction(e.target.value)} className="w-full text-xs border border-slate-300 rounded-lg px-3 py-2">
                <option value="UPDATE_REGISTER">Update Register to Observed Location</option>
                <option value="RETURN_ASSET">Asset Physically Returned to Recorded Location</option>
                <option value="MARK_LOST">Escalate / Mark Missing</option>
              </select>
            </div>
            <textarea
              rows={3}
              value={exNotes}
              onChange={(e) => setExNotes(e.target.value)}
              placeholder="Audit investigation findings..."
              className="w-full text-xs border border-slate-300 rounded-lg p-2.5"
            />
            <div className="flex justify-end gap-2">
              <button onClick={() => setResolvingEx(null)} className="px-3 py-1.5 text-xs border rounded-lg">Cancel</button>
              <button
                onClick={async () => {
                  await onResolveException(resolvingEx.id, exAction, exNotes);
                  setResolvingEx(null);
                }}
                className="px-3 py-1.5 text-xs bg-[#3da639] text-white font-semibold rounded-lg"
              >
                Save Resolution
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
