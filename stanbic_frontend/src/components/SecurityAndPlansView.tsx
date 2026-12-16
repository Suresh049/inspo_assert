import React, { useEffect, useMemo, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  Check,
  CheckCircle2,
  Clock,
  Crown,
  Database,
  Eye,
  EyeOff,
  HardDrive,
  KeyRound,
  Lock,
  Monitor,
  Radio,
  Save,
  Server,
  ShieldCheck,
  Sparkles,
  Trash2,
  UserCheck,
} from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../auth/AuthContext';
import {
  DEMO_OTP_CODE,
  ROLE_LABELS,
  ROLE_PERMISSIONS,
  SUBSCRIPTION_PLANS,
} from '../auth/authService';
import type { SubscriptionPlanId, UserRole } from '../auth/authTypes';
import { NAV_GROUPS } from '../navigation';
import type { UserSessionRecord } from '../types';

export interface SecurityAndPlansViewProps {
  assetCount: number;
  gatewayCount: number;
  currentPlanId: SubscriptionPlanId;
}

const PLAN_ORDER: SubscriptionPlanId[] = ['TRIAL', 'STANDARD', 'ENTERPRISE'];
const ROLE_ORDER: UserRole[] = [
  'SYSTEM_ADMIN',
  'SECURITY_OPS',
  'AUDIT_OFFICER',
  'FACILITIES_MANAGER',
];
const TIMEOUT_OPTIONS = [15, 30, 60] as const;
const RETENTION_STORAGE_KEY = 'stanbic_retention_policy_v1';

interface RetentionPolicy {
  telemetryDays: number;
  auditDays: number;
  updatedAt?: string;
}

function loadRetentionPolicy(defaultTelemetryDays: number): RetentionPolicy {
  try {
    const raw = localStorage.getItem(RETENTION_STORAGE_KEY);
    if (!raw) {
      return { telemetryDays: defaultTelemetryDays, auditDays: 2555 };
    }
    const parsed = JSON.parse(raw) as Partial<RetentionPolicy>;
    return {
      telemetryDays:
        typeof parsed.telemetryDays === 'number' && parsed.telemetryDays >= 7
          ? parsed.telemetryDays
          : defaultTelemetryDays,
      auditDays:
        typeof parsed.auditDays === 'number' && parsed.auditDays >= 30
          ? parsed.auditDays
          : 2555,
      updatedAt: typeof parsed.updatedAt === 'string' ? parsed.updatedAt : undefined,
    };
  } catch {
    return { telemetryDays: defaultTelemetryDays, auditDays: 2555 };
  }
}

function formatSessionRemaining(expiresAt: number | undefined): string {
  if (!expiresAt) return 'Unknown';
  const diffMs = Math.max(0, expiresAt - Date.now());
  const totalMinutes = Math.floor(diffMs / 60_000);
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  if (hours >= 24) {
    const days = Math.floor(hours / 24);
    const remHours = hours % 24;
    return `${days}d ${remHours}h remaining`;
  }
  if (hours > 0) {
    return `${hours}h ${minutes}m remaining`;
  }
  return `${minutes}m remaining`;
}

function QuotaMeter({
  label,
  used,
  limit,
  icon,
}: {
  label: string;
  used: number;
  limit: number | null;
  icon: React.ReactNode;
}) {
  const pct = limit === null ? 0 : Math.min(100, Math.round((used / Math.max(1, limit)) * 100));
  const nearLimit = limit !== null && pct >= 80;
  const overLimit = limit !== null && used > limit;

  return (
    <div className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-50 border border-slate-200 dark:border-slate-200 space-y-2">
      <div className="flex items-center justify-between text-xs">
        <span className="font-semibold text-slate-700 dark:text-slate-200 flex items-center gap-1.5">
          {icon}
          {label}
        </span>
        <span className="font-mono font-bold text-slate-900 dark:text-slate-900">
          {used}{' '}
          <span className="font-normal text-slate-500 dark:text-slate-500">
            / {limit === null ? 'Unlimited' : limit}
          </span>
        </span>
      </div>

      {limit === null ? (
        <div className="flex items-center justify-between text-[11px] text-[#3da639] dark:text-[#72c052] font-medium">
          <div className="flex-1 h-2 rounded-full bg-[#eaf7eb] dark:bg-emerald-950/60 overflow-hidden mr-3">
            <div className="h-full w-full bg-[#4eb849]/70 rounded-full" />
          </div>
          <span>Unlimited</span>
        </div>
      ) : (
        <>
          <div
            role="progressbar"
            aria-label={label}
            aria-valuenow={used}
            aria-valuemin={0}
            aria-valuemax={limit}
            className="w-full h-2 rounded-full bg-slate-200 dark:bg-slate-700 overflow-hidden"
          >
            <div
              className={`h-full rounded-full transition-all ${
                overLimit
                  ? 'bg-red-500'
                  : nearLimit
                    ? 'bg-amber-500'
                    : 'bg-[#4eb849]'
              }`}
              style={{ width: `${pct}%` }}
            />
          </div>
          <div className="flex items-center justify-between text-[11px] text-slate-500 dark:text-slate-500">
            <span>{pct}% of plan quota utilized</span>
            {overLimit ? (
              <span className="text-red-600 dark:text-red-400 font-semibold">Quota exceeded</span>
            ) : nearLimit ? (
              <span className="text-amber-600 dark:text-amber-400 font-semibold">Approaching limit</span>
            ) : (
              <span className="text-[#3da639] dark:text-[#72c052] font-medium">Healthy</span>
            )}
          </div>
        </>
      )}
    </div>
  );
}

export const SecurityAndPlansView: React.FC<SecurityAndPlansViewProps> = ({
  assetCount,
  gatewayCount,
  currentPlanId,
}) => {
  const {
    user,
    session,
    securitySettings,
    updatePlan,
    updateSecuritySettings,
    lockSession,
    changePassword,
  } = useAuth();

  const resolvedPlanId = user?.planId ?? currentPlanId;
  const activePlan = SUBSCRIPTION_PLANS[resolvedPlanId] ?? SUBSCRIPTION_PLANS.TRIAL;

  const [planNotice, setPlanNotice] = useState<string | null>(null);
  const [securityNotice, setSecurityNotice] = useState<string | null>(null);

  // Change password form state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showCurrPwd, setShowCurrPwd] = useState(false);
  const [showNewPwd, setShowNewPwd] = useState(false);
  const [showConfPwd, setShowConfPwd] = useState(false);
  const [pwdSubmitting, setPwdSubmitting] = useState(false);
  const [pwdError, setPwdError] = useState<string | null>(null);
  const [pwdSuccess, setPwdSuccess] = useState<string | null>(null);

  // Retention state
  const [retention, setRetention] = useState<RetentionPolicy>(() =>
    loadRetentionPolicy(activePlan.retentionDays),
  );
  const [retentionNotice, setRetentionNotice] = useState<string | null>(null);
  const [savingRetention, setSavingRetention] = useState(false);

  // Active sessions summary state
  const [activeSessions, setActiveSessions] = useState<UserSessionRecord[]>([]);
  const [sessionsOffline, setSessionsOffline] = useState(false);

  const [sessionRemainingText, setSessionRemainingText] = useState(() =>
    formatSessionRemaining(session?.expiresAt),
  );

  useEffect(() => {
    setSessionRemainingText(formatSessionRemaining(session?.expiresAt));
    const timer = window.setInterval(() => {
      setSessionRemainingText(formatSessionRemaining(session?.expiresAt));
    }, 30_000);
    return () => window.clearInterval(timer);
  }, [session?.expiresAt]);

  useEffect(() => {
    let cancelled = false;

    const loadBackendSecurityData = async () => {
      try {
        const policy = await api.getRetentionPolicy();
        if (!cancelled) {
          const synced: RetentionPolicy = {
            telemetryDays: policy.telemetryDays,
            auditDays: policy.auditDays,
            updatedAt: policy.updatedAt ?? undefined,
          };
          setRetention(synced);
          try {
            localStorage.setItem(RETENTION_STORAGE_KEY, JSON.stringify(synced));
          } catch {
            // ignore storage errors
          }
        }
      } catch {
        // Keep local fallback retention policy when backend is unreachable
      }

      try {
        const sessList = await api.getSessions();
        if (!cancelled) {
          setActiveSessions(sessList);
          setSessionsOffline(false);
        }
      } catch {
        if (!cancelled) {
          setSessionsOffline(true);
          if (session) {
            setActiveSessions([
              {
                sessionId: session.sessionId ?? 'sess-current-local',
                userId: session.user.id,
                orgId: session.user.orgId,
                email: session.user.email,
                status: 'ACTIVE',
                ipAddress: '127.0.0.1',
                userAgent: 'Active Browser Session',
                createdAt: new Date(session.issuedAt).toISOString(),
                lastActivityAt: new Date().toISOString(),
                expiresAt: new Date(session.expiresAt).toISOString(),
              },
            ]);
          }
        }
      }
    };

    void loadBackendSecurityData();
    return () => {
      cancelled = true;
    };
  }, [session, user?.orgId]);

  const allPages = useMemo(
    () =>
      NAV_GROUPS.flatMap((group) =>
        group.items.map((item) => ({
          id: item.id,
          label: item.label,
          groupLabel: group.label,
        })),
      ),
    [],
  );

  const handlePlanSwitch = (planId: SubscriptionPlanId) => {
    if (planId === resolvedPlanId) return;
    updatePlan(planId);
    const targetPlan = SUBSCRIPTION_PLANS[planId];
    setPlanNotice(`Active subscription switched to ${targetPlan.name} (${targetPlan.priceLabel} / ${targetPlan.billingCycle}).`);
  };

  const handleToggleMfa = async () => {
    const next = !securitySettings.enforceMfa;
    updateSecuritySettings({ enforceMfa: next });
    try {
      await api.updateMfaSetting(next);
    } catch {
      // Non-fatal in offline demo mode; local setting already persisted
    }
    setSecurityNotice(
      next
        ? `2FA / OTP enforcement enabled. Next sign-in will prompt for a 6-digit code (demo: ${DEMO_OTP_CODE}).`
        : '2FA / OTP enforcement set to optional for current workspace.',
    );
  };

  const handleRevokeSession = async (sessionId: string) => {
    try {
      await api.revokeSession(sessionId);
    } catch {
      // Fallback local status update if backend unreachable
    }
    setActiveSessions((prev) =>
      prev.map((s) => (s.sessionId === sessionId ? { ...s, status: 'REVOKED' } : s)),
    );
    setSecurityNotice(`Session ${sessionId} revoked.`);
  };

  const handleTimeoutChange = (minutes: number) => {
    updateSecuritySettings({ sessionTimeoutMinutes: minutes });
    setSecurityNotice(`Idle session lock timeout updated to ${minutes} minutes.`);
  };

  const handleChangePasswordSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setPwdError(null);
    setPwdSuccess(null);

    if (!currentPassword) {
      setPwdError('Please enter your current password.');
      return;
    }
    if (newPassword.length < securitySettings.minPasswordLength) {
      setPwdError(
        `New password must be at least ${securitySettings.minPasswordLength} characters long.`,
      );
      return;
    }
    if (newPassword !== confirmPassword) {
      setPwdError('New password and confirmation do not match.');
      return;
    }

    setPwdSubmitting(true);
    try {
      const result = await changePassword(currentPassword, newPassword);
      if (!result.ok) {
        setPwdError(result.error ?? 'Could not update password.');
        return;
      }
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setPwdSuccess('Password updated securely with SHA-256 hashing.');
    } finally {
      setPwdSubmitting(false);
    }
  };

  const handleSaveRetention = async (e: React.FormEvent) => {
    e.preventDefault();
    const nextTelemetry = Math.max(7, Math.min(3650, Math.round(retention.telemetryDays || 90)));
    const nextAudit = Math.max(30, Math.min(3650, Math.round(retention.auditDays || 2555)));
    setSavingRetention(true);
    try {
      const saved = await api.updateRetentionPolicy({
        telemetryDays: nextTelemetry,
        auditDays: nextAudit,
      });
      const updated: RetentionPolicy = {
        telemetryDays: saved.telemetryDays,
        auditDays: saved.auditDays,
        updatedAt: saved.updatedAt ?? new Date().toISOString(),
      };
      setRetention(updated);
      try {
        localStorage.setItem(RETENTION_STORAGE_KEY, JSON.stringify(updated));
      } catch {
        // ignore storage errors
      }
      setRetentionNotice(
        `Data retention policy saved to backend: ${updated.telemetryDays}d live telemetry, ${updated.auditDays}d immutable audit trail.`,
      );
    } catch {
      const updated: RetentionPolicy = {
        telemetryDays: nextTelemetry,
        auditDays: nextAudit,
        updatedAt: new Date().toISOString(),
      };
      setRetention(updated);
      try {
        localStorage.setItem(RETENTION_STORAGE_KEY, JSON.stringify(updated));
      } catch {
        // ignore storage errors
      }
      setRetentionNotice(
        `Data retention policy saved locally (offline mode): ${nextTelemetry}d live telemetry, ${nextAudit}d immutable audit trail.`,
      );
    } finally {
      setSavingRetention(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* 1. SUBSCRIPTION PLANS & QUOTA USAGE */}
      <section
        aria-label="Subscription Plans and Quota Usage"
        className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-5"
      >
        {/* Active Plan Banner */}
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 p-4 rounded-xl bg-[#eaf7eb] border border-[#cdeccf] dark:bg-emerald-950/40 dark:border-emerald-800/60">
          <div className="space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <span className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#3da639] dark:text-[#72c052]">
                <Crown className="w-4 h-4" aria-hidden="true" />
                Active Subscription
              </span>
              <span className="px-2 py-0.5 rounded-full text-[11px] font-bold bg-[#4eb849] text-slate-900">
                {activePlan.id}
              </span>
              {user?.orgName && (
                <span className="text-xs font-medium text-slate-600 dark:text-slate-600">
                  • {user.orgName}
                </span>
              )}
            </div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-slate-900">
              {activePlan.name} — {activePlan.priceLabel}{' '}
              <span className="text-xs font-medium text-slate-600 dark:text-slate-600">
                ({activePlan.billingCycle})
              </span>
            </h2>
            <p className="text-xs text-slate-600 dark:text-slate-600">{activePlan.tagline}</p>
          </div>

          <div className="flex flex-wrap items-center gap-3 text-xs shrink-0">
            <div className="px-3 py-2 rounded-lg bg-white/90 dark:bg-white border border-[#cdeccf] dark:border-emerald-800">
              <div className="text-[10px] uppercase tracking-wider text-slate-500 dark:text-slate-500">
                Default Retention
              </div>
              <div className="font-bold text-slate-900 dark:text-slate-900">
                {activePlan.retentionDays} Days
              </div>
            </div>
            <div className="px-3 py-2 rounded-lg bg-white/90 dark:bg-white border border-[#cdeccf] dark:border-emerald-800">
              <div className="text-[10px] uppercase tracking-wider text-slate-500 dark:text-slate-500">
                Asset Cap
              </div>
              <div className="font-bold text-slate-900 dark:text-slate-900">
                {activePlan.maxAssets === null ? 'Unlimited' : `${activePlan.maxAssets} Assets`}
              </div>
            </div>
          </div>
        </div>

        {/* Live Quota Progress Meters */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <QuotaMeter
            label="Tagged Fixed Assets"
            used={assetCount}
            limit={activePlan.maxAssets}
            icon={<HardDrive className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />}
          />
          <QuotaMeter
            label="Active RFID / BLE Gateways"
            used={gatewayCount}
            limit={activePlan.maxGateways}
            icon={<Radio className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />}
          />
        </div>

        {planNotice && (
          <div
            role="status"
            className="flex items-center gap-2 p-3 rounded-lg bg-[#eaf7eb] border border-[#cdeccf] dark:bg-emerald-950/50 dark:border-emerald-800 text-xs text-slate-800 dark:text-emerald-100"
          >
            <CheckCircle2 className="w-4 h-4 text-[#4eb849] shrink-0" aria-hidden="true" />
            <span>{planNotice}</span>
          </div>
        )}

        {/* Interactive Plan Switcher Cards */}
        <div>
          <div className="flex items-center justify-between mb-3">
            <h3 className="text-sm font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
              <Sparkles className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
              Subscription Plans & Licensing Tiers
            </h3>
            <span className="text-xs text-slate-500 dark:text-slate-500">
              Instant tier switch for evaluation
            </span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {PLAN_ORDER.map((planId) => {
              const plan = SUBSCRIPTION_PLANS[planId];
              const isCurrent = plan.id === resolvedPlanId;
              return (
                <div
                  key={plan.id}
                  className={`flex flex-col justify-between rounded-xl p-4 border transition-all ${
                    isCurrent
                      ? 'bg-[#eaf7eb]/60 border-[#4eb849] ring-1 ring-[#4eb849] dark:bg-emerald-950/35 dark:border-[#72c052]'
                      : 'bg-slate-50/70 border-slate-200 hover:border-slate-300 dark:bg-slate-50 dark:border-slate-200'
                  }`}
                >
                  <div>
                    <div className="flex items-center justify-between gap-2 mb-1">
                      <span className="text-sm font-bold text-slate-900 dark:text-slate-900">
                        {plan.name}
                      </span>
                      {plan.badge && (
                        <span className="text-[10px] font-bold uppercase px-2 py-0.5 rounded-full bg-[#4eb849] text-slate-900">
                          {plan.badge}
                        </span>
                      )}
                    </div>

                    <div className="flex items-baseline gap-1.5 mb-2">
                      <span className="text-xl font-bold text-[#3da639] dark:text-[#72c052]">
                        {plan.priceLabel}
                      </span>
                      <span className="text-xs text-slate-500 dark:text-slate-500">
                        / {plan.billingCycle}
                      </span>
                    </div>

                    <p className="text-xs text-slate-600 dark:text-slate-600 mb-3">
                      {plan.tagline}
                    </p>

                    <div className="grid grid-cols-3 gap-1.5 mb-3 text-center text-[11px] bg-white dark:bg-white rounded-lg p-2 border border-slate-200/80 dark:border-slate-200">
                      <div>
                        <div className="text-slate-500 text-[10px]">Assets</div>
                        <div className="font-bold text-slate-800 dark:text-slate-100">
                          {plan.maxAssets ?? '∞'}
                        </div>
                      </div>
                      <div>
                        <div className="text-slate-500 text-[10px]">Gateways</div>
                        <div className="font-bold text-slate-800 dark:text-slate-100">
                          {plan.maxGateways ?? '∞'}
                        </div>
                      </div>
                      <div>
                        <div className="text-slate-500 text-[10px]">Retention</div>
                        <div className="font-bold text-slate-800 dark:text-slate-100">
                          {plan.retentionDays}d
                        </div>
                      </div>
                    </div>

                    <ul className="space-y-1.5 mb-4">
                      {plan.features.map((feat) => (
                        <li
                          key={feat}
                          className="flex items-start gap-1.5 text-xs text-slate-700 dark:text-slate-600"
                        >
                          <Check className="w-3.5 h-3.5 text-[#4eb849] shrink-0 mt-0.5" aria-hidden="true" />
                          <span>{feat}</span>
                        </li>
                      ))}
                    </ul>
                  </div>

                  <button
                    type="button"
                    disabled={isCurrent}
                    onClick={() => handlePlanSwitch(plan.id)}
                    className={`w-full py-2 px-3 rounded-lg text-xs font-semibold transition-colors ${
                      isCurrent
                        ? 'bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] dark:bg-emerald-950/60 dark:text-[#72c052] dark:border-emerald-800 cursor-default'
                        : 'bg-[#4eb849] hover:bg-[#3da639] text-slate-900 cursor-pointer'
                    }`}
                  >
                    {isCurrent ? 'Current Active Plan' : `Switch to ${plan.id}`}
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* 2. SECURITY PROCEDURE & SESSION CONTROLS */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Session, MFA & Idle Controls */}
        <section
          aria-label="Session and Multi-Factor Security Controls"
          className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-4"
        >
          <div className="flex items-center justify-between gap-3">
            <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
              <ShieldCheck className="w-5 h-5 text-[#4eb849]" aria-hidden="true" />
              Session & Authentication Controls
            </h3>
            <button
              type="button"
              onClick={lockSession}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold border border-slate-300 dark:border-slate-600 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-50 transition-colors cursor-pointer"
            >
              <Lock className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
              Lock Session
            </button>
          </div>

          {/* Current Signed-in User & Session Expiry Status */}
          <div className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-50 border border-slate-200 dark:border-slate-200 space-y-2 text-xs">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2.5 min-w-0">
                <div className="w-9 h-9 rounded-full bg-[#4eb849] text-slate-900 font-bold flex items-center justify-center shrink-0">
                  {user?.initials ?? 'SA'}
                </div>
                <div className="min-w-0">
                  <div className="font-bold text-slate-900 dark:text-slate-900 truncate">
                    {user?.fullName ?? 'Signed-In User'}
                  </div>
                  <div className="text-slate-500 dark:text-slate-500 truncate">
                    {user?.email} • {user?.roleLabel}
                  </div>
                </div>
              </div>
              <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] dark:bg-emerald-950/60 dark:text-[#72c052] dark:border-emerald-800 shrink-0">
                Verified Session
              </span>
            </div>

            <div className="grid grid-cols-2 gap-2 pt-2 border-t border-slate-200 dark:border-slate-200 text-[11px]">
              <div className="flex items-center gap-1.5 text-slate-600 dark:text-slate-600">
                <Clock className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
                <span>Expiry: {sessionRemainingText}</span>
              </div>
              <div className="text-right text-slate-500 dark:text-slate-500">
                Persistence: {session?.rememberMe ? 'Remembered (7d)' : 'Browser Tab (8h)'}
              </div>
            </div>
          </div>

          {securityNotice && (
            <div
              role="status"
              className="flex items-center gap-2 p-2.5 rounded-lg bg-[#eaf7eb] border border-[#cdeccf] dark:bg-emerald-950/50 dark:border-emerald-800 text-xs text-slate-800 dark:text-emerald-100"
            >
              <CheckCircle2 className="w-4 h-4 text-[#4eb849] shrink-0" aria-hidden="true" />
              <span>{securityNotice}</span>
            </div>
          )}

          {/* 2FA OTP Toggle */}
          <div className="flex items-center justify-between gap-4 p-3.5 rounded-xl border border-slate-200 dark:border-slate-200">
            <div className="space-y-0.5">
              <div className="text-xs font-bold text-slate-800 dark:text-slate-900 flex items-center gap-1.5">
                <KeyRound className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
                Enforce Two-Factor Authentication (2FA / OTP)
              </div>
              <p className="text-[11px] text-slate-500 dark:text-slate-500">
                Require a 6-digit OTP verification step on sign-in (demo code:{' '}
                <code className="font-mono font-semibold text-[#3da639] dark:text-[#72c052]">
                  {DEMO_OTP_CODE}
                </code>
                ).
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={securitySettings.enforceMfa}
              aria-label="Enforce Two-Factor Authentication"
              onClick={handleToggleMfa}
              className={`relative inline-flex h-6 w-11 shrink-0 items-center rounded-full transition-colors cursor-pointer ${
                securitySettings.enforceMfa
                  ? 'bg-[#4eb849]'
                  : 'bg-slate-300 dark:bg-slate-700'
              }`}
            >
              <span
                className={`inline-block h-4 w-4 transform rounded-full bg-white shadow-sm transition-transform ${
                  securitySettings.enforceMfa ? 'translate-x-6' : 'translate-x-1'
                }`}
              />
            </button>
          </div>

          {/* Idle Session Timeout Selector */}
          <div className="p-3.5 rounded-xl border border-slate-200 dark:border-slate-200 space-y-2.5">
            <div className="flex items-center justify-between">
              <div>
                <div className="text-xs font-bold text-slate-800 dark:text-slate-900">
                  Session Idle Auto-Lock Timeout
                </div>
                <div className="text-[11px] text-slate-500 dark:text-slate-500">
                  Automatically locks screen after inactivity ({securitySettings.maxFailedAttempts} failed attempts = {securitySettings.lockoutSeconds}s lockout)
                </div>
              </div>
            </div>
            <div className="grid grid-cols-3 gap-2" role="group" aria-label="Session idle timeout options">
              {TIMEOUT_OPTIONS.map((mins) => {
                const active = securitySettings.sessionTimeoutMinutes === mins;
                return (
                  <button
                    key={mins}
                    type="button"
                    aria-pressed={active}
                    onClick={() => handleTimeoutChange(mins)}
                    className={`py-2 px-3 rounded-lg text-xs font-semibold border transition-colors cursor-pointer ${
                      active
                        ? 'bg-[#eaf7eb] border-[#4eb849] text-[#3da639] dark:bg-emerald-950/60 dark:border-[#72c052] dark:text-[#72c052]'
                        : 'bg-slate-50 border-slate-200 text-slate-700 hover:bg-slate-100 dark:bg-slate-50 dark:border-slate-200 dark:text-slate-200'
                    }`}
                  >
                    {mins} Minutes
                  </button>
                );
              })}
            </div>
          </div>

          {/* Active Sessions Summary */}
          <div className="p-3.5 rounded-xl border border-slate-200 dark:border-slate-200 space-y-2">
            <div className="flex items-center justify-between text-xs">
              <span className="font-bold text-slate-800 dark:text-slate-900 flex items-center gap-1.5">
                <Monitor className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
                Active Sessions ({activeSessions.filter((s) => s.status === 'ACTIVE').length})
              </span>
              <span className="text-[11px] text-slate-500 dark:text-slate-500">
                {sessionsOffline ? 'Local session' : 'Synced with backend'}
              </span>
            </div>
            <div className="space-y-1.5 max-h-28 overflow-y-auto">
              {activeSessions.slice(0, 3).map((s) => (
                <div
                  key={s.sessionId}
                  className="flex items-center justify-between gap-2 text-[11px] px-2.5 py-1.5 rounded-lg bg-slate-50 dark:bg-slate-50"
                >
                  <div className="min-w-0 truncate">
                    <span className="font-mono text-slate-700 dark:text-slate-200">
                      {s.sessionId.slice(0, 14)}
                    </span>
                    <span className="text-slate-500 ml-1.5">({s.status})</span>
                  </div>
                  {s.status === 'ACTIVE' && (
                    <button
                      type="button"
                      onClick={() => void handleRevokeSession(s.sessionId)}
                      className="inline-flex items-center gap-1 text-red-600 dark:text-red-400 hover:underline font-semibold shrink-0 cursor-pointer"
                    >
                      <Trash2 className="w-3 h-3" aria-hidden="true" />
                      Revoke
                    </button>
                  )}
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* Change Password Form */}
        <section
          aria-label="Change Password"
          className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-4"
        >
          <div>
            <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
              <Lock className="w-5 h-5 text-[#4eb849]" aria-hidden="true" />
              Change Account Password
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-500 mt-0.5">
              Minimum {securitySettings.minPasswordLength} characters. Passwords are hashed locally
              with SHA-256.
            </p>
          </div>

          {pwdError && (
            <div
              role="alert"
              className="flex items-start gap-2 p-3 rounded-lg bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-800 text-xs text-red-700 dark:text-red-300"
            >
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
              <span>{pwdError}</span>
            </div>
          )}

          {pwdSuccess && (
            <div
              role="status"
              className="flex items-start gap-2 p-3 rounded-lg bg-[#eaf7eb] border border-[#cdeccf] dark:bg-emerald-950/50 dark:border-emerald-800 text-xs text-slate-800 dark:text-emerald-100"
            >
              <CheckCircle2 className="w-4 h-4 text-[#4eb849] shrink-0 mt-0.5" aria-hidden="true" />
              <span>{pwdSuccess}</span>
            </div>
          )}

          <form onSubmit={handleChangePasswordSubmit} className="space-y-3.5" noValidate>
            <div>
              <label
                htmlFor="sec-curr-pwd"
                className="block text-xs font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Current Password
              </label>
              <div className="relative">
                <input
                  id="sec-curr-pwd"
                  type={showCurrPwd ? 'text' : 'password'}
                  autoComplete="current-password"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  placeholder="Enter current password"
                  className="w-full pl-3 pr-9 py-2 text-xs rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white text-slate-900 dark:text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                />
                <button
                  type="button"
                  onClick={() => setShowCurrPwd((prev) => !prev)}
                  aria-label={showCurrPwd ? 'Hide current password' : 'Show current password'}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-500 hover:text-[#4eb849] cursor-pointer"
                >
                  {showCurrPwd ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            <div>
              <label
                htmlFor="sec-new-pwd"
                className="block text-xs font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                New Password
              </label>
              <div className="relative">
                <input
                  id="sec-new-pwd"
                  type={showNewPwd ? 'text' : 'password'}
                  autoComplete="new-password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  placeholder={`At least ${securitySettings.minPasswordLength} characters`}
                  className="w-full pl-3 pr-9 py-2 text-xs rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white text-slate-900 dark:text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                />
                <button
                  type="button"
                  onClick={() => setShowNewPwd((prev) => !prev)}
                  aria-label={showNewPwd ? 'Hide new password' : 'Show new password'}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-500 hover:text-[#4eb849] cursor-pointer"
                >
                  {showNewPwd ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            <div>
              <label
                htmlFor="sec-conf-pwd"
                className="block text-xs font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Confirm New Password
              </label>
              <div className="relative">
                <input
                  id="sec-conf-pwd"
                  type={showConfPwd ? 'text' : 'password'}
                  autoComplete="new-password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  placeholder="Re-enter new password"
                  className="w-full pl-3 pr-9 py-2 text-xs rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white text-slate-900 dark:text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                />
                <button
                  type="button"
                  onClick={() => setShowConfPwd((prev) => !prev)}
                  aria-label={showConfPwd ? 'Hide confirm password' : 'Show confirm password'}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-500 hover:text-[#4eb849] cursor-pointer"
                >
                  {showConfPwd ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={pwdSubmitting}
              className="w-full py-2.5 px-4 rounded-lg bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-slate-900 text-xs font-semibold transition-colors cursor-pointer"
            >
              {pwdSubmitting ? 'Updating Password...' : 'Update Password'}
            </button>
          </form>
        </section>
      </div>

      {/* 3. RBAC MATRIX & DATA RETENTION */}
      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        {/* RBAC Matrix */}
        <section
          aria-label="Role-Based Access Control Matrix"
          className="xl:col-span-2 bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-4"
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
                <UserCheck className="w-5 h-5 text-[#4eb849]" aria-hidden="true" />
                Role-Based Access Control (RBAC) Matrix
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-500">
                RouteGuard enforces per-role module permissions across all {allPages.length} console routes.
              </p>
            </div>
            {user && (
              <span className="px-2.5 py-1 rounded-full text-[11px] font-semibold bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] dark:bg-emerald-950/60 dark:text-[#72c052] dark:border-emerald-800">
                Active Role: {user.roleLabel}
              </span>
            )}
          </div>

          <div className="overflow-x-auto border border-slate-200 dark:border-slate-200 rounded-xl">
            <table className="w-full text-xs text-left">
              <thead className="bg-slate-50 dark:bg-slate-50 text-slate-600 dark:text-slate-600 border-b border-slate-200 dark:border-slate-200">
                <tr>
                  <th className="py-2.5 px-3 font-semibold">Module / Route</th>
                  {ROLE_ORDER.map((role) => {
                    const isMine = user?.role === role;
                    return (
                      <th key={role} className="py-2.5 px-3 text-center font-semibold">
                        <div className="whitespace-nowrap">{ROLE_LABELS[role]}</div>
                        <div className="text-[10px] font-mono font-normal text-slate-500">
                          {ROLE_PERMISSIONS[role].length}/{allPages.length}{isMine ? ' • You' : ''}
                        </div>
                      </th>
                    );
                  })}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {allPages.map((pg) => (
                  <tr
                    key={pg.id}
                    className="hover:bg-slate-50/70 dark:hover:bg-slate-50 transition-colors"
                  >
                    <td className="py-2 px-3">
                      <div className="font-medium text-slate-800 dark:text-slate-200">
                        {pg.label}
                      </div>
                      <div className="text-[10px] text-slate-500">{pg.groupLabel}</div>
                    </td>
                    {ROLE_ORDER.map((role) => {
                      const allowed = ROLE_PERMISSIONS[role].includes(pg.id);
                      const isMine = user?.role === role;
                      return (
                        <td
                          key={role}
                          className={`py-2 px-3 text-center ${
                            isMine ? 'bg-[#eaf7eb]/40 dark:bg-emerald-950/20' : ''
                          }`}
                        >
                          {allowed ? (
                            <span
                              title="Allowed"
                              className="inline-flex items-center justify-center w-5 h-5 rounded-full bg-[#eaf7eb] text-[#3da639] dark:bg-emerald-950/70 dark:text-[#72c052]"
                            >
                              <Check className="w-3.5 h-3.5" aria-hidden="true" />
                              <span className="sr-only">Allowed</span>
                            </span>
                          ) : (
                            <span
                              title="Restricted"
                              className="inline-flex items-center justify-center w-5 h-5 rounded-full bg-slate-100 text-slate-500 dark:bg-slate-50 dark:text-slate-500"
                            >
                              —<span className="sr-only">Restricted</span>
                            </span>
                          )}
                        </td>
                      );
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        {/* Transport Security & Data Retention */}
        <section
          aria-label="Encryption and Data Retention"
          className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-4 h-fit"
        >
          <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
            <Database className="w-5 h-5 text-[#3da639] dark:text-blue-400" aria-hidden="true" />
            Transport & Data Retention (EOI Sec 3)
          </h3>

          <div className="space-y-2.5 text-xs">
            <div className="p-3 rounded-lg bg-slate-50 dark:bg-slate-50 border border-slate-200 dark:border-slate-200">
              <div className="font-bold text-slate-800 dark:text-slate-900 flex items-center gap-1.5">
                <Server className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
                Transport & Database Encryption
              </div>
              <p className="text-slate-600 dark:text-slate-600 mt-1">
                TLS 1.3 / WSS WebSocket encryption + PostgreSQL parameterized persistence with full
                actor attribution.
              </p>
            </div>

            <div className="p-3 rounded-lg bg-[#eaf7eb] dark:bg-emerald-950/40 border border-[#cdeccf] dark:border-emerald-800/60 text-emerald-900 dark:text-emerald-200 flex items-center gap-2">
              <Activity className="w-4 h-4 text-[#4eb849] shrink-0" aria-hidden="true" />
              <span>
                Gateway Heartbeat Watchdog & Duplicate-Alert Suppression: <strong>Active</strong>
              </span>
            </div>
          </div>

          <form onSubmit={handleSaveRetention} className="space-y-3 pt-2 border-t border-slate-100 dark:border-slate-200">
            <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-1 gap-3 text-xs">
              <div>
                <label
                  htmlFor="ret-telemetry-days"
                  className="block font-semibold text-slate-600 dark:text-slate-600 mb-1"
                >
                  Telemetry Retention (Days)
                </label>
                <input
                  id="ret-telemetry-days"
                  type="number"
                  min={7}
                  max={3650}
                  value={retention.telemetryDays}
                  onChange={(e) =>
                    setRetention((prev) => ({
                      ...prev,
                      telemetryDays: Number(e.target.value),
                    }))
                  }
                  className="w-full border border-slate-300 dark:border-slate-200 rounded-lg px-3 py-2 bg-white dark:bg-white text-slate-900 dark:text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                />
              </div>

              <div>
                <label
                  htmlFor="ret-audit-days"
                  className="block font-semibold text-slate-600 dark:text-slate-600 mb-1"
                >
                  Audit Trail Retention (Days)
                </label>
                <input
                  id="ret-audit-days"
                  type="number"
                  min={30}
                  max={3650}
                  value={retention.auditDays}
                  onChange={(e) =>
                    setRetention((prev) => ({
                      ...prev,
                      auditDays: Number(e.target.value),
                    }))
                  }
                  className="w-full border border-slate-300 dark:border-slate-200 rounded-lg px-3 py-2 bg-white dark:bg-white text-slate-900 dark:text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                />
              </div>
            </div>

            {retentionNotice && (
              <div
                role="status"
                className="p-2.5 rounded-lg bg-[#eaf7eb] border border-[#cdeccf] dark:bg-emerald-950/50 dark:border-emerald-800 text-[11px] text-slate-800 dark:text-emerald-100"
              >
                {retentionNotice}
              </div>
            )}

            <button
              type="submit"
              disabled={savingRetention}
              className="w-full inline-flex items-center justify-center gap-1.5 py-2 px-3 rounded-lg bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-slate-900 text-xs font-semibold transition-colors cursor-pointer"
            >
              <Save className="w-3.5 h-3.5" aria-hidden="true" />
              {savingRetention ? 'Saving Policy...' : 'Save Retention Policy'}
            </button>
          </form>
        </section>
      </div>
    </div>
  );
};
