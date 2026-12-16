export interface LocationZone {
  id: number;
  zoneCode: string;
  buildingName: string;
  floorName: string;
  areaName: string;
  exitGate: boolean;
  restricted: boolean;
  externalPremises: boolean;
  fullLocation?: string;
}

export interface ReaderGateway {
  id: number;
  readerCode: string;
  name: string;
  technology: string;
  zone: LocationZone;
  ipAddress: string;
  status: string;
  rssiThreshold: number;
  offlineBufferedCount?: number;
  lastHeartbeatAt: string;
}

export interface FixedAsset {
  id: number;
  assetTag: string;
  assetName: string;
  category: string;
  serialNumber: string;
  tagType: string;
  rfidEpc: string | null;
  bleBeaconMac: string | null;
  custodian: string;
  department: string;
  bookValueBwp: number;
  recordedZone: LocationZone | null;
  observedZone: LocationZone | null;
  lastReaderCode: string | null;
  lastRssi: number | null;
  lastSeenAt: string | null;
  signalStatus: 'ONLINE' | 'WEAK' | 'SIGNAL_LOST';
  trackingStatus: 'IN_PLACE' | 'IN_TRANSIT' | 'UNAUTHORISED_MOVE' | 'REMOVED_FROM_PREMISES' | 'MISSING';
}

export interface AlertRule {
  id: number;
  ruleType: string;
  name: string;
  description: string;
  severity: string;
  enabled: boolean;
  thresholdSeconds: number;
  notifySecurityDesk: boolean;
  notifyCustodian: boolean;
}

export interface AssetAlert {
  id: number;
  alertType: string;
  severity: string;
  asset: FixedAsset;
  fromLocation: string;
  toLocation: string;
  message: string;
  status: 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';
  triggeredAt: string;
  resolvedAt?: string;
  resolvedBy?: string;
  resolutionNotes?: string;
}

export interface MovementApproval {
  id: number;
  passNumber: string;
  asset: FixedAsset;
  fromZone: LocationZone | null;
  toZone: LocationZone;
  approvedBy: string;
  reason: string;
  validFrom: string;
  validUntil: string;
  active: boolean;
}

export interface ReconciliationException {
  id: number;
  asset: FixedAsset;
  exceptionType: string;
  recordedLocation: string;
  observedLocation: string;
  recordedCustodian: string;
  recordedDepartment: string;
  status: 'OPEN' | 'UNDER_INVESTIGATION' | 'RESOLVED';
  detectedAt: string;
  resolvedAt?: string;
  investigator?: string;
  resolutionAction?: string;
  resolutionNotes?: string;
}

export interface AuditTrailEvent {
  id: number;
  occurredAt: string;
  eventType: string;
  assetTag: string;
  assetName: string;
  fromLocation: string;
  toLocation: string;
  actor: string;
  severity: string;
  details: string;
}

export interface DashboardSummary {
  totalAssets: number;
  onlineAssets: number;
  inPlaceAssets: number;
  openAlerts: number;
  openExceptions: number;
  totalReaders: number;
  onlineReaders: number;
}

export interface LiveEventMessage {
  type: string;
  summary: string;
  timestamp: string;
  payload?: unknown;
}

export interface OperationalRecord {
  id?: number;
  recordType: string;
  referenceNo?: string;
  assetTag: string;
  assetName: string;
  title: string;
  description: string;
  partyOrVendor: string;
  status: string;
  amountBwp: number;
  recordDate?: string;
  dueDate?: string;
}

