import React, { useState } from 'react';
import { Eye, Plus, Radio, RefreshCw, Send, Tag, WifiOff, X } from 'lucide-react';
import { FixedAsset, LocationZone, OperationalRecord, ReaderGateway } from '../types';
import { StatusBadge } from './StatusBadge';

interface Props {
  assets: FixedAsset[];
  zones: LocationZone[];
  readers: ReaderGateway[];
  operations: OperationalRecord[];
  onBindTag: (id: number, body: { tagType: string; rfidEpc: string; bleBeaconMac: string }) => Promise<void>;
  onCreateAsset: (asset: Partial<FixedAsset>) => Promise<void>;
  onLifecycleAction: (id: number, action: string, notes?: string) => Promise<void>;
  onToggleReaderOffline: (id: number) => Promise<void>;
  onIngestTelemetry: (tagIdentifier: string, readerCode: string, rssi: number) => Promise<void>;
}

export const AssetsAndReadersView: React.FC<Props> = ({
  assets,
  zones,
  readers,
  operations,
  onBindTag,
  onCreateAsset,
  onLifecycleAction,
  onToggleReaderOffline,
  onIngestTelemetry,
}) => {
  const [search, setSearch] = useState('');
  const [editingAsset, setEditingAsset] = useState<FixedAsset | null>(null);
  const [detailAsset, setDetailAsset] = useState<FixedAsset | null>(null);
  const [showCreate, setShowCreate] = useState(false);

  const [tagType, setTagType] = useState('HYBRID');
  const [rfidEpc, setRfidEpc] = useState('');
  const [bleMac, setBleMac] = useState('');

  // Create Asset state
  const [newTag, setNewTag] = useState('');
  const [newName, setNewName] = useState('');
  const [newCategory, setNewCategory] = useState('IT Equipment');
  const [newSerial, setNewSerial] = useState('');
  const [newCustodian, setNewCustodian] = useState('');
  const [newDept, setNewDept] = useState('IT Operations');
  const [newCost, setNewCost] = useState(25000);
  const [newZoneId, setNewZoneId] = useState<number>(zones[0]?.id || 0);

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

  const saveNewAsset = async (e: React.FormEvent) => {
    e.preventDefault();
    const zone = zones.find((z) => z.id === (newZoneId || zones[0]?.id)) || null;
    await onCreateAsset({
      assetTag: newTag,
      assetName: newName,
      category: newCategory,
      serialNumber: newSerial,
      tagType: 'BARCODE_ONLY',
      custodian: newCustodian,
      department: newDept,
      bookValueBwp: newCost,
      recordedZone: zone,
      observedZone: zone,
    });
    setShowCreate(false);
    setNewTag('');
    setNewName('');
    setNewSerial('');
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
          <div className="flex items-center gap-2">
            <input
              type="text"
              placeholder="Search tag, name, or custodian..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="text-xs border border-slate-300 rounded-lg px-3 py-2 w-60"
            />
            <button
              onClick={() => setShowCreate(true)}
              className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-[#52b847] text-white text-xs font-semibold hover:bg-[#45a33b]"
            >
              <Plus className="w-4 h-4" /> Add Asset
            </button>
          </div>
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
                <th className="py-2.5 px-3">Actions</th>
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
                    <div className="text-[11px] text-slate-500">{a.rfidEpc || a.bleBeaconMac || 'Barcode Only'}</div>
                  </td>
                  <td className="py-2.5 px-3">
                    <div className="font-medium text-slate-800">{a.custodian}</div>
                    <div className="text-slate-500">{a.department}</div>
                  </td>
                  <td className="py-2.5 px-3 text-slate-600">{a.recordedZone?.areaName || '—'}</td>
                  <td className="py-2.5 px-3 font-medium text-slate-800">{a.observedZone?.areaName || '—'}</td>
                  <td className="py-2.5 px-3"><StatusBadge value={a.signalStatus} /></td>
                  <td className="py-2.5 px-3"><StatusBadge value={a.trackingStatus} /></td>
                  <td className="py-2.5 px-3 space-x-2 whitespace-nowrap">
                    <button onClick={() => setDetailAsset(a)} className="inline-flex items-center gap-1 text-xs font-semibold text-slate-700 hover:text-[#3da639]">
                      <Eye className="w-3.5 h-3.5" /> 360°
                    </button>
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
            <Radio className="w-5 h-5 text-[#4eb849]" /> RFID & BLE Reader Gateways (Store-and-Forward Resilience)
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
                <div className="flex items-center justify-between mt-2 pt-2 border-t border-slate-200/70 text-[11px]">
                  <span className="text-slate-400">IP: {r.ipAddress} • Buffer: <strong>{r.offlineBufferedCount ?? 0}</strong></span>
                  <button
                    onClick={() => onToggleReaderOffline(r.id)}
                    className="inline-flex items-center gap-1 font-semibold text-[#3da639] hover:underline"
                  >
                    {r.status === 'ONLINE' ? <><WifiOff className="w-3 h-3" /> Sim Offline</> : <><RefreshCw className="w-3 h-3" /> Reconnect &amp; Replay</>}
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
          <h3 className="text-sm font-bold text-slate-800 flex items-center gap-2 mb-3">
            <Send className="w-4 h-4 text-[#4eb849]" /> Manual Gateway Telemetry Read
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

      {/* Create Asset Modal */}
      {showCreate && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4">
          <form onSubmit={saveNewAsset} className="bg-white rounded-xl p-5 w-full max-w-md space-y-3 shadow-xl text-xs">
            <h4 className="font-bold text-sm text-slate-900">Register New Fixed Asset</h4>
            <input required placeholder="Asset Tag (e.g. SBB-FA-00109)" value={newTag} onChange={(e) => setNewTag(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
            <input required placeholder="Asset Name" value={newName} onChange={(e) => setNewName(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
            <div className="grid grid-cols-2 gap-2">
              <input placeholder="Category" value={newCategory} onChange={(e) => setNewCategory(e.target.value)} className="border border-slate-300 rounded-lg px-3 py-2" />
              <input placeholder="Serial Number" value={newSerial} onChange={(e) => setNewSerial(e.target.value)} className="border border-slate-300 rounded-lg px-3 py-2" />
            </div>
            <div className="grid grid-cols-2 gap-2">
              <input required placeholder="Custodian" value={newCustodian} onChange={(e) => setNewCustodian(e.target.value)} className="border border-slate-300 rounded-lg px-3 py-2" />
              <input placeholder="Department" value={newDept} onChange={(e) => setNewDept(e.target.value)} className="border border-slate-300 rounded-lg px-3 py-2" />
            </div>
            <div className="grid grid-cols-2 gap-2">
              <input type="number" placeholder="Book Value (BWP)" value={newCost} onChange={(e) => setNewCost(Number(e.target.value))} className="border border-slate-300 rounded-lg px-3 py-2" />
              <select value={newZoneId || zones[0]?.id} onChange={(e) => setNewZoneId(Number(e.target.value))} className="border border-slate-300 rounded-lg px-3 py-2">
                {zones.map((z) => <option key={z.id} value={z.id}>{z.areaName}</option>)}
              </select>
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowCreate(false)} className="px-3 py-1.5 border rounded-lg">Cancel</button>
              <button type="submit" className="px-3 py-1.5 bg-[#52b847] text-white font-semibold rounded-lg hover:bg-[#45a33b]">Create Asset</button>
            </div>
          </form>
        </div>
      )}

      {/* Asset 360° Detail Drawer */}
      {detailAsset && (
        <div className="fixed inset-0 bg-black/40 flex justify-end z-50">
          <div className="bg-white w-full max-w-lg h-full p-5 overflow-y-auto shadow-2xl space-y-4 text-xs">
            <div className="flex items-center justify-between pb-3 border-b border-slate-200">
              <div>
                <div className="text-[11px] font-bold text-[#3da639]">ASSET 360° LIFECYCLE VIEW</div>
                <h4 className="text-base font-extrabold text-slate-900">{detailAsset.assetTag} — {detailAsset.assetName}</h4>
              </div>
              <button onClick={() => setDetailAsset(null)} className="p-1.5 rounded-lg hover:bg-slate-100"><X className="w-4 h-4" /></button>
            </div>

            <div className="grid grid-cols-2 gap-3 bg-slate-50 p-3 rounded-lg border border-slate-200">
              <div><span className="text-slate-500">Category:</span> <strong>{detailAsset.category}</strong></div>
              <div><span className="text-slate-500">Serial:</span> <strong>{detailAsset.serialNumber}</strong></div>
              <div><span className="text-slate-500">Custodian:</span> <strong>{detailAsset.custodian}</strong></div>
              <div><span className="text-slate-500">Department:</span> <strong>{detailAsset.department}</strong></div>
              <div><span className="text-slate-500">Book Value:</span> <strong>BWP {Number(detailAsset.bookValueBwp || 0).toLocaleString()}</strong></div>
              <div><span className="text-slate-500">Annual Depr (20%):</span> <strong>BWP {(Number(detailAsset.bookValueBwp || 0) * 0.2).toLocaleString()}</strong></div>
              <div className="col-span-2"><span className="text-slate-500">Recorded Zone:</span> <strong>{detailAsset.recordedZone?.buildingName} / {detailAsset.recordedZone?.floorName} / {detailAsset.recordedZone?.areaName}</strong></div>
              <div className="col-span-2"><span className="text-slate-500">Observed Zone:</span> <strong>{detailAsset.observedZone?.buildingName} / {detailAsset.observedZone?.floorName} / {detailAsset.observedZone?.areaName}</strong></div>
            </div>

            <div>
              <div className="font-bold text-slate-800 mb-2">Lifecycle Actions (InspoAsset Core)</div>
              <div className="flex flex-wrap gap-2">
                <button onClick={async () => { await onLifecycleAction(detailAsset.id, 'REPAIR'); setDetailAsset(null); }} className="px-2.5 py-1.5 rounded bg-[#52b847] text-white font-semibold">Restore / Repair</button>
                <button onClick={async () => { await onLifecycleAction(detailAsset.id, 'CLONE'); setDetailAsset(null); }} className="px-2.5 py-1.5 rounded border border-slate-300 font-semibold">Clone Asset</button>
                <button onClick={async () => { await onLifecycleAction(detailAsset.id, 'MARK_LOST'); setDetailAsset(null); }} className="px-2.5 py-1.5 rounded bg-amber-600 text-white font-semibold">Mark Lost</button>
                <button onClick={async () => { await onLifecycleAction(detailAsset.id, 'DISPOSE'); setDetailAsset(null); }} className="px-2.5 py-1.5 rounded bg-red-600 text-white font-semibold">Dispose</button>
              </div>
            </div>

            <div>
              <div className="font-bold text-slate-800 mb-2">Linked Incidents, Maintenance, Contracts &amp; Audits</div>
              <div className="space-y-2">
                {operations.filter((o) => o.assetTag === detailAsset.assetTag).length === 0 ? (
                  <div className="text-slate-400 italic">No linked operational records.</div>
                ) : (
                  operations.filter((o) => o.assetTag === detailAsset.assetTag).map((o) => (
                    <div key={o.id} className="p-2.5 rounded border border-slate-200 bg-slate-50">
                      <div className="flex justify-between font-bold"><span>{o.referenceNo} ({o.recordType})</span><StatusBadge value={o.status} /></div>
                      <div className="text-slate-700 mt-0.5">{o.title}</div>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>
        </div>
      )}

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
