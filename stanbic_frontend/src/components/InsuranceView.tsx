import React, { useState } from 'react';
import { Plus, ShieldCheck, X } from 'lucide-react';
import type { FixedAsset, InsurancePolicyRecord } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  policies: InsurancePolicyRecord[];
  assets: FixedAsset[];
  onCreate: (policy: InsurancePolicyRecord) => Promise<void>;
  onUpdateStatus: (id: number, status: string) => Promise<void>;
}

export const InsuranceView: React.FC<Props> = ({
  policies,
  assets,
  onCreate,
  onUpdateStatus,
}) => {
  const [showModal, setShowModal] = useState(false);
  const [insurerName, setInsurerName] = useState('');
  const [coverageType, setCoverageType] = useState('ALL_RISK');
  const [assetTag, setAssetTag] = useState(assets[0]?.assetTag || '');
  const [insuredValueBwp, setInsuredValueBwp] = useState(0);
  const [premiumBwp, setPremiumBwp] = useState(0);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    const asset = assets.find((a) => a.assetTag === assetTag);
    await onCreate({
      insurerName,
      coverageType,
      assetTag: assetTag || 'GENERAL',
      assetName: asset?.assetName || 'General Asset',
      insuredValueBwp,
      premiumBwp,
      status: 'ACTIVE',
    });
    setShowModal(false);
    setInsurerName('');
    setCoverageType('ALL_RISK');
    setInsuredValueBwp(0);
    setPremiumBwp(0);
  };

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
            <ShieldCheck className="w-5 h-5 text-[#72c052]" /> Asset Insurance Policies
          </h3>
          <p className="text-xs text-slate-500">
            Track asset insurance coverage, insured values, premiums, and policy statuses.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowModal(true)}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#72c052] text-white text-xs font-semibold hover:bg-[#5fa842] transition"
        >
          <Plus className="w-4 h-4" /> Add Policy
        </button>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-xs text-left">
          <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
            <tr>
              <th className="py-2.5 px-3">Policy No.</th>
              <th className="py-2.5 px-3">Insurer &amp; Coverage</th>
              <th className="py-2.5 px-3">Asset</th>
              <th className="py-2.5 px-3">Insured Value (BWP)</th>
              <th className="py-2.5 px-3">Premium (BWP)</th>
              <th className="py-2.5 px-3">Status</th>
              <th className="py-2.5 px-3">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {policies.map((p) => (
              <tr key={p.id} className="hover:bg-slate-50/70">
                <td className="py-2.5 px-3 font-bold text-slate-900">{p.policyNumber}</td>
                <td className="py-2.5 px-3">
                  <div className="font-semibold text-slate-800">{p.insurerName}</div>
                  <div className="text-[11px] text-slate-500">{(p.coverageType || 'ALL_RISK').replace(/_/g, ' ')}</div>
                </td>
                <td className="py-2.5 px-3">
                  <div className="font-mono text-slate-700">{p.assetTag || 'GENERAL'}</div>
                  {p.assetName && <div className="text-[11px] text-slate-500">{p.assetName}</div>}
                </td>
                <td className="py-2.5 px-3 font-semibold text-slate-800">
                  {p.insuredValueBwp != null ? `BWP ${Number(p.insuredValueBwp).toLocaleString()}` : '—'}
                </td>
                <td className="py-2.5 px-3 text-slate-700">
                  {p.premiumBwp != null ? `BWP ${Number(p.premiumBwp).toLocaleString()}` : '—'}
                </td>
                <td className="py-2.5 px-3">
                  <StatusBadge value={p.status || 'ACTIVE'} />
                </td>
                <td className="py-2.5 px-3">
                  {p.id != null && (
                    <select
                      value={p.status || 'ACTIVE'}
                      onChange={(e) => onUpdateStatus(p.id!, e.target.value)}
                      className="border border-slate-200 rounded-md px-2 py-1 text-[11px] bg-white"
                    >
                      <option value="ACTIVE">ACTIVE</option>
                      <option value="EXPIRING_SOON">EXPIRING_SOON</option>
                      <option value="EXPIRED">EXPIRED</option>
                      <option value="CLAIMED">CLAIMED</option>
                      <option value="CANCELLED">CANCELLED</option>
                    </select>
                  )}
                </td>
              </tr>
            ))}
            {policies.length === 0 && (
              <tr>
                <td colSpan={7} className="py-8 text-center text-slate-400">
                  No insurance policies recorded yet. Click &ldquo;Add Policy&rdquo; to create one.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {showModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/40 flex items-center justify-center p-4">
          <form
            onSubmit={submit}
            className="bg-white rounded-2xl border border-slate-200 shadow-2xl w-full max-w-md p-5 space-y-3"
          >
            <div className="flex items-center justify-between">
              <h4 className="text-sm font-bold text-slate-800">Add Insurance Policy</h4>
              <button
                type="button"
                onClick={() => setShowModal(false)}
                className="p-1 rounded-lg text-slate-400 hover:bg-slate-100"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="grid grid-cols-1 gap-2.5 text-xs">
              <input
                required
                placeholder="Insurer Name *"
                value={insurerName}
                onChange={(e) => setInsurerName(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2"
              />
              <select
                value={coverageType}
                onChange={(e) => setCoverageType(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2 bg-white"
              >
                <option value="ALL_RISK">All Risk</option>
                <option value="THEFT_FIRE">Theft &amp; Fire</option>
                <option value="TRANSIT">Transit</option>
                <option value="LIABILITY">Liability</option>
              </select>
              <select
                value={assetTag}
                onChange={(e) => setAssetTag(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2 bg-white"
              >
                <option value="GENERAL">General / Portfolio</option>
                {assets.map((a) => (
                  <option key={a.assetTag} value={a.assetTag}>
                    {a.assetTag} — {a.assetName}
                  </option>
                ))}
              </select>
              <div className="grid grid-cols-2 gap-2">
                <input
                  type="number"
                  min={0}
                  step="0.01"
                  placeholder="Insured Value (BWP)"
                  value={insuredValueBwp}
                  onChange={(e) => setInsuredValueBwp(Number(e.target.value))}
                  className="border border-slate-200 rounded-lg px-3 py-2"
                />
                <input
                  type="number"
                  min={0}
                  step="0.01"
                  placeholder="Premium (BWP)"
                  value={premiumBwp}
                  onChange={(e) => setPremiumBwp(Number(e.target.value))}
                  className="border border-slate-200 rounded-lg px-3 py-2"
                />
              </div>
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setShowModal(false)}
                className="px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-medium text-slate-600 hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="px-4 py-1.5 rounded-lg bg-[#72c052] text-white text-xs font-semibold hover:bg-[#5fa842]"
              >
                Save Policy
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
