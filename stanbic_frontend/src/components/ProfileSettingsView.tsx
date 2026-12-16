import React, { useCallback, useEffect, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  Eye,
  EyeOff,
  Globe,
  Lock,
  Monitor,
  RefreshCw,
  Save,
  ShieldCheck,
  Trash2,
  UserCog,
  WifiOff,
} from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../auth/AuthContext';
import type { UserSessionRecord } from '../types';

const LANGUAGE_OPTIONS = [
  { value: 'en', label: 'English (Botswana / International)' },
  { value: 'tn', label: 'Setswana' },
  { value: 'fr', label: 'French' },
];

const TIMEZONE_OPTIONS = [
  'Africa/Gaborone',
  'Africa/Johannesburg',
  'Africa/Nairobi',
  'UTC',
  'Europe/London',
];

const DATE_FORMAT_OPTIONS = [
  { value: 'dd/MM/yyyy HH:mm', label: 'dd/MM/yyyy HH:mm (16/12/2026 14:30)' },
  { value: 'MM/dd/yyyy', label: 'MM/dd/yyyy (12/16/2026)' },
  { value: 'yyyy-MM-dd', label: 'yyyy-MM-dd (2026-12-16)' },
  { value: 'dd MMM yyyy', label: 'dd MMM yyyy (16 Dec 2026)' },
];

export const ProfileSettingsView: React.FC = () => {
  const {
    user,
    session,
    securitySettings,
    updateProfile,
    changePassword,
  } = useAuth();

  // Personal Profile & Regional Preferences
  const [fullName, setFullName] = useState(user?.fullName ?? '');
  const [phoneNo, setPhoneNo] = useState(user?.phoneNo ?? '+267 361 8000');
  const [department, setDepartment] = useState(user?.department ?? 'Security & Asset Operations');
  const [language, setLanguage] = useState(user?.language ?? 'en');
  const [timezone, setTimezone] = useState(user?.timezone ?? 'Africa/Gaborone');
  const [dateFormat, setDateFormat] = useState(user?.dateFormat ?? 'dd/MM/yyyy HH:mm');

  const [savingProfile, setSavingProfile] = useState(false);
  const [profileBanner, setProfileBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(
    null,
  );

  // Active Sessions
  const [sessions, setSessions] = useState<UserSessionRecord[]>([]);
  const [loadingSessions, setLoadingSessions] = useState(true);
  const [offlineSessions, setOfflineSessions] = useState(false);
  const [revokingId, setRevokingId] = useState<string | null>(null);
  const [sessionBanner, setSessionBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(
    null,
  );

  // Change Password
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showCurrPwd, setShowCurrPwd] = useState(false);
  const [showNewPwd, setShowNewPwd] = useState(false);
  const [showConfPwd, setShowConfPwd] = useState(false);
  const [pwdSubmitting, setPwdSubmitting] = useState(false);
  const [pwdBanner, setPwdBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(
    null,
  );

  useEffect(() => {
    if (!user) return;
    setFullName(user.fullName);
    setPhoneNo(user.phoneNo ?? '');
    setDepartment(user.department ?? '');
    setLanguage(user.language ?? 'en');
    setTimezone(user.timezone ?? 'Africa/Gaborone');
    setDateFormat(user.dateFormat ?? 'dd/MM/yyyy HH:mm');
  }, [user]);

  const buildFallbackSessions = useCallback((): UserSessionRecord[] => {
    if (!session) return [];
    return [
      {
        sessionId: session.sessionId ?? 'sess-current-local',
        userId: session.user.id,
        orgId: session.user.orgId,
        email: session.user.email,
        status: 'ACTIVE',
        ipAddress: '127.0.0.1',
        userAgent: typeof navigator !== 'undefined' ? navigator.userAgent.slice(0, 64) : 'Browser',
        createdAt: new Date(session.issuedAt).toISOString(),
        lastActivityAt: new Date().toISOString(),
        expiresAt: new Date(session.expiresAt).toISOString(),
      },
    ];
  }, [session]);

  const loadSessions = useCallback(async () => {
    setLoadingSessions(true);
    try {
      const list = await api.getSessions();
      setSessions(list);
      setOfflineSessions(false);
    } catch {
      setSessions(buildFallbackSessions());
      setOfflineSessions(true);
    } finally {
      setLoadingSessions(false);
    }
  }, [buildFallbackSessions]);

  useEffect(() => {
    void loadSessions();
  }, [loadSessions]);

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setProfileBanner(null);
    if (fullName.trim().length < 2) {
      setProfileBanner({ type: 'error', text: 'Full name must be at least 2 characters.' });
      return;
    }

    setSavingProfile(true);
    try {
      const res = await updateProfile({
        fullName: fullName.trim(),
        phoneNo: phoneNo.trim() || undefined,
        department: department.trim() || undefined,
        language,
        timezone,
        dateFormat,
      });
      if (!res.ok) {
        setProfileBanner({ type: 'error', text: res.error ?? 'Failed to update profile.' });
        return;
      }
      setProfileBanner({
        type: 'success',
        text: 'Personal profile and regional preferences updated.',
      });
    } finally {
      setSavingProfile(false);
    }
  };

  const handleRevokeSession = async (sessionId: string) => {
    setSessionBanner(null);
    setRevokingId(sessionId);
    try {
      await api.revokeSession(sessionId);
      setSessions((prev) =>
        prev.map((s) => (s.sessionId === sessionId ? { ...s, status: 'REVOKED' } : s)),
      );
      setSessionBanner({ type: 'success', text: `Session ${sessionId} revoked.` });
    } catch {
      setSessions((prev) =>
        prev.map((s) => (s.sessionId === sessionId ? { ...s, status: 'REVOKED' } : s)),
      );
      setOfflineSessions(true);
      setSessionBanner({
        type: 'success',
        text: `Marked session ${sessionId} revoked in local session view.`,
      });
    } finally {
      setRevokingId(null);
    }
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setPwdBanner(null);
    if (!currentPassword) {
      setPwdBanner({ type: 'error', text: 'Please enter your current password.' });
      return;
    }
    if (newPassword.length < securitySettings.minPasswordLength) {
      setPwdBanner({
        type: 'error',
        text: `New password must be at least ${securitySettings.minPasswordLength} characters long.`,
      });
      return;
    }
    if (newPassword !== confirmPassword) {
      setPwdBanner({ type: 'error', text: 'New password and confirmation do not match.' });
      return;
    }

    setPwdSubmitting(true);
    try {
      const res = await changePassword(currentPassword, newPassword);
      if (!res.ok) {
        setPwdBanner({ type: 'error', text: res.error ?? 'Could not update password.' });
        return;
      }
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setPwdBanner({ type: 'success', text: 'Password updated successfully.' });
    } finally {
      setPwdSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Header Summary Card */}
      <div className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3.5 min-w-0">
          <div className="w-12 h-12 rounded-full bg-[#4eb849] text-slate-900 font-bold text-base flex items-center justify-center shrink-0">
            {user?.initials ?? 'SA'}
          </div>
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-lg font-bold text-slate-900 dark:text-slate-900 truncate">
                {user?.fullName ?? 'Operator Profile'}
              </h2>
              <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] dark:bg-emerald-950/60 dark:text-[#72c052] dark:border-emerald-800">
                {user?.roleLabel}
              </span>
              <span className="px-2 py-0.5 rounded-full text-[10px] font-mono font-bold bg-slate-100 text-slate-700 dark:bg-slate-50 dark:text-slate-600">
                {user?.planId}
              </span>
            </div>
            <div className="text-xs text-slate-500 dark:text-slate-500 truncate mt-0.5">
              {user?.email} • {user?.orgName} ({user?.orgId})
            </div>
          </div>
        </div>

        <div className="flex items-center gap-2 shrink-0 text-xs">
          <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-50 dark:bg-slate-50 border border-slate-200 dark:border-slate-200 text-slate-700 dark:text-slate-200 font-medium">
            <ShieldCheck className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
            Auth Mode: {session?.authMode === 'backend' ? 'Backend JWT' : 'Offline Demo'}
          </span>
        </div>
      </div>

      {/* Main Grid: Profile & Preferences + Change Password */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Personal Profile & Preferences Form */}
        <form
          onSubmit={handleSaveProfile}
          className="lg:col-span-2 bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-5"
        >
          <div className="flex items-center justify-between pb-3 border-b border-slate-100 dark:border-slate-200">
            <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
              <UserCog className="w-5 h-5 text-[#4eb849]" aria-hidden="true" />
              Personal Profile & Preferences
            </h3>
          </div>

          {profileBanner && (
            <div
              role={profileBanner.type === 'error' ? 'alert' : 'status'}
              className={`flex items-center gap-2 p-3 rounded-lg border text-xs ${
                profileBanner.type === 'error'
                  ? 'bg-red-50 border-red-200 text-red-700 dark:bg-red-950/40 dark:border-red-800 dark:text-red-300'
                  : 'bg-[#eaf7eb] border-[#cdeccf] text-slate-800 dark:bg-emerald-950/50 dark:border-emerald-800 dark:text-emerald-100'
              }`}
            >
              {profileBanner.type === 'error' ? (
                <AlertTriangle className="w-4 h-4 shrink-0" aria-hidden="true" />
              ) : (
                <CheckCircle2 className="w-4 h-4 text-[#4eb849] shrink-0" aria-hidden="true" />
              )}
              <span>{profileBanner.text}</span>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 text-xs">
            <div>
              <label
                htmlFor="prof-fullname"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Full Name *
              </label>
              <input
                id="prof-fullname"
                required
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label
                htmlFor="prof-phone"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Phone Number
              </label>
              <input
                id="prof-phone"
                value={phoneNo}
                onChange={(e) => setPhoneNo(e.target.value)}
                placeholder="+267 361 8000"
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label
                htmlFor="prof-dept"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Department
              </label>
              <input
                id="prof-dept"
                value={department}
                onChange={(e) => setDepartment(e.target.value)}
                placeholder="Security Operations"
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label
                htmlFor="prof-email"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Corporate Email (Read-only)
              </label>
              <input
                id="prof-email"
                readOnly
                value={user?.email ?? ''}
                className="w-full px-3 py-2 rounded-lg border border-slate-200 dark:border-slate-200 bg-slate-50 dark:bg-slate-50 text-slate-500 dark:text-slate-500 cursor-not-allowed"
              />
            </div>

            <div>
              <label
                htmlFor="prof-orgid"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Tenant Organization ID (Read-only)
              </label>
              <input
                id="prof-orgid"
                readOnly
                value={user?.orgId ?? ''}
                className="w-full px-3 py-2 rounded-lg font-mono border border-slate-200 dark:border-slate-200 bg-slate-50 dark:bg-slate-50 text-slate-500 dark:text-slate-500 cursor-not-allowed"
              />
            </div>

            <div>
              <label
                htmlFor="prof-lang"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Preferred Language
              </label>
              <select
                id="prof-lang"
                value={language}
                onChange={(e) => setLanguage(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                {LANGUAGE_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="prof-tz"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Timezone
              </label>
              <select
                id="prof-tz"
                value={timezone}
                onChange={(e) => setTimezone(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                {TIMEZONE_OPTIONS.map((tz) => (
                  <option key={tz} value={tz}>
                    {tz}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="prof-datefmt"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Date Format
              </label>
              <select
                id="prof-datefmt"
                value={dateFormat}
                onChange={(e) => setDateFormat(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                {DATE_FORMAT_OPTIONS.map((df) => (
                  <option key={df.value} value={df.value}>
                    {df.label}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="pt-2 flex items-center justify-between gap-3">
            <span className="text-[11px] text-slate-500 dark:text-slate-500 inline-flex items-center gap-1.5">
              <Globe className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
              Preferences sync to your account and active session.
            </span>
            <button
              type="submit"
              disabled={savingProfile}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-slate-900 text-xs font-semibold transition-colors cursor-pointer"
            >
              <Save className="w-3.5 h-3.5" aria-hidden="true" />
              {savingProfile ? 'Saving...' : 'Save Profile & Preferences'}
            </button>
          </div>
        </form>

        {/* Change Password Card */}
        <form
          onSubmit={handleChangePassword}
          className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-3.5 h-fit"
        >
          <div>
            <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
              <Lock className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
              Change Password
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-500 mt-0.5">
              Minimum {securitySettings.minPasswordLength} characters.
            </p>
          </div>

          {pwdBanner && (
            <div
              role={pwdBanner.type === 'error' ? 'alert' : 'status'}
              className={`flex items-start gap-2 p-3 rounded-lg border text-xs ${
                pwdBanner.type === 'error'
                  ? 'bg-red-50 border-red-200 text-red-700 dark:bg-red-950/40 dark:border-red-800 dark:text-red-300'
                  : 'bg-[#eaf7eb] border-[#cdeccf] text-slate-800 dark:bg-emerald-950/50 dark:border-emerald-800 dark:text-emerald-100'
              }`}
            >
              {pwdBanner.type === 'error' ? (
                <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
              ) : (
                <CheckCircle2 className="w-4 h-4 text-[#4eb849] shrink-0 mt-0.5" aria-hidden="true" />
              )}
              <span>{pwdBanner.text}</span>
            </div>
          )}

          <div className="space-y-3 text-xs">
            <div>
              <label
                htmlFor="prof-curr-pwd"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Current Password
              </label>
              <div className="relative">
                <input
                  id="prof-curr-pwd"
                  type={showCurrPwd ? 'text' : 'password'}
                  autoComplete="current-password"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  className="w-full pl-3 pr-9 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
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
                htmlFor="prof-new-pwd"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                New Password
              </label>
              <div className="relative">
                <input
                  id="prof-new-pwd"
                  type={showNewPwd ? 'text' : 'password'}
                  autoComplete="new-password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  className="w-full pl-3 pr-9 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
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
                htmlFor="prof-conf-pwd"
                className="block font-semibold text-slate-700 dark:text-slate-200 mb-1"
              >
                Confirm New Password
              </label>
              <div className="relative">
                <input
                  id="prof-conf-pwd"
                  type={showConfPwd ? 'text' : 'password'}
                  autoComplete="new-password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  className="w-full pl-3 pr-9 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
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
          </div>

          <button
            type="submit"
            disabled={pwdSubmitting}
            className="w-full py-2.5 px-3 rounded-lg bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-slate-900 text-xs font-semibold transition-colors cursor-pointer"
          >
            {pwdSubmitting ? 'Updating Password...' : 'Update Password'}
          </button>
        </form>
      </div>

      {/* Active Sessions Table */}
      <section
        aria-label="Active User Sessions"
        className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-4"
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
              <Monitor className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
              Active Sessions
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-500">
              Monitor active JWT sessions and revoke suspicious or stale logins.
            </p>
          </div>

          <div className="flex items-center gap-2">
            {offlineSessions && (
              <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-amber-50 text-amber-800 border border-amber-200 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-800">
                <WifiOff className="w-3 h-3" aria-hidden="true" />
                Local Session View
              </span>
            )}
            <button
              type="button"
              onClick={() => void loadSessions()}
              disabled={loadingSessions}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-200 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-50 cursor-pointer"
            >
              <RefreshCw
                className={`w-3.5 h-3.5 ${loadingSessions ? 'animate-spin' : ''}`}
                aria-hidden="true"
              />
              Refresh
            </button>
          </div>
        </div>

        {sessionBanner && (
          <div
            role="status"
            className="flex items-center gap-2 p-3 rounded-lg bg-[#eaf7eb] border border-[#cdeccf] text-xs text-slate-800 dark:bg-emerald-950/50 dark:border-emerald-800 dark:text-emerald-100"
          >
            <CheckCircle2 className="w-4 h-4 text-[#4eb849] shrink-0" aria-hidden="true" />
            <span>{sessionBanner.text}</span>
          </div>
        )}

        <div className="overflow-x-auto border border-slate-200 dark:border-slate-200 rounded-xl">
          <table className="w-full text-xs text-left">
            <thead className="bg-slate-50 dark:bg-slate-50 text-slate-600 dark:text-slate-600 uppercase border-b border-slate-200 dark:border-slate-200">
              <tr>
                <th className="py-2.5 px-3">Session</th>
                <th className="py-2.5 px-3">Account</th>
                <th className="py-2.5 px-3">Client / IP</th>
                <th className="py-2.5 px-3">Status</th>
                <th className="py-2.5 px-3">Expires</th>
                <th className="py-2.5 px-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {sessions.map((s) => {
                const isCurrent = session?.sessionId === s.sessionId;
                const isActive = s.status === 'ACTIVE';
                return (
                  <tr key={s.sessionId} className="hover:bg-slate-50/70 dark:hover:bg-slate-50">
                    <td className="py-2.5 px-3 font-mono text-[11px] text-slate-800 dark:text-slate-200">
                      <div className="flex items-center gap-1.5">
                        <span className="truncate max-w-[140px]">{s.sessionId}</span>
                        {isCurrent && (
                          <span className="px-1.5 py-0.5 rounded text-[9px] font-sans font-bold bg-[#eaf7eb] text-[#3da639] dark:bg-emerald-950/60 dark:text-[#72c052]">
                            Current
                          </span>
                        )}
                      </div>
                    </td>
                    <td className="py-2.5 px-3 text-slate-700 dark:text-slate-600">{s.email}</td>
                    <td className="py-2.5 px-3 text-slate-500 dark:text-slate-500">
                      <div>{s.ipAddress || '—'}</div>
                      <div className="text-[10px] truncate max-w-[200px]">{s.userAgent || ''}</div>
                    </td>
                    <td className="py-2.5 px-3">
                      <span
                        className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                          isActive
                            ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300'
                            : 'bg-slate-100 text-slate-600 dark:bg-slate-50 dark:text-slate-500'
                        }`}
                      >
                        {s.status}
                      </span>
                    </td>
                    <td className="py-2.5 px-3 text-[11px] text-slate-500 dark:text-slate-500 whitespace-nowrap">
                      <span className="inline-flex items-center gap-1">
                        <Clock className="w-3 h-3" aria-hidden="true" />
                        {new Date(s.expiresAt).toLocaleString()}
                      </span>
                    </td>
                    <td className="py-2.5 px-3 text-right">
                      <button
                        type="button"
                        disabled={!isActive || revokingId === s.sessionId}
                        onClick={() => void handleRevokeSession(s.sessionId)}
                        className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-[11px] font-semibold border border-red-200 dark:border-red-800 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/40 disabled:opacity-45 disabled:cursor-not-allowed cursor-pointer"
                      >
                        <Trash2 className="w-3 h-3" aria-hidden="true" />
                        Revoke
                      </button>
                    </td>
                  </tr>
                );
              })}
              {sessions.length === 0 && (
                <tr>
                  <td
                    colSpan={6}
                    className="py-6 text-center text-xs text-slate-500 dark:text-slate-500"
                  >
                    No active session records found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
};
