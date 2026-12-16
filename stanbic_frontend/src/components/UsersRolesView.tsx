import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Eye,
  EyeOff,
  KeyRound,
  RefreshCw,
  Search,
  Shield,
  UserCheck,
  UserPlus,
  Users,
  WifiOff,
} from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../auth/AuthContext';
import {
  DEMO_ACCOUNTS,
  ROLE_LABELS,
  ROLE_PERMISSIONS,
} from '../auth/authService';
import type { UserRole } from '../auth/authTypes';
import { findPageLabel } from '../navigation';
import type { AppUserRecord } from '../types';

const ROLE_ORDER: UserRole[] = [
  'SYSTEM_ADMIN',
  'SECURITY_OPS',
  'AUDIT_OFFICER',
  'FACILITIES_MANAGER',
];

const LOCAL_USERS_KEY = 'stanbic_local_directory_users_v1';

function computeInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'SA';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function buildFallbackUsers(orgId: string): AppUserRecord[] {
  const defaults: AppUserRecord[] = DEMO_ACCOUNTS.map((demo, idx) => ({
    id: idx + 1,
    orgId,
    email: demo.email,
    fullName: demo.fullName,
    initials: computeInitials(demo.fullName),
    phoneNo: idx === 0 ? '+267 361 8001' : `+267 361 801${idx}`,
    department:
      demo.role === 'SYSTEM_ADMIN'
        ? 'IT Governance'
        : demo.role === 'SECURITY_OPS'
          ? 'Physical & Cyber Security'
          : demo.role === 'AUDIT_OFFICER'
            ? 'Internal Audit'
            : 'Facilities Management',
    role: demo.role,
    mfaEnabled: false,
    active: true,
    language: 'en',
    dateFormat: 'dd/MM/yyyy HH:mm',
    timezone: 'Africa/Gaborone',
    lastLoginAt: new Date(Date.now() - idx * 3_600_000).toISOString(),
  }));

  try {
    const raw = localStorage.getItem(`${LOCAL_USERS_KEY}_${orgId}`);
    if (!raw) return defaults;
    const extra = JSON.parse(raw) as unknown;
    if (!Array.isArray(extra)) return defaults;
    return extra as AppUserRecord[];
  } catch {
    return defaults;
  }
}

export const UsersRolesView: React.FC = () => {
  const { user: currentUser } = useAuth();
  const activeOrgId = currentUser?.orgId ?? 'ORG-STANBIC-BW';
  const isAdmin = currentUser?.role === 'SYSTEM_ADMIN';

  const [users, setUsers] = useState<AppUserRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [offlineMode, setOfflineMode] = useState(false);

  const [searchQuery, setSearchQuery] = useState('');
  const [roleFilter, setRoleFilter] = useState<string>('ALL');

  // Create user form
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [department, setDepartment] = useState('Security Operations');
  const [phoneNo, setPhoneNo] = useState('+267 ');
  const [role, setRole] = useState<UserRole>('SECURITY_OPS');
  const [tempPassword, setTempPassword] = useState('Stanbic@2026');
  const [showPassword, setShowPassword] = useState(false);
  const [creating, setCreating] = useState(false);

  const [busyUserId, setBusyUserId] = useState<number | string | null>(null);
  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const loadUsers = useCallback(async () => {
    setLoading(true);
    try {
      const list = await api.getUsers();
      setUsers(list);
      setOfflineMode(false);
    } catch {
      setUsers(buildFallbackUsers(activeOrgId));
      setOfflineMode(true);
    } finally {
      setLoading(false);
    }
  }, [activeOrgId]);

  useEffect(() => {
    void loadUsers();
  }, [loadUsers]);

  const persistLocalUsers = (nextUsers: AppUserRecord[]) => {
    try {
      localStorage.setItem(`${LOCAL_USERS_KEY}_${activeOrgId}`, JSON.stringify(nextUsers));
    } catch {
      // ignore storage errors
    }
  };

  const handleCreateUser = async (e: React.FormEvent) => {
    e.preventDefault();
    setBanner(null);

    const trimmedName = fullName.trim();
    const trimmedEmail = email.trim().toLowerCase();
    if (trimmedName.length < 2) {
      setBanner({ type: 'error', text: 'Full name must be at least 2 characters.' });
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedEmail)) {
      setBanner({ type: 'error', text: 'Please enter a valid corporate email address.' });
      return;
    }
    if (tempPassword.length < 8) {
      setBanner({ type: 'error', text: 'Temporary password must be at least 8 characters.' });
      return;
    }

    setCreating(true);
    try {
      const created = await api.createUser({
        fullName: trimmedName,
        email: trimmedEmail,
        password: tempPassword,
        role,
        department: department.trim() || undefined,
        phoneNo: phoneNo.trim() || undefined,
      });
      setUsers((prev) => [created, ...prev]);
      setOfflineMode(false);
      setBanner({
        type: 'success',
        text: `User ${created.fullName} (${ROLE_LABELS[created.role]}) provisioned.`,
      });
      setFullName('');
      setEmail('');
    } catch (err) {
      const msg = err instanceof Error ? err.message : '';
      if (msg.toLowerCase().includes('already exists')) {
        setBanner({ type: 'error', text: msg });
        return;
      }
      if (users.some((u) => u.email.toLowerCase() === trimmedEmail)) {
        setBanner({ type: 'error', text: `User ${trimmedEmail} already exists in directory.` });
        return;
      }
      const localRecord: AppUserRecord = {
        id: Date.now(),
        orgId: activeOrgId,
        email: trimmedEmail,
        fullName: trimmedName,
        initials: computeInitials(trimmedName),
        phoneNo: phoneNo.trim() || null,
        department: department.trim() || null,
        role,
        mfaEnabled: false,
        active: true,
        language: 'en',
        dateFormat: 'dd/MM/yyyy HH:mm',
        timezone: 'Africa/Gaborone',
        lastLoginAt: null,
      };
      const next = [localRecord, ...users];
      setUsers(next);
      persistLocalUsers(next);
      setOfflineMode(true);
      setBanner({
        type: 'success',
        text: `Provisioned ${localRecord.fullName} in local offline directory.`,
      });
      setFullName('');
      setEmail('');
    } finally {
      setCreating(false);
    }
  };

  const handleRoleChange = async (target: AppUserRecord, nextRole: UserRole) => {
    if (target.role === nextRole) return;
    setBanner(null);
    setBusyUserId(target.id);
    try {
      const updated = await api.updateUserRole(target.id, nextRole);
      setUsers((prev) => prev.map((u) => (u.id === target.id ? updated : u)));
      setOfflineMode(false);
      setBanner({
        type: 'success',
        text: `Updated ${target.fullName}'s role to ${ROLE_LABELS[nextRole]}.`,
      });
    } catch {
      const next = users.map((u) => (u.id === target.id ? { ...u, role: nextRole } : u));
      setUsers(next);
      persistLocalUsers(next);
      setOfflineMode(true);
      setBanner({
        type: 'success',
        text: `Updated ${target.fullName}'s role to ${ROLE_LABELS[nextRole]} (offline mode).`,
      });
    } finally {
      setBusyUserId(null);
    }
  };

  const handleToggleStatus = async (target: AppUserRecord) => {
    const nextActive = !target.active;
    setBanner(null);
    setBusyUserId(target.id);
    try {
      const updated = await api.updateUserStatus(target.id, nextActive);
      setUsers((prev) => prev.map((u) => (u.id === target.id ? updated : u)));
      setOfflineMode(false);
      setBanner({
        type: 'success',
        text: `${target.fullName} is now ${nextActive ? 'Active' : 'Disabled'}.`,
      });
    } catch {
      const next = users.map((u) => (u.id === target.id ? { ...u, active: nextActive } : u));
      setUsers(next);
      persistLocalUsers(next);
      setOfflineMode(true);
      setBanner({
        type: 'success',
        text: `${target.fullName} marked ${nextActive ? 'Active' : 'Disabled'} (offline mode).`,
      });
    } finally {
      setBusyUserId(null);
    }
  };

  const filteredUsers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return users.filter((u) => {
      if (roleFilter !== 'ALL' && u.role !== roleFilter) return false;
      if (!q) return true;
      return (
        u.fullName.toLowerCase().includes(q) ||
        u.email.toLowerCase().includes(q) ||
        (u.department ?? '').toLowerCase().includes(q) ||
        ROLE_LABELS[u.role].toLowerCase().includes(q)
      );
    });
  }, [roleFilter, searchQuery, users]);

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 rounded-xl p-5 shadow-sm">
        <div>
          <div className="flex items-center gap-2">
            <Users className="w-5 h-5 text-[#4eb849]" aria-hidden="true" />
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">
              Users & Role-Based Access Control
            </h2>
            <span className="px-2 py-0.5 rounded-full text-[11px] font-semibold bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] dark:bg-emerald-950/60 dark:text-[#72c052] dark:border-emerald-800">
              {users.length} Users
            </span>
          </div>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Manage tenant operators, role assignments, account status, and RBAC module permissions for{' '}
            <strong className="font-mono">{activeOrgId}</strong>.
          </p>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          {offlineMode && (
            <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-amber-50 text-amber-800 border border-amber-200 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-800">
              <WifiOff className="w-3.5 h-3.5" aria-hidden="true" />
              Offline Demo Directory
            </span>
          )}
          <button
            type="button"
            onClick={() => void loadUsers()}
            disabled={loading}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors cursor-pointer"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} aria-hidden="true" />
            Refresh
          </button>
        </div>
      </div>

      {banner && (
        <div
          role={banner.type === 'error' ? 'alert' : 'status'}
          className={`flex items-center gap-2 p-3.5 rounded-xl border text-xs ${
            banner.type === 'error'
              ? 'bg-red-50 border-red-200 text-red-700 dark:bg-red-950/40 dark:border-red-800 dark:text-red-300'
              : 'bg-[#eaf7eb] border-[#cdeccf] text-slate-800 dark:bg-emerald-950/50 dark:border-emerald-800 dark:text-emerald-100'
          }`}
        >
          {banner.type === 'error' ? (
            <AlertTriangle className="w-4 h-4 shrink-0" aria-hidden="true" />
          ) : (
            <CheckCircle2 className="w-4 h-4 text-[#4eb849] shrink-0" aria-hidden="true" />
          )}
          <span>{banner.text}</span>
        </div>
      )}

      {/* User Directory + Invite User Form */}
      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        {/* Searchable Directory Table */}
        <section
          aria-label="User Directory"
          className="xl:col-span-2 bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 rounded-xl p-5 shadow-sm space-y-4"
        >
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="relative flex-1">
              <Search
                className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                aria-hidden="true"
              />
              <input
                type="search"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search by name, email, department, or role..."
                aria-label="Search user directory"
                className="w-full pl-9 pr-3 py-2 text-xs rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
              />
            </div>

            <select
              value={roleFilter}
              onChange={(e) => setRoleFilter(e.target.value)}
              aria-label="Filter by role"
              className="px-3 py-2 text-xs rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900"
            >
              <option value="ALL">All Roles</option>
              {ROLE_ORDER.map((r) => (
                <option key={r} value={r}>
                  {ROLE_LABELS[r]}
                </option>
              ))}
            </select>
          </div>

          <div className="overflow-x-auto border border-slate-200 dark:border-slate-700 rounded-xl">
            <table className="w-full text-xs text-left">
              <thead className="bg-slate-50 dark:bg-slate-800/80 text-slate-600 dark:text-slate-300 uppercase border-b border-slate-200 dark:border-slate-700">
                <tr>
                  <th className="py-2.5 px-3">User</th>
                  <th className="py-2.5 px-3">Department</th>
                  <th className="py-2.5 px-3">Role</th>
                  <th className="py-2.5 px-3">MFA</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">Last Login</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {filteredUsers.map((u) => {
                  const isSelf = currentUser?.email.toLowerCase() === u.email.toLowerCase();
                  const busy = busyUserId === u.id;
                  return (
                    <tr
                      key={u.id}
                      className="hover:bg-slate-50/70 dark:hover:bg-slate-800/40 transition-colors"
                    >
                      <td className="py-2.5 px-3">
                        <div className="flex items-center gap-2.5">
                          <div className="w-8 h-8 rounded-full bg-[#4eb849] text-white font-bold text-[11px] flex items-center justify-center shrink-0">
                            {u.initials || computeInitials(u.fullName)}
                          </div>
                          <div className="min-w-0">
                            <div className="font-bold text-slate-900 dark:text-white flex items-center gap-1.5">
                              <span className="truncate">{u.fullName}</span>
                              {isSelf && (
                                <span className="px-1.5 py-0.5 rounded text-[9px] font-bold bg-[#eaf7eb] text-[#3da639] dark:bg-emerald-950/60 dark:text-[#72c052]">
                                  You
                                </span>
                              )}
                            </div>
                            <div className="text-[11px] text-slate-500 dark:text-slate-400 truncate">
                              {u.email}
                            </div>
                          </div>
                        </div>
                      </td>

                      <td className="py-2.5 px-3 text-slate-600 dark:text-slate-300">
                        <div>{u.department || '—'}</div>
                        {u.phoneNo && (
                          <div className="text-[10px] text-slate-400">{u.phoneNo}</div>
                        )}
                      </td>

                      <td className="py-2.5 px-3">
                        <select
                          aria-label={`Role for ${u.fullName}`}
                          value={u.role}
                          disabled={!isAdmin || busy || isSelf}
                          onChange={(e) => void handleRoleChange(u, e.target.value as UserRole)}
                          className="px-2 py-1 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-900 text-[11px] font-semibold disabled:opacity-65"
                        >
                          {ROLE_ORDER.map((r) => (
                            <option key={r} value={r}>
                              {ROLE_LABELS[r]}
                            </option>
                          ))}
                        </select>
                      </td>

                      <td className="py-2.5 px-3">
                        <span
                          className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            u.mfaEnabled
                              ? 'bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] dark:bg-emerald-950/60 dark:text-[#72c052] dark:border-emerald-800'
                              : 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-400'
                          }`}
                        >
                          <KeyRound className="w-3 h-3" aria-hidden="true" />
                          {u.mfaEnabled ? 'MFA On' : 'Optional'}
                        </span>
                      </td>

                      <td className="py-2.5 px-3">
                        <button
                          type="button"
                          disabled={!isAdmin || busy || isSelf}
                          onClick={() => void handleToggleStatus(u)}
                          title={
                            isSelf
                              ? 'Cannot disable your own active account'
                              : 'Toggle user active status'
                          }
                          className={`px-2.5 py-1 rounded-full text-[10px] font-bold transition-colors ${
                            u.active
                              ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300'
                              : 'bg-red-100 text-red-700 dark:bg-red-950/60 dark:text-red-300'
                          } ${!isAdmin || isSelf ? 'opacity-70 cursor-not-allowed' : 'cursor-pointer hover:opacity-85'}`}
                        >
                          {u.active ? 'Active' : 'Disabled'}
                        </button>
                      </td>

                      <td className="py-2.5 px-3 text-[11px] text-slate-500 dark:text-slate-400 whitespace-nowrap">
                        {u.lastLoginAt
                          ? new Date(u.lastLoginAt).toLocaleString()
                          : 'Never signed in'}
                      </td>
                    </tr>
                  );
                })}
                {filteredUsers.length === 0 && (
                  <tr>
                    <td
                      colSpan={6}
                      className="py-8 text-center text-xs text-slate-500 dark:text-slate-400"
                    >
                      No users match the current search or role filter.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>

        {/* Invite / Create User Form */}
        <form
          onSubmit={handleCreateUser}
          className="bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 rounded-xl p-5 shadow-sm space-y-3.5 h-fit text-xs"
        >
          <div className="flex items-center gap-2 pb-2 border-b border-slate-100 dark:border-slate-800">
            <UserPlus className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
            <h3 className="text-sm font-bold text-slate-800 dark:text-white">
              Invite / Provision User
            </h3>
          </div>

          <div>
            <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
              Full Name *
            </label>
            <input
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              placeholder="e.g. Neo Kgosi"
              className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900"
            />
          </div>

          <div>
            <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
              Corporate Email *
            </label>
            <input
              required
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="neo.kgosi@stanbic.co.bw"
              className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900"
            />
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Department
              </label>
              <input
                value={department}
                onChange={(e) => setDepartment(e.target.value)}
                placeholder="Security Ops"
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900"
              />
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Phone No
              </label>
              <input
                value={phoneNo}
                onChange={(e) => setPhoneNo(e.target.value)}
                placeholder="+267 361 ..."
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900"
              />
            </div>
          </div>

          <div>
            <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
              Assigned Role *
            </label>
            <select
              value={role}
              onChange={(e) => setRole(e.target.value as UserRole)}
              className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900"
            >
              {ROLE_ORDER.map((r) => (
                <option key={r} value={r}>
                  {ROLE_LABELS[r]}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
              Temporary Password *
            </label>
            <div className="relative">
              <input
                required
                type={showPassword ? 'text' : 'password'}
                value={tempPassword}
                onChange={(e) => setTempPassword(e.target.value)}
                className="w-full pl-3 pr-9 py-2 rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900"
              />
              <button
                type="button"
                onClick={() => setShowPassword((prev) => !prev)}
                aria-label={showPassword ? 'Hide password' : 'Show password'}
                className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-[#4eb849] cursor-pointer"
              >
                {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>
          </div>

          <button
            type="submit"
            disabled={creating || !isAdmin}
            className="w-full py-2.5 px-3 rounded-lg bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-white font-semibold transition-colors cursor-pointer"
          >
            {creating ? 'Provisioning User...' : 'Create User Account'}
          </button>
        </form>
      </div>

      {/* Roles & RBAC Permissions Summary Panel */}
      <section
        aria-label="Roles and RBAC Permissions Summary"
        className="bg-white dark:bg-[#111827] border border-slate-200 dark:border-slate-800 rounded-xl p-5 shadow-sm space-y-4"
      >
        <div className="flex items-center justify-between gap-2">
          <h3 className="text-base font-bold text-slate-800 dark:text-white flex items-center gap-2">
            <Shield className="w-5 h-5 text-[#4eb849]" aria-hidden="true" />
            Roles & Route Permissions Summary
          </h3>
          <span className="text-xs text-slate-500 dark:text-slate-400">
            Enforced by Spring Security & RouteGuard
          </span>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {ROLE_ORDER.map((r) => {
            const pages = ROLE_PERMISSIONS[r];
            const isMine = currentUser?.role === r;
            return (
              <div
                key={r}
                className={`p-4 rounded-xl border space-y-2.5 ${
                  isMine
                    ? 'bg-[#eaf7eb]/60 border-[#4eb849] dark:bg-emerald-950/35 dark:border-[#72c052]'
                    : 'bg-slate-50/70 border-slate-200 dark:bg-slate-800/40 dark:border-slate-700'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <UserCheck className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
                    <span className="text-sm font-bold text-slate-900 dark:text-white">
                      {ROLE_LABELS[r]}
                    </span>
                  </div>
                  <span className="px-2 py-0.5 rounded-full text-[10px] font-mono font-bold bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-200">
                    {pages.length} / 16 routes
                  </span>
                </div>

                <div className="flex flex-wrap gap-1.5">
                  {pages.map((pid) => (
                    <span
                      key={pid}
                      className="px-2 py-0.5 rounded-md text-[10px] font-medium bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-700 text-slate-700 dark:text-slate-300"
                    >
                      {findPageLabel(pid)}
                    </span>
                  ))}
                </div>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
};
