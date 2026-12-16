import React, { useState } from 'react';
import { Radio, Tag, Send } from 'lucide-react';
import { FixedAsset, ReaderGateway } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  assets: FixedAsset[];
  readers: ReaderGateway[];
  onBindTag: (id: number, body: { tagType: string; rfidEpc: string; bleBeaconMac: string }) => Promise<void>;
  onIngestTelemetry: (tagIdentifier: string, readerCode: string, rssi: number) => Promise<void>;
}

export const AssetsAndReadersView: React.FC<Props> = ({ assets, readers, onBindTag, onIngestTelemetry }) => {
  const [search, setSearch] = useState('');
  const [editingAsset, setEditingAsset] = useState<FixedAsset | null>(null);
  const [tagType, setTagType] = useState('HYBRID');
  const [rfidEpc, setRfidEpc] = useState('');
  const [bleMac, setBleMac] = useState('');

  const [simTag, setSimTag] = useState(assets[0]?.assetTag || '');
  const [simReader, setSimReader] = useState(readers[0]?.readerCode || '');
  const [simRssi, setSimRssi] = useState(-52);

  const filtered = assets.filter(
    (a) =>
      a.assetTag.toLowerCase().includes(search.toLowerCase()) ||
      a.assetName.toLowerCase().includes(search.toLowerCase()) ||
      (a.custodian || '').toLowerCase().includes(search.toLowerCase()),
  );

  const openBind = (a: FixedAsset) => {
    setEditingAsset(a);
    setTagType(a.tagType || 'HYBRID');
    setRfidEpc(a.rfidEpc || '');
    setBleMac(a.bleBeaconMac || '');
  };

  const saveBind = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingAsset) return;
    await onBindTag(editingAsset.id, { tagType, rfidEpc, bleBeaconMac: bleMac });
    setEditingAsset(null);
  };

  return (
    <div className="space-y-6">
      {/* Asset Register & Tagging */}
      <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div>
            <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
              <Tag className="w-5 h-5 text-[#4eb849]" /> Fixed Asset Register & Existing Tag Integration (EOI 2.1)
            </h3>
            <p className="text-xs text-slate-500">Links existing Stanbic Bank asset tags to UHF RFID EPCs and BLE Beacon MACs.</p>
          </div>
          <input
            type="text"
            placeholder="Search tag, name, or custodian..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="text-xs border border-slate-300 rounded-lg px-3 py-2 w-64"
          />
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead className="bg-slate-50 text-slate-600 uppercase border-b border-slate-200">
              <tr>
                <th className="py-2.5 px-3">Asset Tag & Name</th>
                <th className="py-2.5 px-3">Tagging Tech</th>
                <th className="py-2.5 px-3">Custodian / Dept</th>
                <th className="py-2.5 px-3">Recorded Location</th>
                <th className="py-2.5 px-3">Observed Live Location</th>
                <th className="py-2.5 px-3">Signal</th>
                <th className="py-2.5 px-3">Status</th>
                <th className="py-2.5 px-3">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {filtered.map((a) => (
                <tr key={a.id} className="hover:bg-slate-50/70">
                  <td className="py-2.5 px-3">
                    <div className="font-bold text-slate-900">{a.assetTag}</div>
                    <div className="text-slate-600">{a.assetName}</div>
                  </td>
                  <td className="py-2.5 px-3">
                    <div className="font-semibold text-[#3da639]">{a.tagType}</div>
                    <div className="text-[11px] text-slate-500">{a.rfidEpc || a.bleBeaconMac || 'No active tag'}</div>
                  </td>
                  <td className="py-2.5 px-3">
                    <div className="font-medium text-slate-800">{a.custodian}</div>
                    <div className="text-slate-500">{a.department}</div>
                  </td>
                  <td className="py-2.5 px-3 text-slate-600">{a.recordedZone?.areaName || '—'}</td>
                  <td className="py-2.5 px-3 font-medium text-slate-800">{a.observedZone?.areaName || '—'}</td>
                  <td className="py-2.5 px-3"><StatusBadge value={a.signalStatus} /></td>
                  <td className="py-2.5 px-3"><StatusBadge value={a.trackingStatus} /></td>
                  <td className="py-2.5 px-3">
                    <button onClick={() => openBind(a)} className="text-xs font-semibold text-[#3da639] hover:underline">
                      Bind Tag
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Readers & Gateways + Telemetry Injection */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2 mb-3">
            <Radio className="w-5 h-5 text-[#3da639]" /> RFID & BLE Reader Gateways
          </h3>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {readers.map((r) => (
              <div key={r.id} className="border border-slate-200 rounded-lg p-3 bg-slate-50/50">
                <div className="flex items-center justify-between mb-1">
                  <span className="font-bold text-xs text-slate-900">{r.readerCode}</span>
                  <StatusBadge value={r.status} />
                </div>
                <div className="text-xs font-medium text-slate-700">{r.name}</div>
                <div className="text-[11px] text-slate-500 mt-1">
                  {r.technology} • {r.zone?.buildingName} ({r.zone?.areaName})
                </div>
                <div className="text-[11px] text-slate-400 mt-0.5">IP: {r.ipAddress}</div>
              </div>
            ))}
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
          <h3 className="text-sm font-bold text-slate-800 flex items-center gap-2 mb-3">
            <Send className="w-4 h-4 text-[#3da639]" /> Manual Gateway Telemetry Read
          </h3>
          <div className="space-y-3 text-xs">
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Asset / Tag ID</label>
              <select value={simTag} onChange={(e) => setSimTag(e.target.value)} className="w-full border border-slate-300 rounded-lg px-2.5 py-2">
                {assets.map((a) => (
                  <option key={a.id} value={a.assetTag}>{a.assetTag} — {a.assetName}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">Reader Gateway</label>
              <select value={simReader} onChange={(e) => setSimReader(e.target.value)} className="w-full border border-slate-300 rounded-lg px-2.5 py-2">
                {readers.map((r) => (
                  <option key={r.id} value={r.readerCode}>{r.readerCode} — {r.zone?.areaName}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block font-semibold text-slate-600 mb-1">RSSI (dBm): {simRssi}</label>
              <input type="range" min={-95} max={-35} value={simRssi} onChange={(e) => setSimRssi(Number(e.target.value))} className="w-full" />
            </div>
            <button
              onClick={() => onIngestTelemetry(simTag || assets[0]?.assetTag, simReader || readers[0]?.readerCode, simRssi)}
              className="w-full py-2 rounded-lg bg-[#52b847] text-white font-semibold hover:bg-[#45a33b]"
            >
              Send Tag Read Event
            </button>
          </div>
        </div>
      </div>

      {/* Bind Tag Modal */}
      {editingAsset && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4">
          <form onSubmit={saveBind} className="bg-white rounded-xl p-5 w-full max-w-md space-y-3 shadow-xl">
            <h4 className="font-bold text-sm text-slate-900">Bind Hardware Tag — {editingAsset.assetTag}</h4>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Tag Technology</label>
              <select value={tagType} onChange={(e) => setTagType(e.target.value)} className="w-full text-xs border border-slate-300 rounded-lg px-3 py-2">
                <option value="HYBRID">HYBRID (UHF RFID + BLE)</option>
                <option value="UHF_RFID">UHF_RFID</option>
                <option value="BLE_BEACON">BLE_BEACON</option>
                <option value="BARCODE_ONLY">BARCODE_ONLY</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">RFID EPC</label>
              <input value={rfidEpc} onChange={(e) => setRfidEpc(e.target.value)} className="w-full text-xs border border-slate-300 rounded-lg px-3 py-2" placeholder="E280..." />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">BLE Beacon MAC</label>
              <input value={bleMac} onChange={(e) => setBleMac(e.target.value)} className="w-full text-xs border border-slate-300 rounded-lg px-3 py-2" placeholder="AA:BB:CC:..." />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setEditingAsset(null)} className="px-3 py-1.5 text-xs rounded-lg border border-slate-300">Cancel</button>
              <button type="submit" className="px-3 py-1.5 text-xs rounded-lg bg-[#52b847] text-white font-semibold hover:bg-[#45a33b]">Save Binding</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
