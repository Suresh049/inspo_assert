import type { PageId } from '../navigation';
import type {
  AppUserRecord,
  OrganizationFeatureConfig,
  TenantOrganization,
} from '../types';
import type {
  AuthActionResult,
  AuthSession,
  AuthUser,
  DemoAccountInfo,
  LockoutStatus,
  PasswordResetRequestResult,
  RegisterAccountInput,
  RolePermissionsMap,
  SecuritySettings,
  SubscriptionPlan,
  SubscriptionPlanId,
  UpdateProfileInput,
  UserRole,
} from './authTypes';

const STORAGE_KEYS = {
  USERS: 'stanbic_auth_users_v1',
  SESSION: 'stanbic_auth_session_v1',
  PENDING_MFA: 'stanbic_auth_pending_mfa_v1',
  LOCKOUT: 'stanbic_auth_lockout_v1',
  SECURITY_SETTINGS: 'stanbic_security_settings_v1',
  PASSWORD_RESET: 'stanbic_auth_reset_v1',
  ACTIVE_TENANT: 'stanbic_active_tenant_v1',
} as const;

const API_BASE = '/api';
const HASH_DOMAIN_SALT = 'stanbic-assert-eoi-v1:';
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const OTP_REGEX = /^\d{6}$/;

export const DEMO_OTP_CODE = '482910';
export const DEFAULT_ORG_ID = 'ORG-STANBIC-BW';

export const DEFAULT_SECURITY_SETTINGS: SecuritySettings = {
  sessionTimeoutMinutes: 30,
  enforceMfa: false,
  minPasswordLength: 8,
  maxFailedAttempts: 5,
  lockoutSeconds: 60,
};

export const SUBSCRIPTION_PLANS: Record<SubscriptionPlanId, SubscriptionPlan> = {
  TRIAL: {
    id: 'TRIAL',
    name: '14-Day Free Trial',
    tagline: 'Evaluate live RFID/BLE tracking across a branch pilot',
    priceLabel: '$0',
    billingCycle: '14 days',
    maxAssets: 50,
    maxGateways: 4,
    retentionDays: 30,
    features: [
      'Live Location Dashboard',
      'RFID/BLE Tag Binding',
      'Basic Movement Alerts',
      '14-Day Trial Support',
    ],
  },
  STANDARD: {
    id: 'STANDARD',
    name: 'Standard EOI',
    tagline: 'Full operational monitoring for branch and campus rollouts',
    priceLabel: '$490',
    billingCycle: 'per month',
    maxAssets: 500,
    maxGateways: 25,
    retentionDays: 90,
    features: [
      'Full EOI Live Monitoring',
      'Register Reconciliation',
      'Barcode & Tag Generator',
      'Lifecycle & Operations Modules',
    ],
  },
  ENTERPRISE: {
    id: 'ENTERPRISE',
    name: 'Stanbic Enterprise',
    tagline: 'Bank-wide governance, unlimited scale, and strict compliance',
    priceLabel: 'Custom',
    billingCycle: 'annual SLA',
    maxAssets: null,
    maxGateways: null,
    retentionDays: 2555,
    badge: 'Recommended',
    features: [
      'Unlimited Assets & Gateways',
      '7-Year Audit Trail Retention',
      '2FA / OTP & Strict RBAC',
      'Dedicated SLA & Premises Gate Guard',
    ],
  },
};

export const ROLE_LABELS: Record<UserRole, string> = {
  SYSTEM_ADMIN: 'System Administrator',
  SECURITY_OPS: 'Security Operations',
  AUDIT_OFFICER: 'Internal Audit Officer',
  FACILITIES_MANAGER: 'Facilities Manager',
};

export const ROLE_PERMISSIONS: RolePermissionsMap = {
  SYSTEM_ADMIN: [
    'live',
    'alerts',
    'reconciliation',
    'assets',
    'barcode',
    'custody',
    'audit-inspections',
    'maintenance',
    'incidents',
    'contracts',
    'insurance',
    'disposal',
    'bidders',
    'auctions',
    'audit-reports',
    'locations',
    'tenant',
    'users-roles',
    'security',
    'profile',
  ],
  SECURITY_OPS: [
    'live',
    'alerts',
    'reconciliation',
    'assets',
    'barcode',
    'custody',
    'maintenance',
    'incidents',
    'audit-reports',
    'locations',
    'profile',
  ],
  AUDIT_OFFICER: [
    'live',
    'alerts',
    'reconciliation',
    'assets',
    'custody',
    'audit-inspections',
    'contracts',
    'insurance',
    'disposal',
    'bidders',
    'auctions',
    'audit-reports',
    'profile',
  ],
  FACILITIES_MANAGER: [
    'live',
    'assets',
    'barcode',
    'custody',
    'audit-inspections',
    'maintenance',
    'incidents',
    'contracts',
    'insurance',
    'disposal',
    'bidders',
    'auctions',
    'locations',
    'profile',
  ],
};

export const DEMO_ACCOUNTS: DemoAccountInfo[] = [
  {
    email: 'admin@stanbic.co.bw',
    passwordHint: 'Stanbic@2026',
    role: 'SYSTEM_ADMIN',
    roleLabel: ROLE_LABELS.SYSTEM_ADMIN,
    fullName: 'Stanbic Admin',
  },
  {
    email: 'secops@stanbic.co.bw',
    passwordHint: 'Stanbic@2026',
    role: 'SECURITY_OPS',
    roleLabel: ROLE_LABELS.SECURITY_OPS,
    fullName: 'Kagiso Molefe',
  },
  {
    email: 'audit@stanbic.co.bw',
    passwordHint: 'Stanbic@2026',
    role: 'AUDIT_OFFICER',
    roleLabel: ROLE_LABELS.AUDIT_OFFICER,
    fullName: 'Lesego Phiri',
  },
  {
    email: 'facilities@stanbic.co.bw',
    passwordHint: 'Stanbic@2026',
    role: 'FACILITIES_MANAGER',
    roleLabel: ROLE_LABELS.FACILITIES_MANAGER,
    fullName: 'Thabo Modise',
  },
];

const DEMO_TENANTS: Record<string, TenantOrganization> = {
  'ORG-STANBIC-BW': {
    orgId: 'ORG-STANBIC-BW',
    orgName: 'Stanbic Bank Botswana',
    description: 'Headquarters & National Branch Fixed Asset Monitoring',
    email: 'assetops@stanbic.co.bw',
    phoneNo: '+267 361 8000',
    website: 'https://www.stanbicbank.co.bw',
    industry: 'Banking & Financial Services',
    employeeRange: '500+',
    plan: 'ENTERPRISE',
    currency: 'BWP',
    dateFormat: 'dd/MM/yyyy HH:mm',
    timezone: 'Africa/Gaborone',
    addressLine: 'Plot 50672, Fairgrounds Office Park',
    city: 'Gaborone',
    country: 'Botswana',
    active: true,
  },
  'ORG-STANBIC-FG': {
    orgId: 'ORG-STANBIC-FG',
    orgName: 'Fairgrounds Branch Pilot',
    description: 'Fairgrounds Branch RFID & BLE Gate Pilot',
    email: 'fairgrounds@stanbic.co.bw',
    phoneNo: '+267 361 8200',
    website: 'https://www.stanbicbank.co.bw',
    industry: 'Banking & Financial Services',
    employeeRange: '51-200',
    plan: 'STANDARD',
    currency: 'BWP',
    dateFormat: 'dd/MM/yyyy HH:mm',
    timezone: 'Africa/Gaborone',
    addressLine: 'Fairgrounds Mall Suite 4',
    city: 'Gaborone',
    country: 'Botswana',
    active: true,
  },
};

interface StoredUserRecord {
  user: AuthUser;
  passwordHash: string;
}

interface LockoutRecord {
  failedAttempts: number;
  lockoutUntil: number | null;
}

interface PasswordResetChallenge {
  email: string;
  code: string;
  expiresAt: number;
}

class BackendUnreachableError extends Error {
  constructor(message = 'Backend API unreachable') {
    super(message);
    this.name = 'BackendUnreachableError';
  }
}

interface BackendHttpError {
  status: number;
  message: string;
  remainingSeconds?: number;
}

function normalizeEmail(email: string): string {
  return email.trim().toLowerCase();
}

function computeInitials(fullName: string): string {
  const parts = fullName
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (parts.length === 0) return 'SA';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function normalizeRole(role: unknown): UserRole {
  if (
    role === 'SYSTEM_ADMIN' ||
    role === 'SECURITY_OPS' ||
    role === 'AUDIT_OFFICER' ||
    role === 'FACILITIES_MANAGER'
  ) {
    return role;
  }
  return 'SECURITY_OPS';
}

function normalizePlan(plan: unknown): SubscriptionPlanId {
  if (plan === 'TRIAL' || plan === 'STANDARD' || plan === 'ENTERPRISE') {
    return plan;
  }
  return 'ENTERPRISE';
}

function parseExpiresAtMs(raw: unknown, rememberMe: boolean): number {
  if (typeof raw === 'number' && Number.isFinite(raw) && raw > 0) {
    return raw < 1e12 ? raw * 1000 : raw;
  }
  if (typeof raw === 'string' && raw.trim()) {
    const parsed = Date.parse(raw);
    if (Number.isFinite(parsed) && parsed > 0) {
      return parsed;
    }
  }
  const ttlMs = rememberMe ? 4 * 24 * 60 * 60 * 1000 : 10 * 60 * 60 * 1000;
  return Date.now() + ttlMs;
}

function encodeUtf8(input: string): Uint8Array {
  if (typeof TextEncoder !== 'undefined') {
    return new TextEncoder().encode(input);
  }
  const utf8: number[] = [];
  for (let i = 0; i < input.length; i += 1) {
    let charCode = input.charCodeAt(i);
    if (charCode < 0x80) {
      utf8.push(charCode);
    } else if (charCode < 0x800) {
      utf8.push(0xc0 | (charCode >> 6), 0x80 | (charCode & 0x3f));
    } else if (charCode < 0xd800 || charCode >= 0xe000) {
      utf8.push(
        0xe0 | (charCode >> 12),
        0x80 | ((charCode >> 6) & 0x3f),
        0x80 | (charCode & 0x3f),
      );
    } else {
      i += 1;
      charCode =
        0x10000 + (((charCode & 0x3ff) << 10) | (input.charCodeAt(i) & 0x3ff));
      utf8.push(
        0xf0 | (charCode >> 18),
        0x80 | ((charCode >> 12) & 0x3f),
        0x80 | ((charCode >> 6) & 0x3f),
        0x80 | (charCode & 0x3f),
      );
    }
  }
  return new Uint8Array(utf8);
}

const SHA256_K = new Uint32Array([
  0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1,
  0x923f82a4, 0xab1c5ed5, 0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3,
  0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174, 0xe49b69c1, 0xefbe4786,
  0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
  0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147,
  0x06ca6351, 0x14292967, 0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
  0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85, 0xa2bfe8a1, 0xa81a664b,
  0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
  0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a,
  0x5b9cca4f, 0x682e6ff3, 0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208,
  0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
]);

function rotr(value: number, bits: number): number {
  return (value >>> bits) | (value << (32 - bits));
}

function sha256FallbackHex(input: string): string {
  const bytes = encodeUtf8(input);
  const bitLen = bytes.length * 8;
  const paddedLen = Math.ceil((bytes.length + 9) / 64) * 64;
  const padded = new Uint8Array(paddedLen);
  padded.set(bytes);
  padded[bytes.length] = 0x80;

  const view = new DataView(padded.buffer);
  const hiBits = Math.floor(bitLen / 0x100000000);
  const loBits = bitLen >>> 0;
  view.setUint32(paddedLen - 8, hiBits, false);
  view.setUint32(paddedLen - 4, loBits, false);

  let h0 = 0x6a09e667;
  let h1 = 0xbb67ae85;
  let h2 = 0x3c6ef372;
  let h3 = 0xa54ff53a;
  let h4 = 0x510e527f;
  let h5 = 0x9b05688c;
  let h6 = 0x1f83d9ab;
  let h7 = 0x5be0cd19;

  const w = new Uint32Array(64);

  for (let offset = 0; offset < paddedLen; offset += 64) {
    for (let i = 0; i < 16; i += 1) {
      w[i] = view.getUint32(offset + i * 4, false);
    }
    for (let i = 16; i < 64; i += 1) {
      const s0 = rotr(w[i - 15], 7) ^ rotr(w[i - 15], 18) ^ (w[i - 15] >>> 3);
      const s1 = rotr(w[i - 2], 17) ^ rotr(w[i - 2], 19) ^ (w[i - 2] >>> 10);
      w[i] = (w[i - 16] + s0 + w[i - 7] + s1) >>> 0;
    }

    let a = h0;
    let b = h1;
    let c = h2;
    let d = h3;
    let e = h4;
    let f = h5;
    let g = h6;
    let h = h7;

    for (let i = 0; i < 64; i += 1) {
      const S1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25);
      const ch = (e & f) ^ (~e & g);
      const temp1 = (h + S1 + ch + SHA256_K[i] + w[i]) >>> 0;
      const S0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
      const maj = (a & b) ^ (a & c) ^ (b & c);
      const temp2 = (S0 + maj) >>> 0;

      h = g;
      g = f;
      f = e;
      e = (d + temp1) >>> 0;
      d = c;
      c = b;
      b = a;
      a = (temp1 + temp2) >>> 0;
    }

    h0 = (h0 + a) >>> 0;
    h1 = (h1 + b) >>> 0;
    h2 = (h2 + c) >>> 0;
    h3 = (h3 + d) >>> 0;
    h4 = (h4 + e) >>> 0;
    h5 = (h5 + f) >>> 0;
    h6 = (h6 + g) >>> 0;
    h7 = (h7 + h) >>> 0;
  }

  return [h0, h1, h2, h3, h4, h5, h6, h7]
    .map((word) => word.toString(16).padStart(8, '0'))
    .join('');
}

/**
 * Hashes a password with SHA-256 via Web Crypto (`crypto.subtle`) when available,
 * falling back to an identical pure-TypeScript SHA-256 implementation in non-secure contexts.
 */
export async function hashPassword(password: string): Promise<string> {
  const salted = `${HASH_DOMAIN_SALT}${password}`;
  try {
    if (typeof globalThis !== 'undefined' && globalThis.crypto?.subtle) {
      const data = encodeUtf8(salted);
      const digest = await globalThis.crypto.subtle.digest('SHA-256', data);
      const bytes = new Uint8Array(digest);
      return Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
    }
  } catch {
    // Fall through to synchronous SHA-256 fallback
  }
  return sha256FallbackHex(salted);
}

function createSeedUsers(): StoredUserRecord[] {
  const seededAt = '2026-01-15T08:00:00.000Z';
  const defaultHash = sha256FallbackHex(`${HASH_DOMAIN_SALT}Stanbic@2026`);
  const departments: Record<UserRole, string> = {
    SYSTEM_ADMIN: 'Enterprise IT & Security',
    SECURITY_OPS: 'Security Operations',
    AUDIT_OFFICER: 'Internal Audit',
    FACILITIES_MANAGER: 'Corporate Facilities',
  };

  return DEMO_ACCOUNTS.map((demo, idx) => ({
    user: {
      id: `usr-demo-${idx + 1}`,
      email: demo.email,
      fullName: demo.fullName,
      initials: computeInitials(demo.fullName),
      role: demo.role,
      roleLabel: demo.roleLabel,
      orgId: DEFAULT_ORG_ID,
      orgName: 'Stanbic Bank Botswana',
      planId: 'ENTERPRISE',
      mfaEnabled: false,
      passwordUpdatedAt: seededAt,
      department: departments[demo.role],
      language: 'en',
      dateFormat: 'dd/MM/yyyy HH:mm',
      timezone: 'Africa/Gaborone',
    },
    passwordHash: defaultHash,
  }));
}

function readStorage(storage: Storage | undefined, key: string): string | null {
  try {
    return storage?.getItem(key) ?? null;
  } catch {
    return null;
  }
}

function writeStorage(storage: Storage | undefined, key: string, value: string): void {
  try {
    storage?.setItem(key, value);
  } catch {
    // Ignore storage quota or private-mode errors
  }
}

function removeStorage(storage: Storage | undefined, key: string): void {
  try {
    storage?.removeItem(key);
  } catch {
    // Ignore storage access errors
  }
}

function getLocalStorage(): Storage | undefined {
  return typeof window !== 'undefined' ? window.localStorage : undefined;
}

function getSessionStorage(): Storage | undefined {
  return typeof window !== 'undefined' ? window.sessionStorage : undefined;
}

function loadUsers(): StoredUserRecord[] {
  const seed = createSeedUsers();
  const raw = readStorage(getLocalStorage(), STORAGE_KEYS.USERS);
  if (!raw) {
    saveUsers(seed);
    return seed;
  }

  try {
    const parsed: unknown = JSON.parse(raw);
    if (!Array.isArray(parsed) || parsed.length === 0) {
      saveUsers(seed);
      return seed;
    }

    const valid = parsed
      .filter(
        (item): item is StoredUserRecord =>
          Boolean(item) &&
          typeof item === 'object' &&
          typeof (item as StoredUserRecord).passwordHash === 'string' &&
          Boolean((item as StoredUserRecord).user?.email),
      )
      .map((item) => ({
        ...item,
        user: {
          ...item.user,
          orgId: item.user.orgId || DEFAULT_ORG_ID,
        },
      }));

    if (valid.length === 0) {
      saveUsers(seed);
      return seed;
    }

    const existingEmails = new Set(valid.map((r) => normalizeEmail(r.user.email)));
    let changed = false;
    for (const demoRecord of seed) {
      if (!existingEmails.has(normalizeEmail(demoRecord.user.email))) {
        valid.push(demoRecord);
        changed = true;
      }
    }
    if (changed) {
      saveUsers(valid);
    }
    return valid;
  } catch {
    saveUsers(seed);
    return seed;
  }
}

function saveUsers(users: StoredUserRecord[]): void {
  writeStorage(getLocalStorage(), STORAGE_KEYS.USERS, JSON.stringify(users));
}

function loadLockoutMap(): Record<string, LockoutRecord> {
  const raw = readStorage(getLocalStorage(), STORAGE_KEYS.LOCKOUT);
  if (!raw) return {};
  try {
    const parsed: unknown = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return {};
    return parsed as Record<string, LockoutRecord>;
  } catch {
    return {};
  }
}

function saveLockoutMap(map: Record<string, LockoutRecord>): void {
  writeStorage(getLocalStorage(), STORAGE_KEYS.LOCKOUT, JSON.stringify(map));
}

export function getLockoutStatus(email: string): LockoutStatus {
  const key = normalizeEmail(email);
  if (!key) {
    return { isLockedOut: false, failedAttempts: 0, lockoutUntil: null, remainingSeconds: 0 };
  }
  const map = loadLockoutMap();
  const record = map[key];
  if (!record) {
    return { isLockedOut: false, failedAttempts: 0, lockoutUntil: null, remainingSeconds: 0 };
  }

  const now = Date.now();
  if (record.lockoutUntil && record.lockoutUntil > now) {
    return {
      isLockedOut: true,
      failedAttempts: record.failedAttempts,
      lockoutUntil: record.lockoutUntil,
      remainingSeconds: Math.ceil((record.lockoutUntil - now) / 1000),
    };
  }

  if (record.lockoutUntil && record.lockoutUntil <= now) {
    delete map[key];
    saveLockoutMap(map);
    return { isLockedOut: false, failedAttempts: 0, lockoutUntil: null, remainingSeconds: 0 };
  }

  return {
    isLockedOut: false,
    failedAttempts: record.failedAttempts,
    lockoutUntil: null,
    remainingSeconds: 0,
  };
}

function recordFailedAttempt(email: string, settings: SecuritySettings): LockoutStatus {
  const key = normalizeEmail(email);
  const map = loadLockoutMap();
  const current = map[key] ?? { failedAttempts: 0, lockoutUntil: null };
  const nextAttempts = current.failedAttempts + 1;
  const maxAttempts = Math.max(1, settings.maxFailedAttempts);

  if (nextAttempts >= maxAttempts) {
    const lockoutUntil = Date.now() + Math.max(10, settings.lockoutSeconds) * 1000;
    map[key] = { failedAttempts: nextAttempts, lockoutUntil };
    saveLockoutMap(map);
    return {
      isLockedOut: true,
      failedAttempts: nextAttempts,
      lockoutUntil,
      remainingSeconds: Math.ceil((lockoutUntil - Date.now()) / 1000),
    };
  }

  map[key] = { failedAttempts: nextAttempts, lockoutUntil: null };
  saveLockoutMap(map);
  return {
    isLockedOut: false,
    failedAttempts: nextAttempts,
    lockoutUntil: null,
    remainingSeconds: 0,
  };
}

function resetFailedAttempts(email: string): void {
  const key = normalizeEmail(email);
  const map = loadLockoutMap();
  if (map[key]) {
    delete map[key];
    saveLockoutMap(map);
  }
}

function generateNonceHex(byteLength = 12): string {
  const bytes = new Uint8Array(byteLength);
  if (typeof globalThis !== 'undefined' && globalThis.crypto?.getRandomValues) {
    globalThis.crypto.getRandomValues(bytes);
  } else {
    for (let i = 0; i < byteLength; i += 1) {
      bytes[i] = Math.floor(Math.random() * 256);
    }
  }
  return Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
}

function encodeBase64Url(value: string): string {
  try {
    const bytes = encodeUtf8(value);
    let binary = '';
    bytes.forEach((b) => {
      binary += String.fromCharCode(b);
    });
    return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  } catch {
    return generateNonceHex(16);
  }
}

function createSessionToken(user: AuthUser, issuedAt: number, expiresAt: number): string {
  const header = encodeBase64Url(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
  const payload = encodeBase64Url(
    JSON.stringify({
      sub: user.id,
      email: user.email,
      role: user.role,
      orgId: user.orgId,
      plan: user.planId,
      iat: Math.floor(issuedAt / 1000),
      exp: Math.floor(expiresAt / 1000),
      jti: generateNonceHex(8),
    }),
  );
  const signature = generateNonceHex(16);
  return `${header}.${payload}.${signature}`;
}

function buildOfflineSession(
  user: AuthUser,
  rememberMe: boolean,
  mfaVerified: boolean,
): AuthSession {
  const issuedAt = Date.now();
  const ttlMs = rememberMe ? 7 * 24 * 60 * 60 * 1000 : 8 * 60 * 60 * 1000;
  const expiresAt = issuedAt + ttlMs;
  const tenant = DEMO_TENANTS[user.orgId] ?? DEMO_TENANTS[DEFAULT_ORG_ID];
  return {
    token: createSessionToken(user, issuedAt, expiresAt),
    user: {
      ...user,
      orgId: user.orgId || tenant.orgId,
      orgName: user.orgName || tenant.orgName,
      planId: user.planId || tenant.plan,
    },
    issuedAt,
    expiresAt,
    rememberMe,
    mfaVerified,
    authMode: 'offline-demo',
    tenant,
  };
}

interface BackendAuthPayload {
  token?: string;
  refreshToken?: string;
  sessionId?: string;
  expiresAt?: string | number;
  mfaRequired?: boolean;
  challengeToken?: string;
  email?: string;
  demoCode?: string;
  demoOtpCode?: string;
  user?: Partial<AppUserRecord> & {
    id?: string | number;
    passwordUpdatedAt?: string;
  };
  tenant?: TenantOrganization;
  features?: OrganizationFeatureConfig[];
}

function mapBackendUserToAuthUser(
  rawUser: NonNullable<BackendAuthPayload['user']>,
  tenant?: TenantOrganization,
): AuthUser {
  const role = normalizeRole(rawUser.role);
  const fullName = rawUser.fullName || rawUser.email || 'Stanbic User';
  const orgId = rawUser.orgId || tenant?.orgId || DEFAULT_ORG_ID;
  return {
    id: String(rawUser.id ?? generateNonceHex(6)),
    email: rawUser.email || '',
    fullName,
    initials: rawUser.initials || computeInitials(fullName),
    role,
    roleLabel: ROLE_LABELS[role],
    orgId,
    orgName: tenant?.orgName || 'Stanbic Bank Botswana',
    planId: normalizePlan(tenant?.plan),
    mfaEnabled: Boolean(rawUser.mfaEnabled),
    passwordUpdatedAt: rawUser.passwordUpdatedAt || new Date().toISOString(),
    phoneNo: rawUser.phoneNo ?? undefined,
    department: rawUser.department ?? undefined,
    language: rawUser.language ?? undefined,
    dateFormat: rawUser.dateFormat ?? undefined,
    timezone: rawUser.timezone ?? undefined,
  };
}

function buildBackendSession(
  payload: BackendAuthPayload,
  rememberMe: boolean,
): AuthSession | null {
  if (!payload.token || !payload.user?.email) {
    return null;
  }
  const issuedAt = Date.now();
  const expiresAt = parseExpiresAtMs(payload.expiresAt, rememberMe);
  const authUser = mapBackendUserToAuthUser(payload.user, payload.tenant);
  return {
    token: payload.token,
    refreshToken: payload.refreshToken,
    sessionId: payload.sessionId,
    user: authUser,
    issuedAt,
    expiresAt,
    rememberMe,
    mfaVerified: true,
    authMode: 'backend',
    tenant: payload.tenant,
    features: payload.features,
  };
}

function isProxyOrNetworkError(status: number, bodyText: string): boolean {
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

function parseHttpError(status: number, bodyText: string): BackendHttpError {
  const trimmed = bodyText.trim();
  let message = trimmed || `HTTP ${status}`;
  let remainingSeconds: number | undefined;

  if (trimmed.startsWith('{')) {
    try {
      const parsed = JSON.parse(trimmed) as {
        error?: unknown;
        message?: unknown;
        detail?: unknown;
        remainingSeconds?: unknown;
        retryAfterSeconds?: unknown;
      };
      if (typeof parsed.error === 'string' && parsed.error.trim()) {
        message = parsed.error;
      } else if (typeof parsed.message === 'string' && parsed.message.trim()) {
        message = parsed.message;
      } else if (typeof parsed.detail === 'string' && parsed.detail.trim()) {
        message = parsed.detail;
      }
      if (typeof parsed.remainingSeconds === 'number') {
        remainingSeconds = parsed.remainingSeconds;
      } else if (typeof parsed.retryAfterSeconds === 'number') {
        remainingSeconds = parsed.retryAfterSeconds;
      }
    } catch {
      // Keep raw text
    }
  }

  return { status, message, remainingSeconds };
}

async function postAuthJson<T>(
  path: string,
  body?: unknown,
  options?: { method?: string; token?: string; orgId?: string },
): Promise<T> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    'X-Client-Platform': 'WEB',
    'Cache-Control': 'no-store',
    Pragma: 'no-cache',
    'X-Requested-With': 'XMLHttpRequest',
  };
  if (options?.token) {
    headers.Authorization = `Bearer ${options.token}`;
  }
  if (options?.orgId) {
    headers['X-Tenant-Id'] = options.orgId;
  }

  let res: Response;
  try {
    res = await fetch(`${API_BASE}${path}`, {
      method: options?.method ?? 'POST',
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new BackendUnreachableError();
  }

  const rawText = await res.text();

  if (!res.ok) {
    if (isProxyOrNetworkError(res.status, rawText)) {
      throw new BackendUnreachableError();
    }
    throw parseHttpError(res.status, rawText);
  }

  if (!rawText) {
    return undefined as T;
  }
  return JSON.parse(rawText) as T;
}

function isBackendHttpError(err: unknown): err is BackendHttpError {
  return (
    err !== null &&
    typeof err === 'object' &&
    'status' in err &&
    'message' in err &&
    typeof (err as BackendHttpError).status === 'number'
  );
}

function isValidSessionObject(candidate: unknown): candidate is AuthSession {
  if (!candidate || typeof candidate !== 'object') return false;
  const s = candidate as AuthSession;
  return (
    typeof s.token === 'string' &&
    s.token.length > 0 &&
    typeof s.issuedAt === 'number' &&
    typeof s.expiresAt === 'number' &&
    typeof s.rememberMe === 'boolean' &&
    typeof s.mfaVerified === 'boolean' &&
    Boolean(s.user) &&
    typeof s.user.email === 'string' &&
    typeof s.user.role === 'string' &&
    s.user.role in ROLE_PERMISSIONS
  );
}

export function loadSecuritySettings(): SecuritySettings {
  const raw = readStorage(getLocalStorage(), STORAGE_KEYS.SECURITY_SETTINGS);
  if (!raw) return { ...DEFAULT_SECURITY_SETTINGS };
  try {
    const parsed: unknown = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      return { ...DEFAULT_SECURITY_SETTINGS };
    }
    const p = parsed as Partial<SecuritySettings>;
    return {
      sessionTimeoutMinutes:
        typeof p.sessionTimeoutMinutes === 'number' && p.sessionTimeoutMinutes >= 1
          ? p.sessionTimeoutMinutes
          : DEFAULT_SECURITY_SETTINGS.sessionTimeoutMinutes,
      enforceMfa:
        typeof p.enforceMfa === 'boolean'
          ? p.enforceMfa
          : DEFAULT_SECURITY_SETTINGS.enforceMfa,
      minPasswordLength:
        typeof p.minPasswordLength === 'number' && p.minPasswordLength >= 6
          ? p.minPasswordLength
          : DEFAULT_SECURITY_SETTINGS.minPasswordLength,
      maxFailedAttempts:
        typeof p.maxFailedAttempts === 'number' && p.maxFailedAttempts >= 1
          ? p.maxFailedAttempts
          : DEFAULT_SECURITY_SETTINGS.maxFailedAttempts,
      lockoutSeconds:
        typeof p.lockoutSeconds === 'number' && p.lockoutSeconds >= 10
          ? p.lockoutSeconds
          : DEFAULT_SECURITY_SETTINGS.lockoutSeconds,
    };
  } catch {
    return { ...DEFAULT_SECURITY_SETTINGS };
  }
}

export function saveSecuritySettings(settings: SecuritySettings): void {
  writeStorage(
    getLocalStorage(),
    STORAGE_KEYS.SECURITY_SETTINGS,
    JSON.stringify(settings),
  );
}

export function saveSession(session: AuthSession): void {
  const normalized: AuthSession = {
    ...session,
    authMode: session.authMode ?? 'offline-demo',
    user: {
      ...session.user,
      orgId: session.user.orgId || session.tenant?.orgId || DEFAULT_ORG_ID,
    },
  };
  const serialized = JSON.stringify(normalized);
  if (normalized.rememberMe) {
    writeStorage(getLocalStorage(), STORAGE_KEYS.SESSION, serialized);
    removeStorage(getSessionStorage(), STORAGE_KEYS.SESSION);
  } else {
    writeStorage(getSessionStorage(), STORAGE_KEYS.SESSION, serialized);
    removeStorage(getLocalStorage(), STORAGE_KEYS.SESSION);
  }
  writeStorage(getSessionStorage(), STORAGE_KEYS.ACTIVE_TENANT, normalized.user.orgId);
}

export function loadSession(): AuthSession | null {
  const sessionRaw =
    readStorage(getSessionStorage(), STORAGE_KEYS.SESSION) ??
    readStorage(getLocalStorage(), STORAGE_KEYS.SESSION);

  if (!sessionRaw) return null;

  try {
    const parsed: unknown = JSON.parse(sessionRaw);
    if (!isValidSessionObject(parsed)) {
      clearSession();
      return null;
    }
    if (!parsed.mfaVerified || parsed.expiresAt <= Date.now()) {
      clearSession();
      return null;
    }
    return {
      ...parsed,
      authMode: parsed.authMode ?? 'offline-demo',
      user: {
        ...parsed.user,
        orgId: parsed.user.orgId || parsed.tenant?.orgId || DEFAULT_ORG_ID,
      },
    };
  } catch {
    clearSession();
    return null;
  }
}

export function clearSession(): void {
  const existing = loadSessionRawWithoutExpiryCheck();
  if (existing?.authMode === 'backend' && existing.token) {
    void postAuthJson('/auth/logout', {}, {
      method: 'POST',
      token: existing.token,
      orgId: existing.user?.orgId,
    }).catch(() => {
      // Ignore backend logout network failures when clearing local session
    });
  }

  removeStorage(getLocalStorage(), STORAGE_KEYS.SESSION);
  removeStorage(getSessionStorage(), STORAGE_KEYS.SESSION);
  removeStorage(getSessionStorage(), STORAGE_KEYS.PENDING_MFA);
  removeStorage(getSessionStorage(), STORAGE_KEYS.ACTIVE_TENANT);
  removeStorage(getLocalStorage(), STORAGE_KEYS.ACTIVE_TENANT);
}

function loadSessionRawWithoutExpiryCheck(): AuthSession | null {
  const raw =
    readStorage(getSessionStorage(), STORAGE_KEYS.SESSION) ??
    readStorage(getLocalStorage(), STORAGE_KEYS.SESSION);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as AuthSession;
  } catch {
    return null;
  }
}

export function loadPendingMfaSession(): AuthSession | null {
  const raw = readStorage(getSessionStorage(), STORAGE_KEYS.PENDING_MFA);
  if (!raw) return null;
  try {
    const parsed: unknown = JSON.parse(raw);
    if (!isValidSessionObject(parsed) || parsed.expiresAt <= Date.now()) {
      removeStorage(getSessionStorage(), STORAGE_KEYS.PENDING_MFA);
      return null;
    }
    return parsed;
  } catch {
    removeStorage(getSessionStorage(), STORAGE_KEYS.PENDING_MFA);
    return null;
  }
}

export function clearPendingMfaSession(): void {
  removeStorage(getSessionStorage(), STORAGE_KEYS.PENDING_MFA);
}

export function canRoleAccessPage(role: UserRole, page: PageId): boolean {
  const allowed = ROLE_PERMISSIONS[role];
  return Array.isArray(allowed) ? allowed.includes(page) : false;
}

export function getLandingPageForRole(role: UserRole): PageId {
  const allowed = ROLE_PERMISSIONS[role];
  if (!allowed || allowed.length === 0) return 'live';
  return allowed.includes('live') ? 'live' : allowed[0];
}

export async function loginWithCredentials(
  email: string,
  password: string,
  rememberMe = false,
): Promise<AuthActionResult> {
  const normalized = normalizeEmail(email);
  if (!normalized || !EMAIL_REGEX.test(normalized)) {
    return { ok: false, error: 'Please enter a valid corporate email address.' };
  }
  if (!password) {
    return { ok: false, error: 'Please enter your password.' };
  }

  try {
    const payload = await postAuthJson<BackendAuthPayload>('/auth/login', {
      email: normalized,
      password,
      rememberMe,
    });

    if (payload.mfaRequired && payload.challengeToken) {
      const mfaUser: AuthUser = payload.user?.email
        ? mapBackendUserToAuthUser(payload.user, payload.tenant)
        : {
            id: 'pending-mfa',
            email: payload.email || normalized,
            fullName: payload.email || normalized,
            initials: computeInitials(payload.email || normalized),
            role: 'SECURITY_OPS',
            roleLabel: ROLE_LABELS.SECURITY_OPS,
            orgId: DEFAULT_ORG_ID,
            orgName: 'Stanbic Bank Botswana',
            planId: 'ENTERPRISE',
            mfaEnabled: true,
            passwordUpdatedAt: new Date().toISOString(),
          };
      const pendingSession: AuthSession = {
        token: payload.challengeToken,
        mfaChallengeToken: payload.challengeToken,
        user: mfaUser,
        issuedAt: Date.now(),
        expiresAt: Date.now() + 10 * 60 * 1000,
        rememberMe,
        mfaVerified: false,
        authMode: 'backend',
        tenant: payload.tenant,
      };
      writeStorage(
        getSessionStorage(),
        STORAGE_KEYS.PENDING_MFA,
        JSON.stringify(pendingSession),
      );
      return {
        ok: true,
        mfaRequired: true,
        session: pendingSession,
        demoOtpCode: payload.demoOtpCode,
      };
    }

    const session = buildBackendSession(payload, rememberMe);
    if (!session) {
      return { ok: false, error: 'Unexpected authentication response from server.' };
    }

    resetFailedAttempts(normalized);
    clearPendingMfaSession();
    saveSession(session);
    return { ok: true, mfaRequired: false, session };
  } catch (err) {
    if (!(err instanceof BackendUnreachableError)) {
      if (isBackendHttpError(err)) {
        const remaining = err.remainingSeconds;
        return {
          ok: false,
          error: err.message,
          lockoutRemainingSeconds: remaining,
          lockoutUntil: remaining ? Date.now() + remaining * 1000 : undefined,
        };
      }
      return {
        ok: false,
        error: err instanceof Error ? err.message : 'Sign-in failed.',
      };
    }
  }

  // Offline demo fallback when backend (port 8085) is unreachable
  const settings = loadSecuritySettings();
  const lockout = getLockoutStatus(normalized);
  if (lockout.isLockedOut) {
    return {
      ok: false,
      error: `Too many failed sign-in attempts. Account temporarily locked for ${lockout.remainingSeconds}s.`,
      lockoutRemainingSeconds: lockout.remainingSeconds,
      lockoutUntil: lockout.lockoutUntil ?? undefined,
    };
  }

  const users = loadUsers();
  const record = users.find((u) => normalizeEmail(u.user.email) === normalized);
  const candidateHash = await hashPassword(password);

  if (!record || record.passwordHash !== candidateHash) {
    const nextLockout = recordFailedAttempt(normalized, settings);
    if (nextLockout.isLockedOut) {
      return {
        ok: false,
        error: `Maximum failed attempts reached (${settings.maxFailedAttempts}). Please wait ${nextLockout.remainingSeconds}s before retrying.`,
        lockoutRemainingSeconds: nextLockout.remainingSeconds,
        lockoutUntil: nextLockout.lockoutUntil ?? undefined,
      };
    }
    const attemptsRemaining = Math.max(
      0,
      settings.maxFailedAttempts - nextLockout.failedAttempts,
    );
    return {
      ok: false,
      error: `Invalid email or password. ${attemptsRemaining} attempt${attemptsRemaining === 1 ? '' : 's'} remaining before lockout.`,
      attemptsRemaining,
    };
  }

  resetFailedAttempts(normalized);

  const requiresMfa = settings.enforceMfa || record.user.mfaEnabled;
  const session = buildOfflineSession(record.user, rememberMe, !requiresMfa);

  if (requiresMfa) {
    writeStorage(
      getSessionStorage(),
      STORAGE_KEYS.PENDING_MFA,
      JSON.stringify(session),
    );
    return {
      ok: true,
      mfaRequired: true,
      session,
      demoOtpCode: DEMO_OTP_CODE,
    };
  }

  clearPendingMfaSession();
  saveSession(session);
  return { ok: true, mfaRequired: false, session };
}

export async function verifyMfaOtp(
  code: string,
  explicitPendingSession?: AuthSession | null,
): Promise<AuthActionResult> {
  const trimmed = code.trim();
  if (!OTP_REGEX.test(trimmed)) {
    return {
      ok: false,
      error: `Enter a valid 6-digit verification code (demo code: ${DEMO_OTP_CODE}).`,
    };
  }

  const pending = explicitPendingSession ?? loadPendingMfaSession();
  if (!pending) {
    return {
      ok: false,
      error: 'Your verification session has expired. Please sign in again.',
    };
  }

  if (pending.authMode === 'backend' && pending.mfaChallengeToken) {
    try {
      const payload = await postAuthJson<BackendAuthPayload>('/auth/verify-otp', {
        challengeToken: pending.mfaChallengeToken,
        code: trimmed,
      });
      const verifiedSession = buildBackendSession(payload, pending.rememberMe);
      if (!verifiedSession) {
        return { ok: false, error: 'Verification failed. Please sign in again.' };
      }
      clearPendingMfaSession();
      saveSession(verifiedSession);
      return { ok: true, mfaRequired: false, session: verifiedSession };
    } catch (err) {
      if (!(err instanceof BackendUnreachableError)) {
        if (isBackendHttpError(err)) {
          return { ok: false, error: err.message };
        }
        return {
          ok: false,
          error: err instanceof Error ? err.message : 'Invalid verification code.',
        };
      }
    }
  }

  const verifiedSession = buildOfflineSession(pending.user, pending.rememberMe, true);
  clearPendingMfaSession();
  saveSession(verifiedSession);
  return { ok: true, mfaRequired: false, session: verifiedSession };
}

export interface SignupOrganizationResult {
  ok: boolean;
  message?: string;
  email?: string;
  orgId?: string;
  verificationRequired?: boolean;
  verificationToken?: string;
  error?: string;
}

export async function signupOrganization(
  input: RegisterAccountInput,
): Promise<SignupOrganizationResult> {
  const orgName = input.orgName.trim();
  const firstName = input.firstName?.trim() ?? '';
  const lastName = input.lastName?.trim() ?? '';
  const fullName = input.fullName?.trim() || `${firstName} ${lastName}`.trim();
  const email = normalizeEmail(input.email);

  if (orgName.length < 2) {
    return { ok: false, error: 'Organization name must be at least 2 characters.' };
  }
  if (fullName.length < 2) {
    return { ok: false, error: 'Please enter your first and last name.' };
  }
  if (!EMAIL_REGEX.test(email)) {
    return { ok: false, error: 'Please enter a valid work email address.' };
  }

  try {
    const payload = await postAuthJson<{
      ok?: boolean;
      message?: string;
      orgId?: string;
      email?: string;
      verificationRequired?: boolean;
      verificationToken?: string;
    }>('/auth/signup', {
      orgName,
      firstName: firstName || undefined,
      lastName: lastName || undefined,
      fullName,
      email,
      phone: input.phone?.trim() || undefined,
      address: input.address?.trim() || undefined,
      companySize: input.companySize?.trim() || undefined,
      industry: input.industry?.trim() || undefined,
      agreeToTerms: true,
      planId: input.planId ?? 'TRIAL',
    });

    return {
      ok: true,
      message: payload?.message || 'Registration done successfully, please check your email',
      orgId: payload?.orgId,
      email: payload?.email || email,
      verificationRequired: payload?.verificationRequired ?? true,
      verificationToken: payload?.verificationToken,
    };
  } catch (err) {
    if (isBackendHttpError(err)) {
      return { ok: false, error: err.message };
    }
    return {
      ok: false,
      error: err instanceof Error ? err.message : 'Signup failed. Please try again.',
    };
  }
}

export async function setPasswordFromVerification(
  token: string,
  password: string,
): Promise<{ ok: boolean; message?: string; error?: string }> {
  try {
    const payload = await postAuthJson<{ ok?: boolean; message?: string }>(
      '/auth/set-password',
      { token, password },
    );
    return {
      ok: Boolean(payload?.ok ?? true),
      message: payload?.message || 'Email verified and password set successfully. You can now sign in.',
    };
  } catch (err) {
    if (isBackendHttpError(err)) {
      return { ok: false, error: err.message };
    }
    return {
      ok: false,
      error: err instanceof Error ? err.message : 'Unable to verify email and set password.',
    };
  }
}

export async function registerAccount(
  input: RegisterAccountInput,
): Promise<AuthActionResult> {
  const orgName = input.orgName.trim();
  const firstName = input.firstName?.trim() ?? '';
  const lastName = input.lastName?.trim() ?? '';
  const fullName =
    input.fullName?.trim() || `${firstName} ${lastName}`.trim();
  const email = normalizeEmail(input.email);
  const phone = input.phone?.trim() ?? '';
  const address = input.address?.trim() ?? '';
  const companySize = input.companySize?.trim() ?? '';
  const industry = input.industry?.trim() ?? '';
  const password = input.password ?? '';
  const planId: SubscriptionPlanId = input.planId ?? 'TRIAL';
  const settings = loadSecuritySettings();

  if (orgName.length < 2) {
    return { ok: false, error: 'Organization name must be at least 2 characters.' };
  }
  if (fullName.length < 2) {
    return { ok: false, error: 'Please enter your first and last name.' };
  }
  if (!EMAIL_REGEX.test(email)) {
    return { ok: false, error: 'Please enter a valid work email address.' };
  }
  if (password && password.length < settings.minPasswordLength) {
    return {
      ok: false,
      error: `Password must be at least ${settings.minPasswordLength} characters long.`,
    };
  }
  if (!(planId in SUBSCRIPTION_PLANS)) {
    return { ok: false, error: 'Please select a valid subscription plan.' };
  }

  try {
    const payload = await postAuthJson<BackendAuthPayload>('/auth/register', {
      orgName,
      firstName: firstName || undefined,
      lastName: lastName || undefined,
      fullName,
      email,
      phone: phone || undefined,
      address: address || undefined,
      companySize: companySize || undefined,
      industry: industry || undefined,
      ...(password ? { password } : {}),
      plan: planId,
      planId,
    });

    const session = buildBackendSession(payload, true);
    if (!session) {
      return { ok: false, error: 'Unexpected registration response from server.' };
    }
    clearPendingMfaSession();
    saveSession(session);
    return { ok: true, mfaRequired: false, session };
  } catch (err) {
    if (!(err instanceof BackendUnreachableError)) {
      if (isBackendHttpError(err)) {
        return { ok: false, error: err.message };
      }
      return {
        ok: false,
        error: err instanceof Error ? err.message : 'Registration failed.',
      };
    }
  }

  // Offline demo fallback
  const users = loadUsers();
  if (users.some((u) => normalizeEmail(u.user.email) === email)) {
    return {
      ok: false,
      error: 'An account with this email already exists. Please sign in instead.',
    };
  }

  const effectivePassword = password || `Tmp@${generateNonceHex(4)}9aB!`;
  const passwordHash = await hashPassword(effectivePassword);
  const orgId = `ORG-${generateNonceHex(3).toUpperCase()}`;
  const newUser: AuthUser = {
    id: `usr-${generateNonceHex(6)}`,
    email,
    fullName,
    initials: computeInitials(fullName),
    role: 'SYSTEM_ADMIN',
    roleLabel: ROLE_LABELS.SYSTEM_ADMIN,
    orgId,
    orgName,
    planId,
    mfaEnabled: false,
    passwordUpdatedAt: new Date().toISOString(),
    phoneNo: phone || undefined,
    language: 'en',
    dateFormat: 'dd/MM/yyyy HH:mm',
    timezone: 'Africa/Gaborone',
  };

  users.push({ user: newUser, passwordHash });
  saveUsers(users);

  const session = buildOfflineSession(newUser, true, true);
  clearPendingMfaSession();
  saveSession(session);
  return { ok: true, mfaRequired: false, session };
}

export async function requestPasswordReset(
  email: string,
): Promise<PasswordResetRequestResult> {
  const normalized = normalizeEmail(email);
  if (!EMAIL_REGEX.test(normalized)) {
    return { ok: false, error: 'Please enter a valid email address.' };
  }

  try {
    const payload = await postAuthJson<{ demoCode?: string; expiresAt?: number }>(
      '/auth/forgot-password',
      { email: normalized },
    );
    return {
      ok: true,
      demoCode: payload?.demoCode || DEMO_OTP_CODE,
      expiresAt: payload?.expiresAt || Date.now() + 15 * 60 * 1000,
    };
  } catch (err) {
    if (!(err instanceof BackendUnreachableError)) {
      if (isBackendHttpError(err)) {
        return { ok: false, error: err.message };
      }
      return {
        ok: false,
        error: err instanceof Error ? err.message : 'Unable to initiate password reset.',
      };
    }
  }

  // Offline demo fallback
  const users = loadUsers();
  const exists = users.some((u) => normalizeEmail(u.user.email) === normalized);
  if (!exists) {
    return { ok: false, error: 'No account found matching that email address.' };
  }

  const expiresAt = Date.now() + 15 * 60 * 1000;
  const challenge: PasswordResetChallenge = {
    email: normalized,
    code: DEMO_OTP_CODE,
    expiresAt,
  };
  writeStorage(
    getSessionStorage(),
    STORAGE_KEYS.PASSWORD_RESET,
    JSON.stringify(challenge),
  );

  return { ok: true, demoCode: DEMO_OTP_CODE, expiresAt };
}

export async function completePasswordReset(
  email: string,
  code: string,
  newPassword: string,
): Promise<AuthActionResult> {
  const normalized = normalizeEmail(email);
  const trimmedCode = code.trim();
  const settings = loadSecuritySettings();

  if (!EMAIL_REGEX.test(normalized)) {
    return { ok: false, error: 'Please enter a valid email address.' };
  }
  if (!OTP_REGEX.test(trimmedCode)) {
    return {
      ok: false,
      error: `Enter the 6-digit verification code (demo code: ${DEMO_OTP_CODE}).`,
    };
  }
  if (newPassword.length < settings.minPasswordLength) {
    return {
      ok: false,
      error: `New password must be at least ${settings.minPasswordLength} characters long.`,
    };
  }

  try {
    await postAuthJson('/auth/reset-password', {
      email: normalized,
      code: trimmedCode,
      newPassword,
    });
    resetFailedAttempts(normalized);
    return { ok: true };
  } catch (err) {
    if (!(err instanceof BackendUnreachableError)) {
      if (isBackendHttpError(err)) {
        return { ok: false, error: err.message };
      }
      return {
        ok: false,
        error: err instanceof Error ? err.message : 'Unable to reset password.',
      };
    }
  }

  // Offline demo fallback
  const rawChallenge = readStorage(getSessionStorage(), STORAGE_KEYS.PASSWORD_RESET);
  if (rawChallenge) {
    try {
      const parsed = JSON.parse(rawChallenge) as PasswordResetChallenge;
      if (parsed.expiresAt <= Date.now()) {
        removeStorage(getSessionStorage(), STORAGE_KEYS.PASSWORD_RESET);
        return {
          ok: false,
          error: 'Verification code expired. Please request a new reset code.',
        };
      }
      if (parsed.email === normalized && trimmedCode !== parsed.code) {
        return {
          ok: false,
          error: `Invalid verification code. Use demo code ${DEMO_OTP_CODE}.`,
        };
      }
    } catch {
      // Fall back to demo code validation
    }
  } else if (trimmedCode !== DEMO_OTP_CODE) {
    return {
      ok: false,
      error: `Invalid verification code. Use demo code ${DEMO_OTP_CODE}.`,
    };
  }

  const users = loadUsers();
  const idx = users.findIndex((u) => normalizeEmail(u.user.email) === normalized);
  if (idx === -1) {
    return { ok: false, error: 'Account not found.' };
  }

  users[idx] = {
    ...users[idx],
    user: {
      ...users[idx].user,
      passwordUpdatedAt: new Date().toISOString(),
    },
    passwordHash: await hashPassword(newPassword),
  };
  saveUsers(users);
  resetFailedAttempts(normalized);
  removeStorage(getSessionStorage(), STORAGE_KEYS.PASSWORD_RESET);

  return { ok: true };
}

export async function changeUserPassword(
  email: string,
  currentPassword: string,
  newPassword: string,
): Promise<AuthActionResult> {
  const normalized = normalizeEmail(email);
  const settings = loadSecuritySettings();

  if (!currentPassword) {
    return { ok: false, error: 'Please enter your current password.' };
  }
  if (newPassword.length < settings.minPasswordLength) {
    return {
      ok: false,
      error: `New password must be at least ${settings.minPasswordLength} characters long.`,
    };
  }
  if (newPassword === currentPassword) {
    return {
      ok: false,
      error: 'New password must be different from your current password.',
    };
  }

  const activeSession = loadSession();
  if (activeSession?.authMode === 'backend') {
    try {
      await postAuthJson(
        '/auth/change-password',
        { currentPassword, newPassword },
        {
          method: 'POST',
          token: activeSession.token,
          orgId: activeSession.user.orgId,
        },
      );
      const updatedUser: AuthUser = {
        ...activeSession.user,
        passwordUpdatedAt: new Date().toISOString(),
      };
      const nextSession: AuthSession = { ...activeSession, user: updatedUser };
      saveSession(nextSession);
      return { ok: true, session: nextSession };
    } catch (err) {
      if (!(err instanceof BackendUnreachableError)) {
        if (isBackendHttpError(err)) {
          return { ok: false, error: err.message };
        }
        return {
          ok: false,
          error: err instanceof Error ? err.message : 'Unable to change password.',
        };
      }
    }
  }

  // Offline demo fallback
  const users = loadUsers();
  const idx = users.findIndex((u) => normalizeEmail(u.user.email) === normalized);
  if (idx === -1) {
    return { ok: false, error: 'Active user account could not be located.' };
  }

  const currentHash = await hashPassword(currentPassword);
  if (users[idx].passwordHash !== currentHash) {
    return { ok: false, error: 'Current password is incorrect.' };
  }

  const updatedUser: AuthUser = {
    ...users[idx].user,
    passwordUpdatedAt: new Date().toISOString(),
  };

  users[idx] = {
    user: updatedUser,
    passwordHash: await hashPassword(newPassword),
  };
  saveUsers(users);

  if (activeSession && normalizeEmail(activeSession.user.email) === normalized) {
    const nextSession: AuthSession = { ...activeSession, user: updatedUser };
    saveSession(nextSession);
    return { ok: true, session: nextSession };
  }

  return { ok: true };
}

export async function verifyUserPassword(
  email: string,
  password: string,
): Promise<AuthActionResult> {
  const normalized = normalizeEmail(email);
  if (!password) {
    return { ok: false, error: 'Enter your password to unlock the session.' };
  }

  const activeSession = loadSession();
  if (activeSession?.authMode === 'backend') {
    try {
      const payload = await postAuthJson<BackendAuthPayload>('/auth/login', {
        email: normalized,
        password,
        rememberMe: activeSession.rememberMe,
      });
      if (payload.token || payload.mfaRequired) {
        return { ok: true };
      }
    } catch (err) {
      if (!(err instanceof BackendUnreachableError)) {
        if (isBackendHttpError(err)) {
          return { ok: false, error: err.message };
        }
        return { ok: false, error: 'Incorrect password. Please try again.' };
      }
    }
  }

  const users = loadUsers();
  const record = users.find((u) => normalizeEmail(u.user.email) === normalized);
  if (!record) {
    return { ok: false, error: 'Session user not found. Please sign in again.' };
  }

  const hash = await hashPassword(password);
  if (record.passwordHash !== hash) {
    return { ok: false, error: 'Incorrect password. Please try again.' };
  }

  return { ok: true };
}

export async function fetchSessionRefresh(
  session: AuthSession,
): Promise<AuthSession | null> {
  if (session.authMode !== 'backend') {
    return session;
  }
  try {
    const payload = await postAuthJson<BackendAuthPayload>('/auth/me', undefined, {
      method: 'GET',
      token: session.token,
      orgId: session.user.orgId,
    });
    if (!payload?.user?.email) {
      return session;
    }
    const nextUser = mapBackendUserToAuthUser(payload.user, payload.tenant);
    const nextSession: AuthSession = {
      ...session,
      user: nextUser,
      tenant: payload.tenant ?? session.tenant,
      features: payload.features ?? session.features,
    };
    saveSession(nextSession);
    return nextSession;
  } catch {
    return session;
  }
}

export async function updateProfileForSession(
  session: AuthSession,
  profile: UpdateProfileInput,
): Promise<AuthActionResult> {
  if (session.authMode === 'backend') {
    try {
      const updated = await postAuthJson<Partial<AppUserRecord>>(
        '/auth/profile',
        profile,
        {
          method: 'PUT',
          token: session.token,
          orgId: session.user.orgId,
        },
      );
      const nextFullName = updated.fullName || profile.fullName || session.user.fullName;
      const nextUser: AuthUser = {
        ...session.user,
        fullName: nextFullName,
        initials: updated.initials || computeInitials(nextFullName),
        phoneNo: updated.phoneNo ?? profile.phoneNo ?? session.user.phoneNo,
        department: updated.department ?? profile.department ?? session.user.department,
        language: updated.language ?? profile.language ?? session.user.language,
        dateFormat: updated.dateFormat ?? profile.dateFormat ?? session.user.dateFormat,
        timezone: updated.timezone ?? profile.timezone ?? session.user.timezone,
      };
      const nextSession: AuthSession = { ...session, user: nextUser };
      saveSession(nextSession);
      return { ok: true, session: nextSession };
    } catch (err) {
      if (!(err instanceof BackendUnreachableError)) {
        if (isBackendHttpError(err)) {
          return { ok: false, error: err.message };
        }
        return {
          ok: false,
          error: err instanceof Error ? err.message : 'Unable to update profile.',
        };
      }
    }
  }

  const nextFullName = profile.fullName?.trim() || session.user.fullName;
  const updatedLocal = updateStoredUserFields(session.user.email, {
    fullName: nextFullName,
    initials: computeInitials(nextFullName),
    phoneNo: profile.phoneNo ?? session.user.phoneNo,
    department: profile.department ?? session.user.department,
    language: profile.language ?? session.user.language,
    dateFormat: profile.dateFormat ?? session.user.dateFormat,
    timezone: profile.timezone ?? session.user.timezone,
  });
  const nextUser = updatedLocal ?? {
    ...session.user,
    ...profile,
    fullName: nextFullName,
    initials: computeInitials(nextFullName),
  };
  const nextSession: AuthSession = { ...session, user: nextUser };
  saveSession(nextSession);
  return { ok: true, session: nextSession };
}

export async function switchSessionTenant(
  session: AuthSession,
  orgId: string,
): Promise<AuthActionResult> {
  const targetOrgId = orgId.trim();
  if (!targetOrgId) {
    return { ok: false, error: 'Select a valid tenant organization ID.' };
  }
  if (session.user.role !== 'SYSTEM_ADMIN') {
    return {
      ok: false,
      error: 'Only System Administrators can switch active tenant context.',
    };
  }

  if (session.authMode === 'backend') {
    try {
      const tenant = await postAuthJson<TenantOrganization>(
        '/tenant/organization',
        undefined,
        {
          method: 'GET',
          token: session.token,
          orgId: targetOrgId,
        },
      );
      const nextSession: AuthSession = {
        ...session,
        user: {
          ...session.user,
          orgId: tenant.orgId || targetOrgId,
          orgName: tenant.orgName || session.user.orgName,
          planId: normalizePlan(tenant.plan),
        },
        tenant,
      };
      saveSession(nextSession);
      return { ok: true, session: nextSession };
    } catch (err) {
      if (!(err instanceof BackendUnreachableError)) {
        if (isBackendHttpError(err)) {
          return { ok: false, error: err.message };
        }
        return {
          ok: false,
          error: err instanceof Error ? err.message : 'Unable to switch tenant.',
        };
      }
    }
  }

  const offlineTenant = DEMO_TENANTS[targetOrgId] ?? {
    ...DEMO_TENANTS[DEFAULT_ORG_ID],
    orgId: targetOrgId,
    orgName: targetOrgId,
  };
  const nextSession: AuthSession = {
    ...session,
    user: {
      ...session.user,
      orgId: offlineTenant.orgId,
      orgName: offlineTenant.orgName,
      planId: offlineTenant.plan,
    },
    tenant: offlineTenant,
  };
  saveSession(nextSession);
  return { ok: true, session: nextSession };
}

export function updateStoredUserFields(
  email: string,
  updates: Partial<
    Pick<
      AuthUser,
      | 'planId'
      | 'mfaEnabled'
      | 'fullName'
      | 'initials'
      | 'phoneNo'
      | 'department'
      | 'language'
      | 'dateFormat'
      | 'timezone'
      | 'orgId'
      | 'orgName'
    >
  >,
): AuthUser | null {
  const normalized = normalizeEmail(email);
  const users = loadUsers();
  const idx = users.findIndex((u) => normalizeEmail(u.user.email) === normalized);
  if (idx === -1) return null;

  const updatedUser: AuthUser = {
    ...users[idx].user,
    ...updates,
  };
  users[idx] = {
    ...users[idx],
    user: updatedUser,
  };
  saveUsers(users);
  return updatedUser;
}
