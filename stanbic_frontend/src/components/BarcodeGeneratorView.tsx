import React, { useState } from 'react';
import { Printer, QrCode } from 'lucide-react';
import { FixedAsset } from '../types';

export const BarcodeGeneratorView: React.FC<{ assets: FixedAsset[] }> = ({ assets }) => {
  const [selectedId, setSelectedId] = useState<number>(assets[0]?.id || 0);
  const asset = assets.find((a) => a.id === selectedId) || assets[0];

  const bars = (asset?.assetTag || 'SBB-FA-00101')
    .split('')
    .flatMap((ch, idx) => {
      const code = ch.charCodeAt(0);
      return [((code + idx) % 3) + 1, ((code >> 2) % 2) + 1, ((code >> 4) % 3) + 1];
    });

  return (
    <div className="space-y-6">
      <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div>
            <h3 className="text-base font-bold text-slate-800 flex items-center gap-2">
              <QrCode className="w-5 h-5 text-[#72c052]" /> Barcode & Hybrid RFID/BLE Tag Generator
            </h3>
            <p className="text-xs text-slate-500">Print physical barcode labels linked to UHF RFID EPC & BLE Beacon identifiers.</p>
          </div>
          <button
            onClick={() => window.print()}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#72c052] text-white text-xs font-semibold hover:bg-[#5fa842]"
          >
            <Printer className="w-4 h-4" /> Print Tag Label
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 items-start">
          <div className="space-y-3 text-xs">
            <label className="block font-semibold text-slate-700">Select Fixed Asset</label>
            <select
              value={asset?.id || ''}
              onChange={(e) => setSelectedId(Number(e.target.value))}
              className="w-full border border-slate-300 rounded-lg px-3 py-2"
            >
              {assets.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.assetTag} — {a.assetName}
                </option>
              ))}
            </select>
            {asset && (
              <div className="p-3 rounded-lg bg-slate-50 border border-slate-200 space-y-1">
                <div><span className="font-semibold">Category:</span> {asset.category}</div>
                <div><span className="font-semibold">Serial No:</span> {asset.serialNumber}</div>
                <div><span className="font-semibold">Tag Type:</span> {asset.tagType}</div>
                <div><span className="font-semibold">RFID EPC:</span> <span className="font-mono">{asset.rfidEpc || 'N/A'}</span></div>
                <div><span className="font-semibold">BLE MAC:</span> <span className="font-mono">{asset.bleBeaconMac || 'N/A'}</span></div>
              </div>
            )}
          </div>

          {asset && (
            <div className="border-2 border-dashed border-slate-300 rounded-xl p-6 bg-white flex flex-col items-center text-center">
              <div className="text-[11px] font-extrabold tracking-widest text-[#0033A1] uppercase">Stanbic Bank Botswana</div>
              <div className="text-sm font-bold text-slate-900 mt-1">{asset.assetName}</div>
              <svg className="my-4 h-16 w-64" viewBox={`0 0 ${bars.length * 4} 50`} preserveAspectRatio="none">
                {bars.map((w, i) => (
                  <rect key={i} x={i * 4} y={0} width={i % 2 === 0 ? w : 0} height={50} fill="#0f172a" />
                ))}
              </svg>
              <div className="font-mono text-sm font-bold tracking-widest text-slate-900">{asset.assetTag}</div>
              <div className="text-[10px] text-slate-500 mt-1">
                {asset.recordedZone?.buildingName} • {asset.recordedZone?.floorName} • {asset.recordedZone?.areaName}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
