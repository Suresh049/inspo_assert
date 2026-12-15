import { formatIncidentTypeLabel, isScheduledIncidentType } from './incident-type.util';

export interface IncidentReportDashboardSlice {
  name: string;
  count: number;
  color: string;
}

export interface IncidentReportDashboardSummary {
  totalCount: number;
  newCount: number;
  inProgressCount: number;
  onHoldCount: number;
  closedCount: number;
  cancelledCount: number;
  inspectionSourceCount: number;
  scheduledTypeCount: number;
  nonScheduledTypeCount: number;
}

export interface IncidentReportDashboardData {
  summary: IncidentReportDashboardSummary;
  byStatus: IncidentReportDashboardSlice[];
  byPriority: IncidentReportDashboardSlice[];
  byScheduleType: IncidentReportDashboardSlice[];
}

export const INCIDENT_REPORT_DASHBOARD_COLORS = {
  status: ['#40916c', '#2d6a4f', '#e9c46a', '#588157', '#95d5b2', '#e76f51'],
  priority: ['#b7e4c7', '#72c052', '#e76f51', '#d62828'],
  schedule: ['#40916c', '#e9c46a']
};

const DELETED_STATUS_KEYS = new Set(['DELETE', 'DELETED']);

function normalizeStatusKey(status: unknown): string {
  return String(status ?? '')
    .trim()
    .toUpperCase()
    .replace(/\s+/g, '_');
}

function isDeletedChartBucket(name: unknown): boolean {
  return DELETED_STATUS_KEYS.has(normalizeStatusKey(name));
}

function formatBucketLabel(bucket: string): string {
  const map: Record<string, string> = {
    NEW: 'New',
    IN_PROGRESS: 'In progress',
    ON_HOLD: 'On hold',
    ONHOLD: 'On hold',
    CLOSED: 'Closed',
    CLOSE: 'Closed',
    CANCELLED: 'Cancelled',
    low: 'Low',
    medium: 'Medium',
    high: 'High',
    critical: 'Critical'
  };
  const key = String(bucket ?? '').trim();
  if (map[key]) return map[key];
  return key.replace(/_/g, ' ');
}

function slicesFromCounts(counts: Record<string, number>, colors: string[]): IncidentReportDashboardSlice[] {
  return Object.entries(counts)
    .filter(([name, count]) => count > 0 && !isDeletedChartBucket(name))
    .map(([name, count], index) => ({
      name: formatBucketLabel(name),
      count,
      color: colors[index % colors.length]
    }));
}

/** Build dashboard summary + pie chart slices from incident/page API rows. */
export function buildIncidentReportDashboard(
  incidents: any[],
  statusSummary: Record<string, number> | null | undefined,
  totalElements?: number
): IncidentReportDashboardData {
  const activeIncidents = (Array.isArray(incidents) ? incidents : []).filter(
    (row) => !isDeletedChartBucket(row?.status)
  );

  let scheduledTypeCount = 0;
  let nonScheduledTypeCount = 0;
  let inspectionSourceCount = 0;
  const priorityCounts: Record<string, number> = {};

  activeIncidents.forEach((incident) => {
    if (isScheduledIncidentType(incident?.incidentType)) {
      scheduledTypeCount += 1;
    } else {
      nonScheduledTypeCount += 1;
    }
    if (String(incident?.source ?? '').trim().toUpperCase() === 'INSPECTION') {
      inspectionSourceCount += 1;
    }
    const priorityKey = String(incident?.priority ?? 'medium').trim().toLowerCase() || 'medium';
    priorityCounts[priorityKey] = (priorityCounts[priorityKey] ?? 0) + 1;
  });

  const statusCounts: Record<string, number> = {};
  Object.entries(statusSummary ?? {}).forEach(([key, value]) => {
    const normalized = normalizeStatusKey(key);
    if (!normalized || isDeletedChartBucket(normalized)) return;
    statusCounts[normalized] = Number(value ?? 0);
  });

  const totalFromStatus = Object.values(statusCounts).reduce((sum, count) => sum + count, 0);
  const totalCount =
    totalElements != null && Number.isFinite(totalElements) && totalElements >= 0
      ? totalElements
      : totalFromStatus > 0
        ? totalFromStatus
        : scheduledTypeCount + nonScheduledTypeCount;

  return {
    summary: {
      totalCount,
      newCount: statusCounts['NEW'] ?? 0,
      inProgressCount: statusCounts['IN_PROGRESS'] ?? 0,
      onHoldCount: (statusCounts['ONHOLD'] ?? 0) + (statusCounts['ON_HOLD'] ?? 0),
      closedCount: (statusCounts['CLOSED'] ?? 0) + (statusCounts['CLOSE'] ?? 0),
      cancelledCount: statusCounts['CANCELLED'] ?? 0,
      inspectionSourceCount,
      scheduledTypeCount,
      nonScheduledTypeCount
    },
    byStatus: slicesFromCounts(statusCounts, INCIDENT_REPORT_DASHBOARD_COLORS.status),
    byPriority: slicesFromCounts(priorityCounts, INCIDENT_REPORT_DASHBOARD_COLORS.priority),
    byScheduleType: [
      { name: 'Scheduled', count: scheduledTypeCount, color: INCIDENT_REPORT_DASHBOARD_COLORS.schedule[0] },
      { name: 'Non-scheduled', count: nonScheduledTypeCount, color: INCIDENT_REPORT_DASHBOARD_COLORS.schedule[1] }
    ].filter((slice) => slice.count > 0)
  };
}

export function mapIncidentDashboardSlicesToChartData(
  slices: IncidentReportDashboardSlice[] | undefined
): Array<{ name: string; y: number; color: string }> {
  if (!Array.isArray(slices)) return [];
  return slices
    .filter((slice) => slice && slice.count > 0 && !isDeletedChartBucket(slice.name))
    .map((slice) => ({
      name: slice.name,
      y: slice.count,
      color: slice.color
    }));
}

export interface IncidentCostChartPoint {
  name: string;
  y: number;
  color: string;
}

export interface IncidentCostChartData {
  byType: IncidentCostChartPoint[];
  byPriority: IncidentCostChartPoint[];
  trendCategories: string[];
  trendValues: number[];
}

function getIncidentRowCost(row: any): number {
  const cost = Number(row?.incidentCost ?? 0);
  return Number.isFinite(cost) && cost > 0 ? cost : 0;
}

function getIncidentRowDateKey(row: any): string {
  const raw = row?.reportedDate ?? row?.createdOn ?? row?.startDate ?? row?.scheduleDetails?.startDate;
  if (raw instanceof Date && !Number.isNaN(raw.getTime())) {
    return raw.toISOString().slice(0, 7);
  }
  const text = String(raw ?? '').trim();
  return text.length >= 7 ? text.slice(0, 7) : '';
}

/** Build cost-based chart series from incident report rows. */
export function buildIncidentCostChartData(rows: any[]): IncidentCostChartData {
  const costRows = (Array.isArray(rows) ? rows : []).filter((row) => getIncidentRowCost(row) > 0);
  const typeSums: Record<string, number> = {};
  const prioritySums: Record<string, number> = {};
  const monthlySums: Record<string, number> = {};

  costRows.forEach((row) => {
    const cost = getIncidentRowCost(row);
    const typeLabel = formatIncidentTypeLabel(row?.incidentType) || 'Unknown';
    typeSums[typeLabel] = (typeSums[typeLabel] ?? 0) + cost;

    const priorityKey = String(row?.priority ?? 'medium').trim().toLowerCase() || 'medium';
    const priorityLabel = formatBucketLabel(priorityKey);
    prioritySums[priorityLabel] = (prioritySums[priorityLabel] ?? 0) + cost;

    const monthKey = getIncidentRowDateKey(row);
    if (monthKey) {
      monthlySums[monthKey] = (monthlySums[monthKey] ?? 0) + cost;
    }
  });

  const typeColors = ['#40916c', '#e9c46a', '#72c052', '#588157'];
  const trendCategories = Object.keys(monthlySums).sort();

  return {
    byType: Object.entries(typeSums).map(([name, y], index) => ({
      name,
      y,
      color: typeColors[index % typeColors.length]
    })),
    byPriority: Object.entries(prioritySums).map(([name, y], index) => ({
      name,
      y,
      color: INCIDENT_REPORT_DASHBOARD_COLORS.priority[index % INCIDENT_REPORT_DASHBOARD_COLORS.priority.length]
    })),
    trendCategories,
    trendValues: trendCategories.map((key) => monthlySums[key])
  };
}
