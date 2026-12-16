const API_BASE = '/api';

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(text || `HTTP ${res.status}`);
  }
  return res.json();
}

export const api = {
  getSummary: () => request<import('./types').DashboardSummary>('/dashboard/summary'),
  getAssets: () => request<import('./types').FixedAsset[]>('/assets'),
  bindTag: (id: number, body: { tagType: string; rfidEpc: string; bleBeaconMac: string }) =>
    request<import('./types').FixedAsset>(`/assets/${id}/bind-tag`, {
      method: 'PATCH',
      body: JSON.stringify(body),
    }),
  getZones: () => request<import('./types').LocationZone[]>('/zones'),
  getReaders: () => request<import('./types').ReaderGateway[]>('/readers'),
  ingestTelemetry: (tagIdentifier: string, readerCode: string, rssi = -55) =>
    request('/telemetry/ingest', {
      method: 'POST',
      body: JSON.stringify({ tagIdentifier, readerCode, rssi }),
    }),
  triggerSimulation: (scenario: string, assetTag?: string) =>
    request('/simulator/trigger', {
      method: 'POST',
      body: JSON.stringify({ scenario, assetTag: assetTag || '' }),
    }),
  getAlerts: () => request<import('./types').AssetAlert[]>('/alerts'),
  updateAlertStatus: (id: number, status: string, resolvedBy: string, resolutionNotes: string) =>
    request<import('./types').AssetAlert>(`/alerts/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status, resolvedBy, resolutionNotes }),
    }),
  getAlertRules: () => request<import('./types').AlertRule[]>('/alert-rules'),
  updateAlertRule: (id: number, rule: import('./types').AlertRule) =>
    request<import('./types').AlertRule>(`/alert-rules/${id}`, {
      method: 'PUT',
      body: JSON.stringify(rule),
    }),
  getApprovals: () => request<import('./types').MovementApproval[]>('/approvals'),
  createApproval: (assetId: number, toZoneId: number, approvedBy: string, reason: string) =>
    request<import('./types').MovementApproval>('/approvals', {
      method: 'POST',
      body: JSON.stringify({ assetId, toZoneId, approvedBy, reason }),
    }),
  getReconciliation: () => request<import('./types').ReconciliationException[]>('/reconciliation'),
  runReconciliation: () =>
    request<import('./types').ReconciliationException[]>('/reconciliation/run', { method: 'POST' }),
  resolveReconciliation: (id: number, resolutionAction: string, investigator: string, resolutionNotes: string) =>
    request<import('./types').ReconciliationException>(`/reconciliation/${id}/resolve`, {
      method: 'PATCH',
      body: JSON.stringify({ resolutionAction, investigator, resolutionNotes }),
    }),
  getAuditTrail: (assetTag?: string) =>
    request<import('./types').AuditTrailEvent[]>(
      assetTag ? `/audit-trail?assetTag=${encodeURIComponent(assetTag)}` : '/audit-trail',
    ),
  getGovernanceReport: () => request<Record<string, unknown>>('/reports/governance'),
  createAsset: (asset: Partial<import('./types').FixedAsset>) =>
    request<import('./types').FixedAsset>('/assets', {
      method: 'POST',
      body: JSON.stringify(asset),
    }),
  createZone: (zone: Partial<import('./types').LocationZone>) =>
    request<import('./types').LocationZone>('/zones', {
      method: 'POST',
      body: JSON.stringify(zone),
    }),
  getOperations: (type?: string) =>
    request<import('./types').OperationalRecord[]>(
      type ? `/operations?type=${encodeURIComponent(type)}` : '/operations',
    ),
  createOperation: (rec: import('./types').OperationalRecord) =>
    request<import('./types').OperationalRecord>('/operations', {
      method: 'POST',
      body: JSON.stringify(rec),
    }),
  updateOperationStatus: (id: number, status: string) =>
    request<import('./types').OperationalRecord>(`/operations/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
  toggleReaderOffline: (id: number) =>
    request<import('./types').ReaderGateway>(`/readers/${id}/toggle-offline`, {
      method: 'POST',
    }),
  performLifecycleAction: (id: number, action: string, notes = '') =>
    request<import('./types').FixedAsset>(`/assets/${id}/lifecycle-action`, {
      method: 'POST',
      body: JSON.stringify({ action, notes }),
    }),
};
