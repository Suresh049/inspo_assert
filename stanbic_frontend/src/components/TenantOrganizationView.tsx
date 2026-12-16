import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  Building2,
  CheckCircle2,
  Globe,
  Layers,
  Plus,
  RefreshCw,
  Save,
  Sliders,
  Sparkles,
  WifiOff,
} from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../auth/AuthContext';
import { SUBSCRIPTION_PLANS } from '../auth/authService';
import type { SubscriptionPlanId } from '../auth/authTypes';
import type { OrganizationFeatureConfig, TenantOrganization } from '../types';

export interface TenantOrganizationViewProps {
  onTenantChanged?: () => void;
}

interface CanonicalFeature {
  code: string;
  label: string;
  description: string;
  defaultEnabled: boolean;
}

const CANONICAL_FEATURES: CanonicalFeature[] = [
  {
    code: 'LIVE_MONITORING',
    label: 'Live Location Monitoring (EOI)',
    description: 'Real-time WebSocket asset movement feed, zone occupancy, and dwell telemetry.',
    defaultEnabled: true,
  },
  {
    code: 'RFID_BLE_TAGGING',
    label: 'RFID EPC & BLE Beacon Tagging',
    description: 'Bind UHF RFID EPC and BLE MAC tags to fixed assets and branch gateways.',
    defaultEnabled: true,
  },
  {
    code: 'BARCODE_GENERATOR',
    label: 'Barcode & QR Tag Generator',
    description: 'Generate printable Code-128 and QR asset labels for onboarding and audits.',
    defaultEnabled: true,
  },
  {
    code: 'RECONCILIATION',
    label: 'Register Reconciliation',
    description: 'Automated comparison of physical RFID scans against the fixed asset ledger.',
    defaultEnabled: true,
  },
  {
    code: 'LIFECYCLE_OPS',
    label: 'Lifecycle & Operations Modules',
    description: 'Custody transfers, scheduled inspections, maintenance tickets, contracts, and disposal.',
    defaultEnabled: true,
  },
  {
    code: 'AUDIT_GOVERNANCE',
    label: 'Audit Trail & Governance Reports',
    description: 'Immutable actor-attributed audit events and executive compliance exports.',
    defaultEnabled: true,
  },
  {
    code: 'PREMISES_GATE_GUARD',
    label: 'Premises Exit Gate Guard',
    description: 'High-priority exit portal alerts and movement-approval checks at branch exits.',
    defaultEnabled: true,
  },
  {
    code: 'MFA_ENFORCEMENT',
    label: 'Mandatory 2FA / OTP Policy',
    description: 'Require 6-digit OTP verification during corporate sign-in across tenant users.',
    defaultEnabled: false,
  },
];

const INDUSTRY_OPTIONS = [
  'Banking & Financial Services',
  'Insurance & Asset Management',
  'Government Administration',
  'Information Technology / IT',
  'Healthcare & Medical',
  'Logistics & Warehousing',
  'Utilities & Energy',
  'Education',
  'Other Industry',
];

const EMPLOYEE_RANGES = ['1-50', '51-200', '201-500', '500+', '1000+'];
const CURRENCIES = ['BWP', 'ZAR', 'USD', 'EUR', 'GBP'];
const TIMEZONES = [
  'Africa/Gaborone',
  'Africa/Johannesburg',
  'Africa/Nairobi',
  'UTC',
  'Europe/London',
];
const DATE_FORMATS = ['dd/MM/yyyy HH:mm', 'MM/dd/yyyy HH:mm', 'yyyy-MM-dd HH:mm', 'dd MMM yyyy'];
const PLANS: SubscriptionPlanId[] = ['TRIAL', 'STANDARD', 'ENTERPRISE'];

const LOCAL_ORGS_KEY = 'stanbic_local_orgs_v1';
const LOCAL_FEATURES_KEY = 'stanbic_local_features_v1';

function buildFallbackOrg(orgId: string, orgName: string, plan: SubscriptionPlanId): TenantOrganization {
  return {
    orgId,
    orgName,
    description: 'Live Fixed Asset Monitoring & EOI Security Operations',
    email: 'assetops@stanbic.co.bw',
    phoneNo: '+267 361 8000',
    website: 'https://www.stanbicbank.co.bw',
    industry: 'Banking & Financial Services',
    employeeRange: '500+',
    plan,
    currency: 'BWP',
    dateFormat: 'dd/MM/yyyy HH:mm',
    timezone: 'Africa/Gaborone',
    addressLine: 'Plot 50672, Fairgrounds Office Park',
    city: 'Gaborone',
    country: 'Botswana',
    active: true,
  };
}

function loadLocalOrgs(): TenantOrganization[] {
  try {
    const raw = localStorage.getItem(LOCAL_ORGS_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw) as unknown;
    return Array.isArray(parsed) ? (parsed as TenantOrganization[]) : [];
  } catch {
    return [];
  }
}

function saveLocalOrgs(orgs: TenantOrganization[]): void {
  try {
    localStorage.setItem(LOCAL_ORGS_KEY, JSON.stringify(orgs));
  } catch {
    // ignore storage errors
  }
}

function buildDefaultFeatures(orgId: string): OrganizationFeatureConfig[] {
  return CANONICAL_FEATURES.map((f, index) => ({
    id: index + 1,
    orgId,
    featureCode: f.code,
    enabled: f.defaultEnabled,
    updatedAt: new Date().toISOString(),
  }));
}

export const TenantOrganizationView: React.FC<TenantOrganizationViewProps> = ({
  onTenantChanged,
}) => {
  const { user, session, switchTenant, updatePlan, refreshUser } = useAuth();
  const isAdmin = user?.role === 'SYSTEM_ADMIN';
  const activeOrgId = user?.orgId ?? 'ORG-STANBIC-BW';

  const [orgForm, setOrgForm] = useState<TenantOrganization>(() =>
    session?.tenant ?? buildFallbackOrg(activeOrgId, user?.orgName ?? 'Stanbic Bank Botswana', user?.planId ?? 'ENTERPRISE'),
  );
  const [organizations, setOrganizations] = useState<TenantOrganization[]>([]);
  const [features, setFeatures] = useState<OrganizationFeatureConfig[]>(() =>
    buildDefaultFeatures(activeOrgId),
  );

  const [loading, setLoading] = useState(true);
  const [offlineMode, setOfflineMode] = useState(false);
  const [savingOrg, setSavingOrg] = useState(false);
  const [switchingOrgId, setSwitchingOrgId] = useState<string | null>(null);
  const [togglingCode, setTogglingCode] = useState<string | null>(null);

  const [showCreateForm, setShowCreateForm] = useState(false);
  const [newOrgName, setNewOrgName] = useState('');
  const [newOrgEmail, setNewOrgEmail] = useState('');
  const [newOrgPlan, setNewOrgPlan] = useState<SubscriptionPlanId>('TRIAL');
  const [newOrgCity, setNewOrgCity] = useState('Gaborone');
  const [newOrgCountry, setNewOrgCountry] = useState('Botswana');
  const [creatingOrg, setCreatingOrg] = useState(false);

  const [banner, setBanner] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const mergeFeatureConfigs = useCallback(
    (orgId: string, incoming: OrganizationFeatureConfig[]): OrganizationFeatureConfig[] => {
      const byCode = new Map(incoming.map((item) => [item.featureCode, item]));
      const canonicalMerged = CANONICAL_FEATURES.map((canonical, idx) => {
        const existing = byCode.get(canonical.code);
        if (existing) return existing;
        return {
          id: idx + 1,
          orgId,
          featureCode: canonical.code,
          enabled: canonical.defaultEnabled,
        };
      });
      const canonicalSet = new Set(CANONICAL_FEATURES.map((c) => c.code));
      const extras = incoming.filter((item) => !canonicalSet.has(item.featureCode));
      return [...canonicalMerged, ...extras];
    },
    [],
  );

  const loadData = useCallback(async () => {
    setLoading(true);
    let backendOffline = false;

    try {
      const org = await api.getTenantOrganization();
      setOrgForm(org);
    } catch {
      backendOffline = true;
      const localList = loadLocalOrgs();
      const localMatch = localList.find((o) => o.orgId === activeOrgId);
      setOrgForm(
        localMatch ??
          session?.tenant ??
          buildFallbackOrg(activeOrgId, user?.orgName ?? 'Stanbic Bank Botswana', user?.planId ?? 'ENTERPRISE'),
      );
    }

    try {
      const featList = await api.getTenantFeatures();
      setFeatures(mergeFeatureConfigs(activeOrgId, featList));
    } catch {
      backendOffline = true;
      try {
        const rawLocal = localStorage.getItem(`${LOCAL_FEATURES_KEY}_${activeOrgId}`);
        if (rawLocal) {
          const parsed = JSON.parse(rawLocal) as OrganizationFeatureConfig[];
          setFeatures(mergeFeatureConfigs(activeOrgId, parsed));
        } else {
          setFeatures(mergeFeatureConfigs(activeOrgId, session?.features ?? []));
        }
      } catch {
        setFeatures(buildDefaultFeatures(activeOrgId));
      }
    }

    if (isAdmin) {
      try {
        const orgList = await api.listOrganizations();
        setOrganizations(orgList);
      } catch {
        backendOffline = true;
        const defaults = [
          buildFallbackOrg('ORG-STANBIC-BW', 'Stanbic Bank Botswana', 'ENTERPRISE'),
          buildFallbackOrg('ORG-STANBIC-FG', 'Fairgrounds Branch Pilot', 'STANDARD'),
        ];
        const extras = loadLocalOrgs().filter(
          (o) => !defaults.some((d) => d.orgId === o.orgId),
        );
        setOrganizations([...defaults, ...extras]);
      }
    }

    setOfflineMode(backendOffline);
    setLoading(false);
  }, [activeOrgId, isAdmin, mergeFeatureConfigs, session?.features, session?.tenant, user?.orgName, user?.planId]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  const handleSaveOrganization = async (e: React.FormEvent) => {
    e.preventDefault();
    setBanner(null);
    if (!orgForm.orgName.trim()) {
      setBanner({ type: 'error', text: 'Organization name is required.' });
      return;
    }

    setSavingOrg(true);
    try {
      const updated = await api.updateTenantOrganization(orgForm);
      setOrgForm(updated);
      setOfflineMode(false);
      if (updated.plan && updated.plan !== user?.planId) {
        updatePlan(updated.plan);
      }
      await refreshUser();
      setBanner({
        type: 'success',
        text: `Organization profile for ${updated.orgName} saved to backend.`,
      });
      if (isAdmin) {
        setOrganizations((prev) =>
          prev.map((o) => (o.orgId === updated.orgId ? updated : o)),
        );
      }
    } catch {
      setOfflineMode(true);
      const localList = loadLocalOrgs();
      const idx = localList.findIndex((o) => o.orgId === orgForm.orgId);
      const updatedLocal = { ...orgForm };
      if (idx >= 0) {
        localList[idx] = updatedLocal;
      } else {
        localList.push(updatedLocal);
      }
      saveLocalOrgs(localList);
      if (orgForm.plan && orgForm.plan !== user?.planId) {
        updatePlan(orgForm.plan);
      }
      setBanner({
        type: 'success',
        text: `Saved ${orgForm.orgName} locally (backend unreachable — offline demo mode).`,
      });
    } finally {
      setSavingOrg(false);
    }
  };

  const handleSwitchTenant = async (targetOrgId: string) => {
    if (targetOrgId === activeOrgId) return;
    setBanner(null);
    setSwitchingOrgId(targetOrgId);
    try {
      const res = await switchTenant(targetOrgId);
      if (!res.ok) {
        setBanner({ type: 'error', text: res.error ?? 'Could not switch tenant.' });
        return;
      }
      setBanner({
        type: 'success',
        text: `Active tenant switched to ${targetOrgId}.`,
      });
      onTenantChanged?.();
    } finally {
      setSwitchingOrgId(null);
    }
  };

  const handleCreateTenant = async (e: React.FormEvent) => {
    e.preventDefault();
    setBanner(null);
    if (newOrgName.trim().length < 2) {
      setBanner({ type: 'error', text: 'New organization name must be at least 2 characters.' });
      return;
    }

    setCreatingOrg(true);
    const payload: Partial<TenantOrganization> = {
      orgName: newOrgName.trim(),
      email: newOrgEmail.trim() || undefined,
      plan: newOrgPlan,
      city: newOrgCity.trim() || 'Gaborone',
      country: newOrgCountry.trim() || 'Botswana',
      currency: 'BWP',
      timezone: 'Africa/Gaborone',
      dateFormat: 'dd/MM/yyyy HH:mm',
      active: true,
    };

    try {
      const created = await api.createOrganization(payload);
      setOrganizations((prev) => [...prev, created]);
      setOfflineMode(false);
      setBanner({
        type: 'success',
        text: `Created tenant ${created.orgName} (${created.orgId}).`,
      });
      setNewOrgName('');
      setNewOrgEmail('');
      setShowCreateForm(false);
    } catch {
      const slug = newOrgName
        .trim()
        .toUpperCase()
        .replace(/[^A-Z0-9]+/g, '-')
        .replace(/^-|-$/g, '')
        .slice(0, 14);
      const localOrg = buildFallbackOrg(
        `ORG-${slug || Date.now().toString().slice(-4)}`,
        newOrgName.trim(),
        newOrgPlan,
      );
      localOrg.email = newOrgEmail.trim() || localOrg.email;
      localOrg.city = newOrgCity.trim() || 'Gaborone';
      localOrg.country = newOrgCountry.trim() || 'Botswana';

      const existing = loadLocalOrgs();
      saveLocalOrgs([...existing, localOrg]);
      setOrganizations((prev) => [...prev, localOrg]);
      setOfflineMode(true);
      setBanner({
        type: 'success',
        text: `Created local tenant ${localOrg.orgName} (${localOrg.orgId}) in offline mode.`,
      });
      setNewOrgName('');
      setNewOrgEmail('');
      setShowCreateForm(false);
    } finally {
      setCreatingOrg(false);
    }
  };

  const handleToggleFeature = async (featureCode: string, currentEnabled: boolean) => {
    const nextEnabled = !currentEnabled;
    setTogglingCode(featureCode);
    setBanner(null);

    try {
      const updated = await api.toggleTenantFeature(featureCode, nextEnabled);
      setFeatures((prev) =>
        prev.map((item) => (item.featureCode === featureCode ? updated : item)),
      );
      setOfflineMode(false);
    } catch {
      setOfflineMode(true);
      setFeatures((prev) => {
        const nextList = prev.map((item) =>
          item.featureCode === featureCode
            ? { ...item, enabled: nextEnabled, updatedAt: new Date().toISOString() }
            : item,
        );
        try {
          localStorage.setItem(`${LOCAL_FEATURES_KEY}_${activeOrgId}`, JSON.stringify(nextList));
        } catch {
          // ignore
        }
        return nextList;
      });
    } finally {
      setTogglingCode(null);
    }
  };

  const featureLookup = useMemo(
    () => new Map(CANONICAL_FEATURES.map((f) => [f.code, f])),
    [],
  );

  return (
    <div className="space-y-6">
      {/* Header & Offline Status */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm">
        <div>
          <div className="flex items-center gap-2">
            <Building2 className="w-5 h-5 text-[#4eb849]" aria-hidden="true" />
            <h2 className="text-lg font-bold text-slate-900 dark:text-slate-900">
              Tenant & Organization Administration
            </h2>
            <span className="px-2 py-0.5 rounded-full text-[11px] font-mono font-bold bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] dark:bg-emerald-950/60 dark:text-[#72c052] dark:border-emerald-800">
              {activeOrgId}
            </span>
          </div>
          <p className="text-xs text-slate-500 dark:text-slate-500 mt-1">
            Configure organization details, multi-tenant switching, subscription tier, and module feature flags.
          </p>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          {offlineMode && (
            <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-amber-50 text-amber-800 border border-amber-200 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-800">
              <WifiOff className="w-3.5 h-3.5" aria-hidden="true" />
              Offline Demo Fallback
            </span>
          )}
          <button
            type="button"
            onClick={() => void loadData()}
            disabled={loading}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-200 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-50 transition-colors cursor-pointer"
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

      {/* Multi-Tenant Switcher & Create Tenant (SYSTEM_ADMIN) */}
      {isAdmin && (
        <section
          aria-label="Multi-Tenant Switcher"
          className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-4"
        >
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h3 className="text-sm font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
                <Layers className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
                Multi-Tenant Switcher & Provisioning
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-500">
                Switch active organization context (`X-Tenant-Id`) or provision a new isolated branch/client tenant.
              </p>
            </div>
            <button
              type="button"
              onClick={() => setShowCreateForm((prev) => !prev)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-[#4eb849] hover:bg-[#3da639] text-slate-900 transition-colors cursor-pointer"
            >
              <Plus className="w-3.5 h-3.5" aria-hidden="true" />
              {showCreateForm ? 'Close Form' : 'New Tenant Organization'}
            </button>
          </div>

          {showCreateForm && (
            <form
              onSubmit={handleCreateTenant}
              className="p-4 rounded-xl bg-slate-50 dark:bg-slate-50 border border-slate-200 dark:border-slate-200 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3 text-xs"
            >
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                  Organization Name *
                </label>
                <input
                  required
                  value={newOrgName}
                  onChange={(e) => setNewOrgName(e.target.value)}
                  placeholder="Maun Branch Pilot"
                  className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-white"
                />
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                  Contact Email
                </label>
                <input
                  type="email"
                  value={newOrgEmail}
                  onChange={(e) => setNewOrgEmail(e.target.value)}
                  placeholder="maun@stanbic.co.bw"
                  className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-white"
                />
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                  Plan Tier
                </label>
                <select
                  value={newOrgPlan}
                  onChange={(e) => setNewOrgPlan(e.target.value as SubscriptionPlanId)}
                  className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-white"
                >
                  {PLANS.map((p) => (
                    <option key={p} value={p}>
                      {SUBSCRIPTION_PLANS[p].name}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                  City / Country
                </label>
                <div className="grid grid-cols-2 gap-1.5">
                  <input
                    value={newOrgCity}
                    onChange={(e) => setNewOrgCity(e.target.value)}
                    placeholder="City"
                    className="w-full px-2.5 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-white"
                  />
                  <input
                    value={newOrgCountry}
                    onChange={(e) => setNewOrgCountry(e.target.value)}
                    placeholder="Country"
                    className="w-full px-2.5 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-white"
                  />
                </div>
              </div>
              <div className="flex items-end">
                <button
                  type="submit"
                  disabled={creatingOrg}
                  className="w-full py-2 px-3 rounded-lg bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-slate-900 font-semibold cursor-pointer"
                >
                  {creatingOrg ? 'Provisioning...' : 'Provision Tenant'}
                </button>
              </div>
            </form>
          )}

          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-3">
            {organizations.map((org) => {
              const isActive = org.orgId === activeOrgId;
              const isSwitching = switchingOrgId === org.orgId;
              return (
                <div
                  key={org.orgId}
                  className={`p-3.5 rounded-xl border flex flex-col justify-between gap-3 transition-all ${
                    isActive
                      ? 'bg-[#eaf7eb]/70 border-[#4eb849] ring-1 ring-[#4eb849] dark:bg-emerald-950/40 dark:border-[#72c052]'
                      : 'bg-slate-50/70 border-slate-200 dark:bg-slate-50 dark:border-slate-200'
                  }`}
                >
                  <div className="space-y-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-slate-900 dark:text-slate-900 truncate">
                        {org.orgName}
                      </span>
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] dark:bg-emerald-950/60 dark:text-[#72c052] dark:border-emerald-800 shrink-0">
                        {org.plan}
                      </span>
                    </div>
                    <div className="text-[11px] font-mono text-slate-500 dark:text-slate-500">
                      {org.orgId}
                    </div>
                    <div className="text-[11px] text-slate-600 dark:text-slate-600 truncate">
                      {[org.city, org.country].filter(Boolean).join(', ') || 'Gaborone, Botswana'}
                    </div>
                  </div>

                  <button
                    type="button"
                    disabled={isActive || isSwitching}
                    onClick={() => void handleSwitchTenant(org.orgId)}
                    className={`w-full py-1.5 px-3 rounded-lg text-xs font-semibold transition-colors ${
                      isActive
                        ? 'bg-[#4eb849] text-slate-900 cursor-default'
                        : 'bg-white dark:bg-white border border-slate-300 dark:border-slate-600 text-slate-700 dark:text-slate-200 hover:border-[#4eb849] hover:text-[#3da639] cursor-pointer'
                    }`}
                  >
                    {isActive
                      ? 'Active Workspace'
                      : isSwitching
                        ? 'Switching...'
                        : 'Switch to Tenant'}
                  </button>
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Main Grid: Organization Profile + Feature Configuration */}
      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        {/* Organization Profile Form */}
        <form
          onSubmit={handleSaveOrganization}
          className="xl:col-span-2 bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-4"
        >
          <div className="flex items-center justify-between gap-2 pb-3 border-b border-slate-100 dark:border-slate-200">
            <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
              <Globe className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
              Organization Details & Regional Settings
            </h3>
            <span className="text-[11px] text-slate-500 dark:text-slate-500">
              {orgForm.active ? 'Status: Active' : 'Status: Inactive'}
            </span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 text-xs">
            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Organization Name *
              </label>
              <input
                required
                value={orgForm.orgName}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, orgName: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Subscription Plan
              </label>
              <select
                value={orgForm.plan}
                onChange={(e) =>
                  setOrgForm((prev) => ({ ...prev, plan: e.target.value as SubscriptionPlanId }))
                }
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                {PLANS.map((p) => (
                  <option key={p} value={p}>
                    {SUBSCRIPTION_PLANS[p].name} ({SUBSCRIPTION_PLANS[p].priceLabel})
                  </option>
                ))}
              </select>
            </div>

            <div className="sm:col-span-2">
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Organization Description
              </label>
              <input
                value={orgForm.description ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, description: e.target.value }))}
                placeholder="Enterprise fixed asset tracking & security operations"
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Operations Email
              </label>
              <input
                type="email"
                value={orgForm.email ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, email: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Contact Phone
              </label>
              <input
                value={orgForm.phoneNo ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, phoneNo: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Website URL
              </label>
              <input
                value={orgForm.website ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, website: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Industry
              </label>
              <select
                value={orgForm.industry ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, industry: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                <option value="">Select Industry</option>
                {INDUSTRY_OPTIONS.map((ind) => (
                  <option key={ind} value={ind}>
                    {ind}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Employees
              </label>
              <select
                value={orgForm.employeeRange ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, employeeRange: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                <option value="">Select Employee Range</option>
                {EMPLOYEE_RANGES.map((rng) => (
                  <option key={rng} value={rng}>
                    {rng}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Reporting Currency
              </label>
              <select
                value={orgForm.currency ?? 'BWP'}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, currency: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                {CURRENCIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Timezone
              </label>
              <select
                value={orgForm.timezone ?? 'Africa/Gaborone'}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, timezone: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                {TIMEZONES.map((tz) => (
                  <option key={tz} value={tz}>
                    {tz}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Date Format
              </label>
              <select
                value={orgForm.dateFormat ?? 'dd/MM/yyyy HH:mm'}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, dateFormat: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              >
                {DATE_FORMATS.map((df) => (
                  <option key={df} value={df}>
                    {df}
                  </option>
                ))}
              </select>
            </div>

            <div className="sm:col-span-2">
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Headquarters Address
              </label>
              <input
                value={orgForm.addressLine ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, addressLine: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                City
              </label>
              <input
                value={orgForm.city ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, city: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>

            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-200 mb-1">
                Country
              </label>
              <input
                value={orgForm.country ?? ''}
                onChange={(e) => setOrgForm((prev) => ({ ...prev, country: e.target.value }))}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-200 bg-white dark:bg-white"
              />
            </div>
          </div>

          <div className="pt-2 flex items-center justify-end">
            <button
              type="submit"
              disabled={savingOrg}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-slate-900 text-xs font-semibold transition-colors cursor-pointer"
            >
              <Save className="w-3.5 h-3.5" aria-hidden="true" />
              {savingOrg ? 'Saving Organization...' : 'Save Organization Profile'}
            </button>
          </div>
        </form>

        {/* Per-Tenant Feature Config Toggles */}
        <section
          aria-label="Tenant Feature Configuration"
          className="bg-white dark:bg-white border border-slate-200 dark:border-slate-200 rounded-xl p-5 shadow-sm space-y-4 h-fit"
        >
          <div>
            <h3 className="text-base font-bold text-slate-800 dark:text-slate-900 flex items-center gap-2">
              <Sliders className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
              Feature Configuration
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-500 mt-0.5">
              Enable or disable capabilities for <strong className="font-mono">{activeOrgId}</strong>.
            </p>
          </div>

          <div className="space-y-2.5">
            {features.map((feat) => {
              const meta = featureLookup.get(feat.featureCode);
              const busy = togglingCode === feat.featureCode;
              return (
                <div
                  key={feat.featureCode}
                  className="flex items-start justify-between gap-3 p-3 rounded-xl border border-slate-200 dark:border-slate-200 bg-slate-50/60 dark:bg-slate-50"
                >
                  <div className="space-y-0.5 min-w-0">
                    <div className="flex items-center gap-1.5">
                      <Sparkles className="w-3.5 h-3.5 text-[#4eb849] shrink-0" aria-hidden="true" />
                      <span className="text-xs font-bold text-slate-800 dark:text-slate-900 truncate">
                        {meta?.label ?? feat.featureCode}
                      </span>
                    </div>
                    <p className="text-[11px] text-slate-500 dark:text-slate-500 leading-snug">
                      {meta?.description ?? feat.featureCode}
                    </p>
                  </div>

                  <button
                    type="button"
                    role="switch"
                    aria-checked={feat.enabled}
                    aria-label={`Toggle ${meta?.label ?? feat.featureCode}`}
                    disabled={busy || !isAdmin}
                    onClick={() => void handleToggleFeature(feat.featureCode, feat.enabled)}
                    title={isAdmin ? 'Toggle feature' : 'System Admin required to modify features'}
                    className={`relative inline-flex h-5 w-9 shrink-0 items-center rounded-full transition-colors mt-0.5 ${
                      feat.enabled ? 'bg-[#4eb849]' : 'bg-slate-300 dark:bg-slate-700'
                    } ${!isAdmin ? 'opacity-60 cursor-not-allowed' : 'cursor-pointer'}`}
                  >
                    <span
                      className={`inline-block h-3.5 w-3.5 transform rounded-full bg-white shadow-sm transition-transform ${
                        feat.enabled ? 'translate-x-4.5' : 'translate-x-1'
                      }`}
                    />
                  </button>
                </div>
              );
            })}
          </div>
        </section>
      </div>
    </div>
  );
};
