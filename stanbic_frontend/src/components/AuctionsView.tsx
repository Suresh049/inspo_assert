import React, { useState } from 'react';
import { Hammer, Plus, X } from 'lucide-react';
import type { AuctionRecord, FixedAsset } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  auctions: AuctionRecord[];
  assets: FixedAsset[];
  onCreate: (auction: AuctionRecord) => Promise<void>;
  onUpdateStatus: (id: number, status: string) => Promise<void>;
}

export const AuctionsView: React.FC<Props> = ({
  auctions,
  assets,
  onCreate,
  onUpdateStatus,
}) => {
  const [showModal, setShowModal] = useState(false);
  const [title, setTitle] = useState('');
  const [assetTag, setAssetTag] = useState(assets[0]?.assetTag || '');
  const [reservePriceBwp, setReservePriceBwp] = useState(0);
  const [highestBidBwp, setHighestBidBwp] = useState(0);
  const [winningBidderName, setWinningBidderName] = useState('');

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    const asset = assets.find((a) => a.assetTag === assetTag);
    await onCreate({
      title,
      assetTag: assetTag || 'GENERAL',
      assetName: asset?.assetName || 'General Asset',
      reservePriceBwp,
      highestBidBwp,
      winningBidderName: winningBidderName || undefined,
      status: 'SCHEDULED',
    });
    setShowModal(false);
    setTitle('');
    setReservePriceBwp(0);
    setHighestBidBwp(0);
    setWinningBidderName('');
  };

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
            <Hammer className="w-5 h-5 text-[#72c052]" /> Asset Auctions &amp; Reserve Bidding
          </h3>
          <p className="text-xs text-slate-500">
            Schedule asset disposal auctions, monitor reserve prices, and track winning bids.
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowModal(true)}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#72c052] text-white text-xs font-semibold hover:bg-[#5fa842] transition"
        >
          <Plus className="w-4 h-4" /> Create Auction
        </button>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-xs text-left">
          <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
            <tr>
              <th className="py-2.5 px-3">Auction Code</th>
              <th className="py-2.5 px-3">Title &amp; Asset</th>
              <th className="py-2.5 px-3">Reserve (BWP)</th>
              <th className="py-2.5 px-3">Highest Bid (BWP)</th>
              <th className="py-2.5 px-3">Leading Bidder</th>
              <th className="py-2.5 px-3">Status</th>
              <th className="py-2.5 px-3">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {auctions.map((a) => (
              <tr key={a.id} className="hover:bg-slate-50/70">
                <td className="py-2.5 px-3 font-bold text-slate-900">{a.auctionCode}</td>
                <td className="py-2.5 px-3">
                  <div className="font-semibold text-slate-800">{a.title}</div>
                  <div className="text-[11px] text-slate-500 font-mono">
                    {a.assetTag || 'GENERAL'} {a.assetName ? `— ${a.assetName}` : ''}
                  </div>
                </td>
                <td className="py-2.5 px-3 text-slate-700">
                  {a.reservePriceBwp != null ? `BWP ${Number(a.reservePriceBwp).toLocaleString()}` : '—'}
                </td>
                <td className="py-2.5 px-3 font-semibold text-slate-800">
                  {a.highestBidBwp != null ? `BWP ${Number(a.highestBidBwp).toLocaleString()}` : '—'}
                </td>
                <td className="py-2.5 px-3 text-slate-700">{a.winningBidderName || '—'}</td>
                <td className="py-2.5 px-3">
                  <StatusBadge value={a.status || 'SCHEDULED'} />
                </td>
                <td className="py-2.5 px-3">
                  {a.id != null && (
                    <select
                      value={a.status || 'SCHEDULED'}
                      onChange={(e) => onUpdateStatus(a.id!, e.target.value)}
                      className="border border-slate-200 rounded-md px-2 py-1 text-[11px] bg-white"
                    >
                      <option value="SCHEDULED">SCHEDULED</option>
                      <option value="LIVE">LIVE</option>
                      <option value="CLOSED">CLOSED</option>
                      <option value="AWARDED">AWARDED</option>
                      <option value="CANCELLED">CANCELLED</option>
                    </select>
                  )}
                </td>
              </tr>
            ))}
            {auctions.length === 0 && (
              <tr>
                <td colSpan={7} className="py-8 text-center text-slate-400">
                  No auctions scheduled yet. Click &ldquo;Create Auction&rdquo; to add one.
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
              <h4 className="text-sm font-bold text-slate-800">Create Asset Auction</h4>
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
                placeholder="Auction Title *"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2"
              />
              <select
                value={assetTag}
                onChange={(e) => setAssetTag(e.target.value)}
                className="border border-slate-200 rounded-lg px-3 py-2 bg-white"
              >
                <option value="GENERAL">General / Lot</option>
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
                  placeholder="Reserve Price (BWP)"
                  value={reservePriceBwp}
                  onChange={(e) => setReservePriceBwp(Number(e.target.value))}
                  className="border border-slate-200 rounded-lg px-3 py-2"
                />
                <input
                  type="number"
                  min={0}
                  step="0.01"
                  placeholder="Highest Bid (BWP)"
                  value={highestBidBwp}
                  onChange={(e) => setHighestBidBwp(Number(e.target.value))}
                  className="border border-slate-200 rounded-lg px-3 py-2"
                />
              </div>
              <input
                placeholder="Leading / Winning Bidder (optional)"
                value={winningBidderName}
                onChange={(e) => setWinningBidderName(e.target.value)}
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
                Save Auction
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
