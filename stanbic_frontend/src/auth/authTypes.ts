import type { PageId } from '../navigation';
import type { OrganizationFeatureConfig, TenantOrganization } from '../types';

export type UserRole =
  | 'SYSTEM_ADMIN'
  | 'SECURITY_OPS'
  | 'AUDIT_OFFICER'
  | 'FACILITIES_MANAGER';

export type SubscriptionPlanId = 'TRIAL' | 'STANDARD' | 'ENTERPRISE';

export type AuthMode = 'backend' | 'offline-demo';

export interface SubscriptionPlan {
  id: SubscriptionPlanId;
  name: string;
  tagline: string;
  priceLabel: string;
  billingCycle: string;
  maxAssets: number | null;
  maxGateways: number | null;
  retentionDays: number;
  features: string[];
  badge?: string;
}

export interface AuthUser {
  id: string;
  email: string;
  fullName: string;
  initials: string;
  role: UserRole;
  roleLabel: string;
  orgId: string;
  orgName: string;
  planId: SubscriptionPlanId;
  mfaEnabled: boolean;
  passwordUpdatedAt: string;
  phoneNo?: string;
  department?: string;
  language?: string;
  dateFormat?: string;
  timezone?: string;
}

export interface AuthSession {
  token: string;
  refreshToken?: string;
  sessionId?: string;
  user: AuthUser;
  issuedAt: number;
  expiresAt: number;
  rememberMe: boolean;
  mfaVerified: boolean;
  authMode: AuthMode;
  tenant?: TenantOrganization;
  features?: OrganizationFeatureConfig[];
  mfaChallengeToken?: string;
}

export interface PasswordPolicyConfig {
  minLength: number;
  maxLength: number;
  requireUppercase: boolean;
  requireLowercase: boolean;
  requireNumbers: boolean;
  requireSpecialChars: boolean;
  preventSequentialChars: boolean;
  preventRepeatedChars: boolean;
}

export interface LoginHistoryRecord {
  id: number;
  userId?: number;
  orgId?: string;
  email: string;
  eventType: string;
  ipAddress?: string;
  userAgent?: string;
  failureReason?: string;
  createdAt: string;
}

export interface SecuritySettings {
  sessionTimeoutMinutes: number;
  enforceMfa: boolean;
  minPasswordLength: number;
  maxFailedAttempts: number;
  lockoutSeconds: number;
}

export interface DemoAccountInfo {
  email: string;
  passwordHint: string;
  role: UserRole;
  roleLabel: string;
  fullName: string;
}

export interface RegisterAccountInput {
  orgName: string;
  firstName?: string;
  lastName?: string;
  fullName?: string;
  email: string;
  phone?: string;
  address?: string;
  companySize?: string;
  industry?: string;
  password?: string;
  planId?: SubscriptionPlanId;
}

export interface UpdateProfileInput {
  fullName?: string;
  phoneNo?: string;
  department?: string;
  language?: string;
  dateFormat?: string;
  timezone?: string;
}

export interface LockoutStatus {
  isLockedOut: boolean;
  failedAttempts: number;
  lockoutUntil: number | null;
  remainingSeconds: number;
}

export interface AuthActionResult {
  ok: boolean;
  error?: string;
  session?: AuthSession;
  mfaRequired?: boolean;
  demoOtpCode?: string;
  attemptsRemaining?: number;
  lockoutRemainingSeconds?: number;
  lockoutUntil?: number;
}

export interface PasswordResetRequestResult {
  ok: boolean;
  error?: string;
  demoCode?: string;
  expiresAt?: number;
}

export type RolePermissionsMap = Record<UserRole, PageId[]>;
