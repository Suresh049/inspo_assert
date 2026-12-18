import type {
  AlertRule,
  AppUserRecord,
  AssetAlert,
  AuctionRecord,
  AuditTrailEvent,
  BidderRecord,
  DashboardSummary,
  FixedAsset,
  InsurancePolicyRecord,
  LocationZone,
  MovementApproval,
  OperationalRecord,
  OrganizationFeatureConfig,
  ReaderGateway,
  ReconciliationException,
  RetentionPolicyRecord,
  TenantOrganization,
  UserSessionRecord,
} from './types';
import type { LoginHistoryRecord, PasswordPolicyConfig } from './auth/authTypes';

const API_BASE = '/api';
const SESSION_STORAGE_KEY = 'stanbic_auth_session_v1';
const ACTIVE_TENANT_STORAGE_KEY = 'stanbic_active_tenant_v1';
const TOKEN_REFRESH_BUFFER_MS = 60_000;

export const BACKEND_UNREACHABLE_MESSAGE =
  'Backend API unreachable (port 8085). Start the Spring Boot backend or check database connection.';

export const AUTH_UNAUTHORIZED_EVENT = 'stanbic-auth-unauthorized';

interface StoredAuthHeaderState {
  token: string | null;
  refreshToken: string | null;
  expiresAt: number | null;
  orgId: string | null;
  authMode: string | null;
}

function readStoredAuthHeaders(): StoredAuthHeaderState {
  if (typeof window === 'undefined') {
    return { token: null, refreshToken: null, expiresAt: null, orgId: null, authMode: null };
  }
  try {
    const rawSession =
      window.sessionStorage.getItem(SESSION_STORAGE_KEY) ??
      window.localStorage.getItem(SESSION_STORAGE_KEY);
    const activeTenantOverride =
      window.sessionStorage.getItem(ACTIVE_TENANT_STORAGE_KEY) ??
      window.localStorage.getItem(ACTIVE_TENANT_STORAGE_KEY);

    if (!rawSession) {
      return {
        token: null,
        refreshToken: null,
        expiresAt: null,
        orgId: activeTenantOverride || null,
        authMode: null,
      };
    }

    const parsed = JSON.parse(rawSession) as {
      token?: string;
      refreshToken?: string;
      expiresAt?: number;
      authMode?: string;
      user?: { orgId?: string };
      tenant?: { orgId?: string };
    };
    const token = typeof parsed?.token === 'string' && parsed.token ? parsed.token : null;
    const refreshToken =
      typeof parsed?.refreshToken === 'string' && parsed.refreshToken ? parsed.refreshToken : null;
    const expiresAt = typeof parsed?.expiresAt === 'number' ? parsed.expiresAt : null;
    const authMode = typeof parsed?.authMode === 'string' ? parsed.authMode : null;
    const orgId =
      activeTenantOverride ||
      parsed?.user?.orgId ||
      parsed?.tenant?.orgId ||
      null;

    return { token, refreshToken, expiresAt, orgId, authMode };
  } catch {
    return { token: null, refreshToken: null, expiresAt: null, orgId: null, authMode: null };
  }
}

function updateStoredSessionTokens(payload: {
  token?: string;
  refreshToken?: string;
  expiresAt?: number | string;
}): void {
  if (typeof window === 'undefined' || !payload.token) return;
  const updateInStorage = (storage: Storage) => {
    const raw = storage.getItem(SESSION_STORAGE_KEY);
    if (!raw) return false;
    try {
      const parsed = JSON.parse(raw) as Record<string, unknown>;
      parsed.token = payload.token;
      if (payload.refreshToken) {
        parsed.refreshToken = payload.refreshToken;
      }
      if (typeof payload.expiresAt === 'number') {
        parsed.expiresAt = payload.expiresAt;
      } else if (typeof payload.expiresAt === 'string') {
        const ms = Date.parse(payload.expiresAt);
        if (!Number.isNaN(ms)) parsed.expiresAt = ms;
      }
      storage.setItem(SESSION_STORAGE_KEY, JSON.stringify(parsed));
      return true;
    } catch {
      return false;
    }
  };
  if (!updateInStorage(window.sessionStorage)) {
    updateInStorage(window.localStorage);
  }
}

let refreshInFlight: Promise<string | null> | null = null;

export async function refreshAccessToken(): Promise<string | null> {
  if (refreshInFlight) {
    return refreshInFlight;
  }

  refreshInFlight = (async () => {
    const { refreshToken, authMode } = readStoredAuthHeaders();
    if (!refreshToken || authMode === 'offline-demo') {
      return null;
    }
    try {
      const res = await fetch(`${API_BASE}/auth/token/refresh`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Client-Platform': 'WEB',
          'Cache-Control': 'no-store',
          Pragma: 'no-cache',
          'X-Requested-With': 'XMLHttpRequest',
        },
        body: JSON.stringify({ refreshToken }),
      });
      if (!res.ok) {
        return null;
      }
      const data = (await res.json()) as {
        token?: string;
        refreshToken?: string;
        expiresAt?: number | string;
      };
      if (!data.token) {
        return null;
      }
      updateStoredSessionTokens(data);
      return data.token;
    } catch {
      return null;
    } finally {
      refreshInFlight = null;
    }
  })();

  return refreshInFlight;
}

function looksLikeProxyFailure(status: number, bodyText: string): boolean {
  if (status === 502 || status === 503 || status === 504) {
    return true;
  }
  if (status === 500) {
    const trimmed = bodyText.trim();
    if (!trimmed) return true;
    if (/ECONNREFUSED|proxy error|connect ECONN/i.test(trimmed)) return true;
    if (/^<!doctype html|^<html/i.test(trimmed) && !trimmed.includes('Whitelabel Error Page')) {
      return true;
    }
  }
  return false;
}

function extractErrorMessage(status: number, bodyText: string): string {
  if (looksLikeProxyFailure(status, bodyText)) {
    return BACKEND_UNREACHABLE_MESSAGE;
  }

  const trimmed = bodyText.trim();
  if (!trimmed) {
    return `HTTP ${status}`;
  }

  if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
    try {
      const parsed = JSON.parse(trimmed) as {
        error?: unknown;
        message?: unknown;
        detail?: unknown;
      };
      if (typeof parsed.error === 'string' && parsed.error.trim()) {
        return parsed.error;
      }
      if (typeof parsed.message === 'string' && parsed.message.trim()) {
        return parsed.message;
      }
      if (typeof parsed.detail === 'string' && parsed.detail.trim()) {
        return parsed.detail;
      }
    } catch {
      // Fall through to raw text
    }
  }

  return trimmed;
}

const PUBLIC_AUTH_PATHS = [
  '/auth/login',
  '/auth/register',
  '/auth/refresh',
  '/auth/token/refresh',
  '/auth/verify-otp',
  '/auth/forgot-password',
  '/auth/reset-password',
  '/auth/verify-reset-token',
  '/auth/password-policy',
  '/auth/activate',
  '/auth/resend-activation',
  '/auth/health',
];

async function request<T>(path: string, options?: RequestInit, hasRetried = false): Promise<T> {
  const headers = new Headers(options?.headers);
  if (!headers.has('Content-Type') && !(options?.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }
  if (!headers.has('X-Client-Platform')) {
    headers.set('X-Client-Platform', 'WEB');
  }
  if (!headers.has('Cache-Control')) {
    headers.set('Cache-Control', 'no-store');
  }
  if (!headers.has('Pragma')) {
    headers.set('Pragma', 'no-cache');
  }
  if (!headers.has('X-Requested-With')) {
    headers.set('X-Requested-With', 'XMLHttpRequest');
  }

  let { token, refreshToken, expiresAt, orgId, authMode } = readStoredAuthHeaders();
  const isPublicPath = PUBLIC_AUTH_PATHS.some((p) => path.startsWith(p));

  if (
    !isPublicPath &&
    authMode === 'backend' &&
    token &&
    refreshToken &&
    expiresAt !== null &&
    expiresAt - Date.now() <= TOKEN_REFRESH_BUFFER_MS
  ) {
    const refreshed = await refreshAccessToken();
    if (refreshed) {
      token = refreshed;
    }
  }

  if (!isPublicPath && !token) {
    if (typeof window !== 'undefined') {
      window.dispatchEvent(
        new CustomEvent(AUTH_UNAUTHORIZED_EVENT, {
          detail: { path, status: 401, message: 'Authentication required' },
        }),
      );
    }
    throw new Error('Authentication required');
  }

  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (orgId && !headers.has('X-Tenant-Id')) {
    headers.set('X-Tenant-Id', orgId);
  }

  let res: Response;
  try {
    res = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers,
    });
  } catch {
    throw new Error(BACKEND_UNREACHABLE_MESSAGE);
  }

  if (res.status === 401 && !isPublicPath && !hasRetried && refreshToken && authMode === 'backend') {
    const refreshed = await refreshAccessToken();
    if (refreshed) {
      const retryHeaders = new Headers(options?.headers);
      retryHeaders.set('Authorization', `Bearer ${refreshed}`);
      return request<T>(path, { ...options, headers: retryHeaders }, true);
    }
  }

  const rawText = await res.text();

  if (!res.ok) {
    const message = extractErrorMessage(res.status, rawText);
    if (
      (res.status === 401 || res.status === 403) &&
      typeof window !== 'undefined' &&
      !isPublicPath
    ) {
      window.dispatchEvent(
        new CustomEvent(AUTH_UNAUTHORIZED_EVENT, {
          detail: { path, status: res.status, message },
        }),
      );
    }
    throw new Error(message);
  }

  if (!rawText) {
    return undefined as T;
  }
  return JSON.parse(rawText) as T;
}

export const api = {
  getSummary: () => request<DashboardSummary>('/dashboard/summary'),
  getAssets: () => request<FixedAsset[]>('/assets'),
  bindTag: (id: number, body: { tagType: string; rfidEpc: string; bleBeaconMac: string }) =>
    request<FixedAsset>(`/assets/${id}/bind-tag`, {
      method: 'PATCH',
      body: JSON.stringify(body),
    }),
  getZones: () => request<LocationZone[]>('/zones'),
  getReaders: () => request<ReaderGateway[]>('/readers'),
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
  getAlerts: () => request<AssetAlert[]>('/alerts'),
  updateAlertStatus: (id: number, status: string, resolvedBy: string, resolutionNotes: string) =>
    request<AssetAlert>(`/alerts/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status, resolvedBy, resolutionNotes }),
    }),
  getAlertRules: () => request<AlertRule[]>('/alert-rules'),
  updateAlertRule: (id: number, rule: AlertRule) =>
    request<AlertRule>(`/alert-rules/${id}`, {
      method: 'PUT',
      body: JSON.stringify(rule),
    }),
  getApprovals: () => request<MovementApproval[]>('/approvals'),
  createApproval: (assetId: number, toZoneId: number, approvedBy: string, reason: string) =>
    request<MovementApproval>('/approvals', {
      method: 'POST',
      body: JSON.stringify({ assetId, toZoneId, approvedBy, reason }),
    }),
  getReconciliation: () => request<ReconciliationException[]>('/reconciliation'),
  runReconciliation: () =>
    request<ReconciliationException[]>('/reconciliation/run', { method: 'POST' }),
  resolveReconciliation: (
    id: number,
    resolutionAction: string,
    investigator: string,
    resolutionNotes: string,
  ) =>
    request<ReconciliationException>(`/reconciliation/${id}/resolve`, {
      method: 'PATCH',
      body: JSON.stringify({ resolutionAction, investigator, resolutionNotes }),
    }),
  getAuditTrail: (assetTag?: string) =>
    request<AuditTrailEvent[]>(
      assetTag ? `/audit-trail?assetTag=${encodeURIComponent(assetTag)}` : '/audit-trail',
    ),
  getGovernanceReport: () => request<Record<string, unknown>>('/reports/governance'),
  createAsset: (asset: Partial<FixedAsset>) =>
    request<FixedAsset>('/assets', {
      method: 'POST',
      body: JSON.stringify(asset),
    }),
  createZone: (zone: Partial<LocationZone>) =>
    request<LocationZone>('/zones', {
      method: 'POST',
      body: JSON.stringify(zone),
    }),
  getOperations: (type?: string) =>
    request<OperationalRecord[]>(
      type ? `/operations?type=${encodeURIComponent(type)}` : '/operations',
    ),
  createOperation: (rec: OperationalRecord) =>
    request<OperationalRecord>('/operations', {
      method: 'POST',
      body: JSON.stringify(rec),
    }),
  updateOperationStatus: (id: number, status: string) =>
    request<OperationalRecord>(`/operations/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
  getBidders: () => request<BidderRecord[]>('/bidders'),
  createBidder: (bidder: BidderRecord) =>
    request<BidderRecord>('/bidders', {
      method: 'POST',
      body: JSON.stringify(bidder),
    }),
  updateBidderStatus: (id: number, status: string) =>
    request<BidderRecord>(`/bidders/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
  getAuctions: () => request<AuctionRecord[]>('/auctions'),
  createAuction: (auction: AuctionRecord) =>
    request<AuctionRecord>('/auctions', {
      method: 'POST',
      body: JSON.stringify(auction),
    }),
  updateAuctionStatus: (id: number, status: string) =>
    request<AuctionRecord>(`/auctions/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),
  getInsurancePolicies: () => request<InsurancePolicyRecord[]>('/insurance'),
  createInsurancePolicy: (policy: InsurancePolicyRecord) =>
    request<InsurancePolicyRecord>('/insurance', {
      method: 'POST',
      body: JSON.stringify(policy),
    }),
  updateInsurancePolicyStatus: (id: number, status: string) =>
    request<InsurancePolicyRecord>(`/insurance/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),

  // Tenant & Organization APIs
  getTenantOrganization: () => request<TenantOrganization>('/tenant/organization'),
  updateTenantOrganization: (org: Partial<TenantOrganization>) =>
    request<TenantOrganization>('/tenant/organization', {
      method: 'PUT',
      body: JSON.stringify(org),
    }),
  listOrganizations: () => request<TenantOrganization[]>('/tenant/organizations'),
  createOrganization: (org: Partial<TenantOrganization>) =>
    request<TenantOrganization>('/tenant/organizations', {
      method: 'POST',
      body: JSON.stringify(org),
    }),
  getTenantFeatures: () => request<OrganizationFeatureConfig[]>('/tenant/features'),
  toggleTenantFeature: (featureCode: string, enabled: boolean, configJson?: string) =>
    request<OrganizationFeatureConfig>('/tenant/features/toggle', {
      method: 'POST',
      body: JSON.stringify({ featureCode, enabled, configJson }),
    }),

  // Security, Users, Sessions & Profile APIs
  getUsers: () => request<AppUserRecord[]>('/security/users'),
  createUser: (user: {
    email: string;
    fullName: string;
    password?: string;
    role: string;
    department?: string;
    phoneNo?: string;
    mfaEnabled?: boolean;
  }) =>
    request<AppUserRecord>('/security/users', {
      method: 'POST',
      body: JSON.stringify(user),
    }),
  updateUserRole: (id: number | string, role: string) =>
    request<AppUserRecord>(`/security/users/${encodeURIComponent(String(id))}/role`, {
      method: 'PATCH',
      body: JSON.stringify({ role }),
    }),
  updateUserStatus: (id: number | string, active: boolean) =>
    request<AppUserRecord>(`/security/users/${encodeURIComponent(String(id))}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ active }),
    }),
  getSessions: () => request<UserSessionRecord[]>('/security/sessions'),
  revokeSession: (sessionId: string) =>
    request<void>(`/security/sessions/${encodeURIComponent(sessionId)}`, {
      method: 'DELETE',
    }),
  getLoginHistory: () => request<LoginHistoryRecord[]>('/security/login-history'),
  getPasswordPolicy: () => request<PasswordPolicyConfig>('/auth/password-policy'),
  getRetentionPolicy: () => request<RetentionPolicyRecord>('/security/retention'),
  updateRetentionPolicy: (policy: { telemetryDays: number; auditDays: number }) =>
    request<RetentionPolicyRecord>('/security/retention', {
      method: 'PUT',
      body: JSON.stringify(policy),
    }),
  updateMfaSetting: (mfaEnabled: boolean) =>
    request<{ mfaEnabled: boolean }>('/security/mfa', {
      method: 'POST',
      body: JSON.stringify({ mfaEnabled }),
    }),
  updateMyProfile: (profile: {
    fullName?: string;
    phoneNo?: string;
    department?: string;
    language?: string;
    dateFormat?: string;
    timezone?: string;
  }) =>
    request<AppUserRecord>('/auth/profile', {
      method: 'PUT',
      body: JSON.stringify(profile),
    }),
};
