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

export interface TenantOrganization {
  orgId: string;
  orgName: string;
  description?: string | null;
  email?: string | null;
  phoneNo?: string | null;
  website?: string | null;
  industry?: string | null;
  employeeRange?: string | null;
  plan: 'TRIAL' | 'STANDARD' | 'ENTERPRISE';
  currency?: string | null;
  dateFormat?: string | null;
  timezone?: string | null;
  addressLine?: string | null;
  city?: string | null;
  country?: string | null;
  active: boolean;
  trialEndsAt?: string | null;
  createdAt?: string | null;
}

export interface OrganizationFeatureConfig {
  id: number;
  orgId: string;
  featureCode: string;
  enabled: boolean;
  configJson?: string | null;
  updatedAt?: string | null;
}

export interface AppUserRecord {
  id: number;
  orgId: string;
  email: string;
  fullName: string;
  initials: string;
  phoneNo?: string | null;
  department?: string | null;
  role: 'SYSTEM_ADMIN' | 'SECURITY_OPS' | 'AUDIT_OFFICER' | 'FACILITIES_MANAGER';
  mfaEnabled: boolean;
  active: boolean;
  language?: string | null;
  dateFormat?: string | null;
  timezone?: string | null;
  lastLoginAt?: string | null;
}

export interface UserSessionRecord {
  sessionId: string;
  userId: number | string;
  orgId: string;
  email: string;
  status: 'ACTIVE' | 'EXPIRED' | 'REVOKED' | string;
  ipAddress?: string | null;
  userAgent?: string | null;
  createdAt: string;
  lastActivityAt?: string | null;
  expiresAt: string;
}

export interface RetentionPolicyRecord {
  orgId: string;
  telemetryDays: number;
  auditDays: number;
  updatedBy?: string | null;
  updatedAt?: string | null;
}


export interface BidderRecord {
  id?: number;
  orgId?: string;
  bidderCode?: string;
  fullName: string;
  companyName?: string;
  email?: string;
  phoneNo?: string;
  nationalIdOrRegNo?: string;
  assetTag?: string;
  bidAmountBwp?: number;
  status?: string;
  createdAt?: string;
}

export interface AuctionRecord {
  id?: number;
  orgId?: string;
  auctionCode?: string;
  title: string;
  assetTag?: string;
  assetName?: string;
  reservePriceBwp?: number;
  highestBidBwp?: number;
  winningBidderName?: string;
  status?: string;
  startDate?: string;
  endDate?: string;
  createdAt?: string;
}

export interface InsurancePolicyRecord {
  id?: number;
  orgId?: string;
  policyNumber?: string;
  insurerName: string;
  coverageType?: string;
  assetTag?: string;
  assetName?: string;
  insuredValueBwp?: number;
  premiumBwp?: number;
  status?: string;
  startDate?: string;
  expiryDate?: string;
  createdAt?: string;
}
