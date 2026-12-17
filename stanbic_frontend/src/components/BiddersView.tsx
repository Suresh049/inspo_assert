import React, { useState } from 'react';
import { Gavel, Plus, X } from 'lucide-react';
import type { BidderRecord, FixedAsset } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  bidders: BidderRecord[];
  assets: FixedAsset[];
  onCreate: (bidder: BidderRecord) => Promise<void>;
  onUpdateStatus: (id: number, status: string) => Promise<void>;
}

export const BiddersView: React.FC<Props> = ({
  bidders,
  assets,
  onCreate,
  onUpdateStatus,
}) => {
  const [showModal, setShowModal] = useState(false);
  const [fullName, setFullName] = useState('');
  const [companyName, setCompanyName] = useState('');
  const [email, setEmail] = useState('');
  const [phoneNo, setPhoneNo] = useState('');
  const [nationalIdOrRegNo, setNationalIdOrRegNo] = useState('');
  const [assetTag, setAssetTag] = useState(assets[0]?.assetTag || '');
  const [bidAmountBwp, setBidAmountBwp] = useState(0);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    await onCreate({
      fullName,
      companyName,
      email,
      phoneNo,
      nationalIdOrRegNo,
      assetTag: assetTag || 'GENERAL',
      bidAmountBwp,
      status: 'REGISTERED',
    });
    setShowModal(false);
    setFullName('');
    setCompanyName('');
    setEmail('');
    setPhoneNo('');
    setNationalIdOrRegNo('');
    setBidAmountBwp(0);
  };

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
            <Gavel className="w-5 h-5 text-[#72c052]" /> Auction Bidders &amp; Disposal Bids
          </h3>
          <p className="text-xs text-slate-500">
            Register verified bidders, track auction bids, and manage winning allocations for asset disposals.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowModal(true)}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#72c052] text-white text-xs font-semibold hover:bg-[#5fa842] transition"
        >
          <Plus className="w-4 h-4" /> Register Bidder
        </button>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-xs text-left">
          <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
            <tr>
              <th className="py-2.5 px-3">Bidder Code</th>
              <th className="py-2.5 px-3">Bidder / Company</th>
              <th className="py-2.5 px-3">Contact</th>
              <th className="py-2.5 px-3">Target Asset</th>
              <th className="py-2.5 px-3">Bid Amount (BWP)</th>
              <th className="py-2.5 px-3">Status</th>
              <th className="py-2.5 px-3">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {bidders.map((b) => (
              <tr key={b.id} className="hover:bg-slate-50/70">
                <td className="py-2.5 px-3 font-bold text-slate-900">{b.bidderCode}</td>
                <td className="py-2.5 px-3">
                  <div className="font-semibold text-slate-800">{b.fullName}</div>
                  {b.companyName && <div className="text-[11px] text-slate-500">{b.companyName}</div>}
                </td>
                <td className="py-2.5 px-3">
                  <div className="text-slate-700">{b.email || '—'}</div>
                  <div className="text-[11px] text-slate-500">{b.phoneNo || '—'}</div>
                </td>
                <td className="py-2.5 px-3 font-mono text-slate-700">{b.assetTag || 'GENERAL'}</td>
                <td className="py-2.5 px-3 font-semibold text-slate-800">
                  {b.bidAmountBwp != null ? `BWP ${Number(b.bidAmountBwp).toLocaleString()}` : '—'}
                </td>
                <td className="py-2.5 px-3">
                  <StatusBadge value={b.status || 'REGISTERED'} />
                </td>
                <td className="py-2.5 px-3">
                  {b.id != null && (
                    <select
                      value={b.status || 'REGISTERED'}
                      onChange={(e) => onUpdateStatus(b.id!, e.target.value)}
                      className="border border-slate-200 rounded-md px-2 py-1 text-[11px] bg-white"
                    >
                      <option value="REGISTERED">REGISTERED</option>
                      <option value="VERIFIED">VERIFIED</option>
                      <option value="WINNING">WINNING</option>
                      <option value="REJECTED">REJECTED</option>
                    </select>
                  )}
                </td>
              </tr>
            ))}
            {bidders.length === 0 && (
              <tr>
                <td colSpan={7} className="py-8 text-center text-slate-400">
                  No bidders registered yet. Click &ldquo;Register Bidder&rdquo; to add one.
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
              <h4 className="text-sm font-bold text-slate-800">Register Auction Bidder</h4>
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
                placeholder="Full Name *"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2"
              />
              <input
                placeholder="Company / Organization"
                value={companyName}
                onChange={(e) => setCompanyName(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2"
              />
              <div className="grid grid-cols-2 gap-2">
                <input
                  type="email"
                  placeholder="Email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="border border-slate-200 rounded-lg px-3 py-2"
                />
                <input
                  placeholder="Phone Number"
                  value={phoneNo}
                  onChange={(e) => setPhoneNo(e.target.value)}
                  className="border border-slate-200 rounded-lg px-3 py-2"
                />
              </div>
              <input
                placeholder="National ID / Company Reg No."
                value={nationalIdOrRegNo}
                onChange={(e) => setNationalIdOrRegNo(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2"
              />
              <select
                value={assetTag}
                onChange={(e) => setAssetTag(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2 bg-white"
              >
                <option value="GENERAL">General / Multiple Assets</option>
                {assets.map((a) => (
                  <option key={a.assetTag} value={a.assetTag}>
                    {a.assetTag} — {a.assetName}
                  </option>
                ))}
              </select>
              <input
                type="number"
                min={0}
                step="0.01"
                placeholder="Bid Amount (BWP)"
                value={bidAmountBwp}
                onChange={(e) => setBidAmountBwp(Number(e.target.value))}
                className="border border-slate-200 rounded-lg px-3 py-2"
              />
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
                Save Bidder
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
