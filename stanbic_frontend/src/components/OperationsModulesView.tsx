import React, { useState } from 'react';
import { Plus, Wrench } from 'lucide-react';
import { FixedAsset, OperationalRecord } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  title: string;
  subtitle: string;
  recordTypes: string[];
  records: OperationalRecord[];
  assets: FixedAsset[];
  onCreate: (rec: OperationalRecord) => Promise<void>;
  onUpdateStatus: (id: number, status: string) => Promise<void>;
}

export const OperationsModulesView: React.FC<Props> = ({
  title,
  subtitle,
  recordTypes,
  records,
  assets,
  onCreate,
  onUpdateStatus,
}) => {
  const [showModal, setShowModal] = useState(false);
  const [recordType, setRecordType] = useState(recordTypes[0]);
  const [assetTag, setAssetTag] = useState(assets[0]?.assetTag || '');
  const [formTitle, setFormTitle] = useState('');
  const [description, setDescription] = useState('');
  const [party, setParty] = useState('');
  const [amount, setAmount] = useState(0);

  const filtered = records.filter((r) => recordTypes.includes(r.recordType));

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    const asset = assets.find((a) => a.assetTag === assetTag);
    await onCreate({
      recordType,
      assetTag: assetTag || 'GENERAL',
      assetName: asset?.assetName || 'General Asset',
      title: formTitle,
      description,
      partyOrVendor: party || 'Internal Ops',
      status: 'OPEN',
      amountBwp: amount,
    });
    setShowModal(false);
    setFormTitle('');
    setDescription('');
  };

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
            <Wrench className="w-5 h-5 text-[#72c052]" /> {title}
          </h3>
          <p className="text-xs text-slate-500">{subtitle}</p>
        </div>
        <button
          onClick={() => { setRecordType(recordTypes[0]); setShowModal(true); }}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#72c052] text-white text-xs font-semibold hover:bg-[#5fa842]"
        >
          <Plus className="w-4 h-4" /> New Record
        </button>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-xs text-left">
          <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
            <tr>
              <th className="py-2.5 px-3">Ref / Type</th>
              <th className="py-2.5 px-3">Asset</th>
              <th className="py-2.5 px-3">Title & Details</th>
              <th className="py-2.5 px-3">Party / Vendor</th>
              <th className="py-2.5 px-3">Amount (BWP)</th>
              <th className="py-2.5 px-3">Status</th>
              <th className="py-2.5 px-3">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {filtered.map((r) => (
              <tr key={r.id} className="hover:bg-slate-50/70">
                <td className="py-2.5 px-3">
                  <div className="font-bold text-slate-900">{r.referenceNo}</div>
                  <div className="text-[11px] text-slate-500">{r.recordType.replace(/_/g, ' ')}</div>
                </td>
                <td className="py-2.5 px-3">
                  <div className="font-semibold text-[#3da639]">{r.assetTag}</div>
                  <div className="text-slate-500">{r.assetName}</div>
                </td>
                <td className="py-2.5 px-3 max-w-sm">
                  <div className="font-semibold text-slate-800">{r.title}</div>
                  <div className="text-slate-500">{r.description}</div>
                </td>
                <td className="py-2.5 px-3 text-slate-700">{r.partyOrVendor}</td>
                <td className="py-2.5 px-3 font-mono text-slate-800">{Number(r.amountBwp || 0).toLocaleString()}</td>
                <td className="py-2.5 px-3"><StatusBadge value={r.status} /></td>
                <td className="py-2.5 px-3">
                  {r.id && r.status !== 'COMPLETED' && r.status !== 'DISPOSED' && (
                    <button
                      onClick={() => onUpdateStatus(r.id!, 'COMPLETED')}
                      className="text-xs font-semibold text-[#3da639] hover:underline"
                    >
                      Mark Complete
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {showModal && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4">
          <form onSubmit={submit} className="bg-white rounded-xl p-5 w-full max-w-md space-y-3 shadow-xl text-xs">
            <h4 className="font-bold text-sm text-slate-900">Create {title} Record</h4>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Type</label>
              <select value={recordType} onChange={(e) => setRecordType(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2">
                {recordTypes.map((t) => <option key={t} value={t}>{t.replace(/_/g, ' ')}</option>)}
              </select>
            </div>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Asset</label>
              <select value={assetTag} onChange={(e) => setAssetTag(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2">
                {assets.map((a) => <option key={a.id} value={a.assetTag}>{a.assetTag} — {a.assetName}</option>)}
              </select>
            </div>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Title</label>
              <input required value={formTitle} onChange={(e) => setFormTitle(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
            </div>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Party / Vendor / Inspector</label>
              <input value={party} onChange={(e) => setParty(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
            </div>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Amount (BWP)</label>
              <input type="number" value={amount} onChange={(e) => setAmount(Number(e.target.value))} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
            </div>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Description</label>
              <textarea rows={2} value={description} onChange={(e) => setDescription(e.target.value)} className="w-full border border-slate-300 rounded-lg p-2.5" />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowModal(false)} className="px-3 py-1.5 border rounded-lg">Cancel</button>
              <button type="submit" className="px-3 py-1.5 bg-[#72c052] text-white font-semibold rounded-lg">Save Record</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
