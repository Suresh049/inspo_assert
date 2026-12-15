/** Canonical incident type values (match UI dropdown and API payload). */
export const INCIDENT_TYPE_SCHEDULED = 'SCHEDULED';
export const INCIDENT_TYPE_NON_SCHEDULED = 'NON_SCHEDULED';

export const INCIDENT_TYPE_OPTIONS: ReadonlyArray<{ value: string; label: string }> = [
  { value: INCIDENT_TYPE_SCHEDULED, label: 'Preventive' },
  { value: INCIDENT_TYPE_NON_SCHEDULED, label: 'Breakdown' }
];

/** Maps legacy API values (PREVENTIVE, BREAKDOWN) and UI aliases to canonical types. */
export function normalizeIncidentType(value: unknown): string | null {
  const raw = (value ?? '')
    .toString()
    .trim()
    .toUpperCase()
    .replace(/-/g, '_')
    .replace(/\s+/g, '_');
  if (raw === 'PREVENTIVE' || raw === 'SCHEDULED' || raw === 'CORRECTIVE') {
    return INCIDENT_TYPE_SCHEDULED;
  }
  if (raw === 'BREAKDOWN' || raw === 'NON_SCHEDULED' || raw === 'NONSCHEDULED') {
    return INCIDENT_TYPE_NON_SCHEDULED;
  }
  return raw || null;
}

export function formatIncidentTypeLabel(value: unknown): string {
  const type = normalizeIncidentType(value);
  if (type === INCIDENT_TYPE_SCHEDULED) return 'Preventive';
  if (type === INCIDENT_TYPE_NON_SCHEDULED) return 'Breakdown';
  return (value ?? '').toString() || '—';
}

export function isScheduledIncidentType(value: unknown): boolean {
  return normalizeIncidentType(value) === INCIDENT_TYPE_SCHEDULED;
}

export function isNonScheduledIncidentType(value: unknown): boolean {
  return normalizeIncidentType(value) === INCIDENT_TYPE_NON_SCHEDULED;
}

export function hasLinkedInspectionId(value: unknown): boolean {
  if (value == null) return false;
  const s = String(value).trim();
  return !!s && s !== 'undefined' && s !== 'null';
}

/** Create inspection: non-scheduled incident with no linked inspection and null/empty `inspectionStatus`. */
/** Header stat counts for the incident list (matches `IncidentCount` / template bindings). */
export interface IncidentStatusCount {
  totalCount: number;
  newCount: number;
  inprogres: number;
  holdCount: number;
  closedCount: number;
  cancelledCount: number;
}

/** Map `statusSummary` from POST incident/page into header card counts. */
export function mapIncidentStatusSummaryToCount(
  statusSummary: Record<string, number> | null | undefined,
  totalElements?: number
): IncidentStatusCount | null {
  if (!statusSummary || typeof statusSummary !== 'object') {
    return null;
  }

  const n = (key: string) => {
    const value = statusSummary[key];
    const num = Number(value);
    return Number.isFinite(num) ? num : 0;
  };

  const newCount = n('NEW');
  const inProgress = n('IN_PROGRESS');
  const holdCount = n('ON_HOLD') + n('ONHOLD');
  const closedCount = n('CLOSED') + n('CLOSE');
  const cancelledCount = n('CANCELLED');
  const totalFromSummary = newCount + inProgress + holdCount + closedCount + cancelledCount;
  const totalCount =
    totalElements != null && Number.isFinite(totalElements) && totalElements >= 0
      ? totalElements
      : totalFromSummary;

  return {
    totalCount,
    newCount,
    inprogres: inProgress,
    holdCount,
    closedCount,
    cancelledCount
  };
}

export function canCreateInspectionForIncident(row: {
  incidentType?: unknown;
  inspectionStatus?: unknown;
  inspectionId?: unknown;
}): boolean {
  if (!isNonScheduledIncidentType(row?.incidentType)) {
    return false;
  }
  if (hasLinkedInspectionId(row?.inspectionId)) {
    return false;
  }
  const raw = row?.inspectionStatus;
  if (raw == null) {
    return true;
  }
  const s = String(raw).trim();
  return s === '' || s.toLowerCase() === 'null' || s.toLowerCase() === 'undefined';
}
