import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import {
  AlignLeft,
  Bell,
  Building,
  ChevronDown,
  Lock,
  LogOut,
  Monitor,
  Moon,
  QrCode,
  Radio,
  Shield,
  ShieldCheck,
  Sun,
  UserCog,
  Users,
} from 'lucide-react';
import { api } from './api';
import { useAuth } from './auth/AuthContext';
import { RouteGuard } from './auth/RouteGuard';
import { getLandingPageForRole } from './auth/authService';
import {
  PageId,
  findPageLabel,
  getHashForPage,
  getPageFromHash,
  loadOpenGroups,
  loadSidebarOpen,
  openOnlyGroupForPage,
  saveOpenGroups,
  saveSidebarOpen,
  toggleSingleOpenGroup,
} from './navigation';
import { ThemeMode, applyTheme, loadTheme, saveTheme } from './theme';
import { Sidebar } from './components/Sidebar';
import { AuthMode, AuthView } from './components/AuthView';
import { SecurityAndPlansView } from './components/SecurityAndPlansView';
import { TenantOrganizationView } from './components/TenantOrganizationView';
import { UsersRolesView } from './components/UsersRolesView';
import { ProfileSettingsView } from './components/ProfileSettingsView';
import {
  AlertRule,
  AssetAlert,
  AuditTrailEvent,
  AuctionRecord,
  BidderRecord,
  DashboardSummary,
  FixedAsset,
  InsurancePolicyRecord,
  LiveEventMessage,
  LocationZone,
  MovementApproval,
  OperationalRecord,
  ReaderGateway,
  ReconciliationException,
} from './types';
import { LiveDashboard } from './components/LiveDashboard';
import { AssetsAndReadersView } from './components/AssetsAndReadersView';
import { AlertsAndReconciliationView } from './components/AlertsAndReconciliationView';
import { AuditAndReportsView } from './components/AuditAndReportsView';
import { BarcodeGeneratorView } from './components/BarcodeGeneratorView';
import { OperationsModulesView } from './components/OperationsModulesView';
import { BiddersView } from './components/BiddersView';
import { AuctionsView } from './components/AuctionsView';
import { InsuranceView } from './components/InsuranceView';
import { LocationAndAdminView } from './components/LocationAndAdminView';

function getIsDesktop(): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return true;
  }
  return window.matchMedia('(min-width: 1024px)').matches;
}

function getAuthModeFromHash(hash: string): AuthMode | null {
  const cleaned = hash.trim().replace(/^#/, '').split('?')[0].replace(/\/+$/, '');
  const normalized = cleaned.startsWith('/') ? cleaned : `/${cleaned}`;
  if (normalized === '/login') return 'login';
  if (normalized === '/register') return 'register';
  if (normalized === '/forgot-password') return 'forgot';
  return null;
}

function getHashForAuthMode(mode: AuthMode): string {
  if (mode === 'register') return '#/register';
  if (mode === 'forgot') return '#/forgot-password';
  return '#/login';
}

export default function App() {
  const {
    user,
    isAuthenticated,
    isLocked,
    canAccessPage,
    logout,
    lockSession,
    unlockSession,
  } = useAuth();

  const [page, setPage] = useState<PageId>(() => {
    if (typeof window !== 'undefined') {
      return getPageFromHash(window.location.hash) ?? 'live';
    }
    return 'live';
  });
  const [authMode, setAuthMode] = useState<AuthMode>(() => {
    if (typeof window !== 'undefined') {
      return getAuthModeFromHash(window.location.hash) ?? 'login';
    }
    return 'login';
  });
  const [returnUrl, setReturnUrl] = useState<PageId | null>(() => {
    if (typeof window !== 'undefined') {
      return getPageFromHash(window.location.hash);
    }
    return null;
  });

  const [sidebarOpen, setSidebarOpen] = useState<boolean>(loadSidebarOpen);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [isDesktop, setIsDesktop] = useState<boolean>(getIsDesktop);
  const [openGroups, setOpenGroups] = useState<Record<string, boolean>>(loadOpenGroups);
  const [themeMode, setThemeMode] = useState<ThemeMode>(loadTheme);

  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [assets, setAssets] = useState<FixedAsset[]>([]);
  const [zones, setZones] = useState<LocationZone[]>([]);
  const [readers, setReaders] = useState<ReaderGateway[]>([]);
  const [alerts, setAlerts] = useState<AssetAlert[]>([]);
  const [rules, setRules] = useState<AlertRule[]>([]);
  const [approvals, setApprovals] = useState<MovementApproval[]>([]);
  const [exceptions, setExceptions] = useState<ReconciliationException[]>([]);
  const [auditEvents, setAuditEvents] = useState<AuditTrailEvent[]>([]);
  const [operations, setOperations] = useState<OperationalRecord[]>([]);
  const [bidders, setBidders] = useState<BidderRecord[]>([]);
  const [auctions, setAuctions] = useState<AuctionRecord[]>([]);
  const [insurancePolicies, setInsurancePolicies] = useState<InsurancePolicyRecord[]>([]);
  const [report, setReport] = useState<Record<string, unknown> | null>(null);
  const [liveEvents, setLiveEvents] = useState<LiveEventMessage[]>([]);
  const [wsConnected, setWsConnected] = useState(false);
  const [showNotifMenu, setShowNotifMenu] = useState(false);
  const [showThemeMenu, setShowThemeMenu] = useState(false);
  const [showUserMenu, setShowUserMenu] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!error) return;
    const timer = window.setTimeout(() => setError(null), 5000);
    return () => window.clearTimeout(timer);
  }, [error]);

  const wasAuthenticatedRef = useRef(false);
  const themeMenuRef = useRef<HTMLDivElement | null>(null);
  const notifMenuRef = useRef<HTMLDivElement | null>(null);
  const userMenuRef = useRef<HTMLDivElement | null>(null);

  const navigateToPage = useCallback((nextPage: PageId) => {
    setPage(nextPage);
    if (typeof window !== 'undefined') {
      const targetHash = getHashForPage(nextPage);
      if (window.location.hash !== targetHash) {
        window.location.hash = targetHash;
      }
    }
  }, []);

  const loadAll = useCallback(async () => {
    try {
      const [s, a, z, r, al, rl, ap, ex, au, rep, ops, bd, auc, ins] = await Promise.all([
        api.getSummary(),
        api.getAssets(),
        api.getZones(),
        api.getReaders(),
        api.getAlerts(),
        api.getAlertRules(),
        api.getApprovals(),
        api.getReconciliation(),
        api.getAuditTrail(),
        api.getGovernanceReport(),
        api.getOperations(),
        api.getBidders().catch(() => [] as BidderRecord[]),
        api.getAuctions().catch(() => [] as AuctionRecord[]),
        api.getInsurancePolicies().catch(() => [] as InsurancePolicyRecord[]),
      ]);
      setSummary(s);
      setAssets(a);
      setZones(z);
      setReaders(r);
      setAlerts(al);
      setRules(rl);
      setApprovals(ap);
      setExceptions(ex);
      setAuditEvents(au);
      setReport(rep);
      setOperations(ops);
      setBidders(bd);
      setAuctions(auc);
      setInsurancePolicies(ins);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to connect to backend API (port 8085)');
    }
  }, []);

  useEffect(() => {
    if (!isAuthenticated || isLocked) {
      return;
    }
    loadAll();
  }, [isAuthenticated, isLocked, loadAll, user?.orgId]);

  useEffect(() => {
    if (!isAuthenticated || isLocked) {
      setWsConnected(false);
      return;
    }
    const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const client = new Client({
      brokerURL: `${wsProtocol}//${window.location.host}/ws-asset-monitor-native`,
      reconnectDelay: 5000,
      onConnect: () => {
        setWsConnected(true);
        client.subscribe('/topic/live-events', (msg) => {
          try {
            const parsed: LiveEventMessage = JSON.parse(msg.body);
            setLiveEvents((prev) => [parsed, ...prev].slice(0, 40));
            loadAll();
          } catch {
            // ignore malformed frame
          }
        });
      },
      onDisconnect: () => setWsConnected(false),
      onWebSocketError: () => setWsConnected(false),
    });
    client.activate();
    return () => {
      client.deactivate();
    };
  }, [isAuthenticated, isLocked, loadAll]);

  // Clear cached sensitive operational data when signed out
  useEffect(() => {
    if (!isAuthenticated) {
      setSummary(null);
      setAssets([]);
      setZones([]);
      setReaders([]);
      setAlerts([]);
      setRules([]);
      setApprovals([]);
      setExceptions([]);
      setAuditEvents([]);
      setOperations([]);
      setReport(null);
      setLiveEvents([]);
      setError(null);
      setShowNotifMenu(false);
      setShowThemeMenu(false);
      setShowUserMenu(false);
      setMobileOpen(false);
    }
  }, [isAuthenticated]);

  // Persist and apply theme mode, with system preference listener when themeMode === 'system'
  useEffect(() => {
    saveTheme(themeMode);
    applyTheme(themeMode);
    if (
      themeMode !== 'system' ||
      typeof window === 'undefined' ||
      typeof window.matchMedia !== 'function'
    ) {
      return;
    }
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const handleSystemThemeChange = () => {
      applyTheme('system');
    };
    mq.addEventListener('change', handleSystemThemeChange);
    return () => mq.removeEventListener('change', handleSystemThemeChange);
  }, [themeMode]);

  // Sync hash routing with authentication state and returnUrl
  useEffect(() => {
    if (typeof window === 'undefined') {
      return;
    }

    if (!isAuthenticated) {
      wasAuthenticatedRef.current = false;
      const currentHash = window.location.hash;
      const requestedPage = getPageFromHash(currentHash);
      const requestedAuthMode = getAuthModeFromHash(currentHash);

      if (requestedPage) {
        setReturnUrl(requestedPage);
        setAuthMode('login');
        if (currentHash !== '#/login') {
          window.location.hash = '#/login';
        }
      } else if (requestedAuthMode) {
        setAuthMode(requestedAuthMode);
      } else {
        setAuthMode('login');
        if (currentHash !== '#/login') {
          window.location.hash = '#/login';
        }
      }
      return;
    }

    if (!wasAuthenticatedRef.current) {
      wasAuthenticatedRef.current = true;
      const targetPage =
        returnUrl ??
        getPageFromHash(window.location.hash) ??
        (user ? getLandingPageForRole(user.role) : 'live');
      setReturnUrl(null);
      setPage(targetPage);
      const targetHash = getHashForPage(targetPage);
      if (window.location.hash !== targetHash) {
        window.location.hash = targetHash;
      }
      return;
    }

    const expectedHash = getHashForPage(page);
    if (window.location.hash !== expectedHash) {
      window.location.hash = expectedHash;
    }
  }, [isAuthenticated, page, returnUrl, user]);

  useEffect(() => {
    if (typeof window === 'undefined') {
      return;
    }
    const handleHashChange = () => {
      const nextHash = window.location.hash;
      const hashPage = getPageFromHash(nextHash);
      const hashAuthMode = getAuthModeFromHash(nextHash);

      if (!isAuthenticated) {
        if (hashPage) {
          setReturnUrl(hashPage);
          setAuthMode('login');
          if (nextHash !== '#/login') {
            window.location.hash = '#/login';
          }
        } else if (hashAuthMode) {
          setAuthMode(hashAuthMode);
        } else {
          setAuthMode('login');
          if (nextHash !== '#/login') {
            window.location.hash = '#/login';
          }
        }
        return;
      }

      if (hashPage) {
        setPage(hashPage);
      } else {
        window.location.hash = getHashForPage(page);
      }
    };

    window.addEventListener('hashchange', handleHashChange);
    return () => window.removeEventListener('hashchange', handleHashChange);
  }, [isAuthenticated, page]);

  useEffect(() => {
    saveSidebarOpen(sidebarOpen);
  }, [sidebarOpen]);

  useEffect(() => {
    saveOpenGroups(openGroups);
  }, [openGroups]);

  // Single-accordion: switching page opens ONLY its parent group
  useEffect(() => {
    setOpenGroups(openOnlyGroupForPage(page));
  }, [page]);

  useEffect(() => {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return;
    }
    const mq = window.matchMedia('(min-width: 1024px)');
    const handleChange = (event: MediaQueryListEvent) => {
      setIsDesktop(event.matches);
    };
    setIsDesktop(mq.matches);
    mq.addEventListener('change', handleChange);
    return () => mq.removeEventListener('change', handleChange);
  }, []);

  // Close top navbar menus on outside click or Escape
  useEffect(() => {
    if (!showNotifMenu && !showThemeMenu && !showUserMenu) {
      return;
    }
    const handleMouseDown = (event: MouseEvent) => {
      const target = event.target as Node;
      if (showThemeMenu && themeMenuRef.current && !themeMenuRef.current.contains(target)) {
        setShowThemeMenu(false);
      }
      if (showNotifMenu && notifMenuRef.current && !notifMenuRef.current.contains(target)) {
        setShowNotifMenu(false);
      }
      if (showUserMenu && userMenuRef.current && !userMenuRef.current.contains(target)) {
        setShowUserMenu(false);
      }
    };
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setShowThemeMenu(false);
        setShowNotifMenu(false);
        setShowUserMenu(false);
      }
    };
    document.addEventListener('mousedown', handleMouseDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleMouseDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [showNotifMenu, showThemeMenu, showUserMenu]);

  const handleToggleGroup = useCallback((groupId: string) => {
    setOpenGroups((prev) => toggleSingleOpenGroup(prev, groupId));
  }, []);

  const handleCloseMobile = useCallback(() => {
    setMobileOpen(false);
  }, []);

  const handleToggleSidebar = useCallback(() => {
    if (typeof window !== 'undefined' && window.matchMedia('(min-width: 1024px)').matches) {
      setSidebarOpen((v) => !v);
    } else {
      setMobileOpen((v) => !v);
    }
  }, []);

  const handleRedirectToLogin = useCallback(() => {
    setReturnUrl((prev) => prev ?? page);
    setAuthMode('login');
    if (typeof window !== 'undefined' && window.location.hash !== '#/login') {
      window.location.hash = '#/login';
    }
  }, [page]);

  const handleGoHome = useCallback(() => {
    const landing = user ? getLandingPageForRole(user.role) : 'live';
    navigateToPage(landing);
  }, [navigateToPage, user]);

  const handleSignOut = useCallback(() => {
    setShowUserMenu(false);
    setShowNotifMenu(false);
    setShowThemeMenu(false);
    setReturnUrl(null);
    setAuthMode('login');
    logout();
    if (typeof window !== 'undefined' && window.location.hash !== '#/login') {
      window.location.hash = '#/login';
    }
  }, [logout]);

  if (!isAuthenticated) {
    return (
      <AuthView
        initialMode={authMode}
        onNavigateMode={(mode) => {
          setAuthMode(mode);
          if (typeof window !== 'undefined') {
            const targetHash = getHashForAuthMode(mode);
            if (window.location.hash !== targetHash) {
              window.location.hash = targetHash;
            }
          }
        }}
      />
    );
  }

  const openAlertsList = alerts.filter((a) => a.status !== 'RESOLVED');

  return (
    <div className="min-h-screen bg-[#f8fafc] flex flex-col text-slate-900">
      {/* Top Header (FuelBee Light Green & White Theme) */}
      <header className="fixed top-0 left-0 right-0 h-[56px] bg-white border-b border-slate-200 z-40 flex items-center justify-between">
        <div className="flex items-center min-w-0">
          {/* Logo Box */}
          <div
            className={`w-auto ${
              sidebarOpen ? 'lg:w-[240px]' : 'lg:w-[64px]'
            } h-[56px] bg-white border-r border-slate-200 flex items-center px-3 lg:px-4 shrink-0 transition-all duration-200`}
          >
            <div className="flex items-center gap-2.5 overflow-hidden">
              <div className="w-8 h-8 rounded-lg bg-white border border-slate-200/90 flex items-center justify-center shadow-2xs shrink-0">
                <svg
                  viewBox="0 0 36 36"
                  fill="none"
                  className="w-6 h-6"
                  xmlns="http://www.w3.org/2000/svg"
                  aria-hidden="true"
                >
                  <defs>
                    <linearGradient id="appLogoLeft" x1="6" y1="4" x2="18" y2="32" gradientUnits="userSpaceOnUse">
                      <stop offset="0%" stopColor="#72c052" />
                      <stop offset="100%" stopColor="#4eb849" />
                    </linearGradient>
                    <linearGradient id="appLogoRight" x1="18" y1="4" x2="30" y2="32" gradientUnits="userSpaceOnUse">
                      <stop offset="0%" stopColor="#4eb849" />
                      <stop offset="100%" stopColor="#2f8f2c" />
                    </linearGradient>
                  </defs>
                  <path d="M18 3L6 8.2V16.6C6 24.3 11.1 31.1 18 33V3Z" fill="url(#appLogoLeft)" />
                  <path d="M18 3L30 8.2V16.6C30 24.3 24.9 31.1 18 33V3Z" fill="url(#appLogoRight)" />
                  <path d="M18 5.2L8.2 9.4V16.5C8.2 22.8 12.4 28.4 18 30.2C23.6 28.4 27.8 22.8 27.8 16.5V9.4L18 5.2Z" stroke="white" strokeOpacity="0.28" strokeWidth="1" />
                  <path d="M12.4 23.8L18 10.6L23.6 23.8" stroke="white" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" />
                  <path d="M14.3 19.6H21.7" stroke="white" strokeWidth="2.4" strokeLinecap="round" />
                  <circle cx="18" cy="10.6" r="1.5" fill="white" />
                </svg>
              </div>
              <div className={`leading-tight ${sidebarOpen ? 'block' : 'lg:hidden'}`}>
                <div className="text-xs font-extrabold text-slate-800 tracking-wide whitespace-nowrap">STANBIC ASSET</div>
                <div className="text-[10px] font-medium text-slate-500 hidden sm:block whitespace-nowrap">Live Fixed Asset Monitoring</div>
              </div>
            </div>
          </div>

          {/* Sidebar Toggle & Page Title */}
          <button
            type="button"
            onClick={handleToggleSidebar}
            aria-label="Toggle navigation sidebar"
            aria-expanded={isDesktop ? sidebarOpen : mobileOpen}
            className="p-2 ml-2 lg:ml-3 rounded-lg text-slate-500 hover:bg-slate-100 shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]"
            title="Toggle Sidebar"
          >
            <AlignLeft className="w-4 h-4" />
          </button>
          <span className="ml-2 text-sm font-bold text-slate-800 truncate">
            {findPageLabel(page)}
          </span>
        </div>

        {/* Right Top Navbar Actions */}
        <div className="flex items-center gap-2.5 pr-4 shrink-0">
          {/* Organization pill removed from header
          {user && (
            <span
              title={`${user.orgName} (${user.orgId})`}
              className="hidden lg:inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-slate-100 text-slate-700 border border-slate-200 max-w-[190px]"
            >
              <Building className="w-3 h-3 text-[#4eb849] shrink-0" aria-hidden="true" />
              <span className="truncate">{user.orgName || user.orgId}</span>
            </span>
          )}
          */}

          <span
            className={`hidden sm:inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[11px] font-semibold border ${
              wsConnected
                ? 'bg-[#eaf7eb] text-[#3da639] border-[#cdeccf]'
                : 'bg-amber-50 text-amber-700 border-amber-200'
            }`}
          >
            <Radio className="w-3.5 h-3.5" /> {wsConnected ? 'Live Stream Connected' : 'Connecting...'}
          </span>

          {canAccessPage('barcode') && (
            <button
              type="button"
              onClick={() => navigateToPage('barcode')}
              className="hidden md:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white text-slate-700 border border-slate-200 text-xs font-semibold hover:bg-slate-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]"
            >
              <QrCode className="w-4 h-4 text-[#4eb849]" /> Barcode Generator
            </button>
          )}

          {/* Theme Switcher (commented out per best-practice theme setting)
          <div className="relative" ref={themeMenuRef}>
            ...
          </div>
          */}

          {/* Notifications Bell */}
          <div className="relative" ref={notifMenuRef}>
            <button
              type="button"
              onClick={() => {
                setShowNotifMenu((v) => !v);
                setShowThemeMenu(false);
                setShowUserMenu(false);
              }}
              aria-label="Notifications"
              aria-expanded={showNotifMenu}
              aria-haspopup="menu"
              className="relative p-2 rounded-lg text-slate-600 hover:bg-slate-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]"
              title="Notifications"
            >
              <Bell className="w-4 h-4" />
              {openAlertsList.length > 0 && (
                <span className="absolute -top-0.5 -right-0.5 px-1.5 py-0.2 bg-red-600 text-white text-[10px] font-bold rounded-full">
                  {openAlertsList.length}
                </span>
              )}
            </button>
            {showNotifMenu && (
              <div className="absolute right-0 mt-2 w-80 bg-white border border-slate-200 rounded-xl shadow-xl p-3 z-50">
                <div className="flex items-center justify-between pb-2 mb-2 border-b border-slate-100">
                  <span className="text-xs font-bold text-slate-800">Active Asset Alerts</span>
                  <button
                    type="button"
                    onClick={() => {
                      navigateToPage('alerts');
                      setShowNotifMenu(false);
                    }}
                    className="text-[11px] text-[#3da639] font-semibold hover:underline"
                  >
                    View All
                  </button>
                </div>
                {openAlertsList.length === 0 ? (
                  <div className="text-xs text-slate-400 py-4 text-center">No open alerts</div>
                ) : (
                  <div className="space-y-2 max-h-60 overflow-y-auto">
                    {openAlertsList.slice(0, 5).map((al) => (
                      <div key={al.id} className="p-2 rounded-lg bg-slate-50 border border-slate-100 text-xs">
                        <div className="font-bold text-red-700">{al.alertType.replace(/_/g, ' ')}</div>
                        <div className="text-slate-600">{al.message}</div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>

          {/* User Account Menu */}
          <div className="relative pl-2 border-l border-slate-200" ref={userMenuRef}>
            <button
              type="button"
              onClick={() => {
                setShowUserMenu((v) => !v);
                setShowNotifMenu(false);
                setShowThemeMenu(false);
              }}
              aria-label="User account menu"
              aria-expanded={showUserMenu}
              aria-haspopup="menu"
              className="flex items-center gap-2 p-1 rounded-lg hover:bg-slate-50 transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]"
            >
              <div className="w-8 h-8 rounded-full bg-[#52b847] text-white text-xs font-bold flex items-center justify-center shrink-0">
                {user?.initials ?? 'SA'}
              </div>
              <div className="hidden sm:block text-left leading-tight">
                <div className="text-xs font-semibold text-slate-800 max-w-[120px] truncate">
                  {user?.fullName ?? 'Stanbic Admin'}
                </div>
                <div className="text-[10px] text-slate-400 max-w-[120px] truncate">
                  {user?.roleLabel ?? 'System Administrator'}
                </div>
              </div>
              <ChevronDown className="hidden sm:block w-3.5 h-3.5 text-slate-400 shrink-0" aria-hidden="true" />
            </button>

            {showUserMenu && (
              <div
                role="menu"
                aria-label="Account actions"
                className="absolute right-0 mt-2.5 w-72 bg-white border border-slate-200/90 rounded-2xl shadow-2xl shadow-slate-900/10 p-2 z-50"
              >
                {/* Profile Header Card */}
                <div className="p-3 mb-1.5 rounded-xl bg-gradient-to-br from-slate-50 to-[#f2faf2] border border-slate-100">
                  <div className="flex items-start gap-3">
                    <div className="w-10 h-10 rounded-full bg-[#4eb849] text-white flex items-center justify-center text-sm font-bold shrink-0 shadow-sm">
                      {(user?.fullName ?? 'SA')
                        .split(' ')
                        .map((n) => n[0])
                        .join('')
                        .slice(0, 2)
                        .toUpperCase()}
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-sm font-bold text-slate-900 truncate">
                          {user?.fullName ?? 'Stanbic Admin'}
                        </span>
                        <span className="px-2 py-0.5 rounded-full bg-[#eaf7eb] text-[#2e852b] border border-[#cdeccf] text-[10px] font-bold tracking-wide uppercase shrink-0">
                          {user?.planId ?? 'TRIAL'}
                        </span>
                      </div>
                      <div className="text-xs text-slate-500 truncate mt-0.5">{user?.email}</div>
                    </div>
                  </div>
                  <div className="mt-2.5 pt-2 border-t border-slate-200/60 flex items-center justify-between gap-2 text-[11px]">
                    <span className="font-semibold text-[#2e852b] truncate">
                      {user?.roleLabel ?? 'System Administrator'}
                    </span>
                    {user && (
                      <span className="text-slate-500 truncate max-w-[130px]" title={`${user.orgName} (${user.orgId})`}>
                        {user.orgId}
                      </span>
                    )}
                  </div>
                </div>

                {/* Navigation Actions */}
                <div className="space-y-0.5">
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      navigateToPage('profile');
                      setShowUserMenu(false);
                    }}
                    className="group w-full flex items-center gap-3 px-2.5 py-2 rounded-xl text-[13px] font-medium text-slate-700 hover:bg-slate-50 hover:text-slate-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]/40 transition"
                  >
                    <span className="w-7 h-7 rounded-lg bg-slate-100/80 group-hover:bg-[#eaf7eb] flex items-center justify-center shrink-0 transition">
                      <UserCog className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
                    </span>
                    <span className="truncate">My Profile &amp; Settings</span>
                  </button>

                  {canAccessPage('tenant') && (
                    <button
                      type="button"
                      role="menuitem"
                      onClick={() => {
                        navigateToPage('tenant');
                        setShowUserMenu(false);
                      }}
                      className="group w-full flex items-center gap-3 px-2.5 py-2 rounded-xl text-[13px] font-medium text-slate-700 hover:bg-slate-50 hover:text-slate-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]/40 transition"
                    >
                      <span className="w-7 h-7 rounded-lg bg-slate-100/80 group-hover:bg-[#eaf7eb] flex items-center justify-center shrink-0 transition">
                        <Building className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
                      </span>
                      <span className="truncate">Tenant &amp; Organization</span>
                    </button>
                  )}

                  {canAccessPage('users-roles') && (
                    <button
                      type="button"
                      role="menuitem"
                      onClick={() => {
                        navigateToPage('users-roles');
                        setShowUserMenu(false);
                      }}
                      className="group w-full flex items-center gap-3 px-2.5 py-2 rounded-xl text-[13px] font-medium text-slate-700 hover:bg-slate-50 hover:text-slate-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]/40 transition"
                    >
                      <span className="w-7 h-7 rounded-lg bg-slate-100/80 group-hover:bg-[#eaf7eb] flex items-center justify-center shrink-0 transition">
                        <Users className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
                      </span>
                      <span className="truncate">Users &amp; Roles</span>
                    </button>
                  )}

                  {canAccessPage('security') && (
                    <button
                      type="button"
                      role="menuitem"
                      onClick={() => {
                        navigateToPage('security');
                        setShowUserMenu(false);
                      }}
                      className="group w-full flex items-center gap-3 px-2.5 py-2 rounded-xl text-[13px] font-medium text-slate-700 hover:bg-slate-50 hover:text-slate-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]/40 transition"
                    >
                      <span className="w-7 h-7 rounded-lg bg-slate-100/80 group-hover:bg-[#eaf7eb] flex items-center justify-center shrink-0 transition">
                        <ShieldCheck className="w-4 h-4 text-[#4eb849]" aria-hidden="true" />
                      </span>
                      <span className="truncate">Security &amp; Plans</span>
                    </button>
                  )}
                </div>

                <div className="my-1.5 border-t border-slate-100" />

                {/* Session Actions */}
                <div className="space-y-0.5">
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      setShowUserMenu(false);
                      lockSession();
                    }}
                    className="group w-full flex items-center gap-3 px-2.5 py-2 rounded-xl text-[13px] font-medium text-slate-700 hover:bg-slate-50 hover:text-slate-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-slate-300 transition"
                  >
                    <span className="w-7 h-7 rounded-lg bg-slate-100/80 group-hover:bg-slate-200/70 flex items-center justify-center shrink-0 transition">
                      <Lock className="w-4 h-4 text-slate-500" aria-hidden="true" />
                    </span>
                    <span className="truncate">Lock Session</span>
                  </button>

                  <button
                    type="button"
                    role="menuitem"
                    onClick={handleSignOut}
                    className="group w-full flex items-center gap-3 px-2.5 py-2 rounded-xl text-[13px] font-semibold text-red-600 hover:bg-red-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-red-300 transition"
                  >
                    <span className="w-7 h-7 rounded-lg bg-red-50/80 group-hover:bg-red-100 flex items-center justify-center shrink-0 transition">
                      <LogOut className="w-4 h-4 text-red-600" aria-hidden="true" />
                    </span>
                    <span className="truncate">Sign Out</span>
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Body Wrapper */}
      <div className="flex flex-1 pt-[56px]">
        {/* Left Treeview Sidebar (FuelBee Theme) */}
        <Sidebar
          activePage={page}
          onSelectPage={navigateToPage}
          sidebarOpen={sidebarOpen}
          mobileOpen={mobileOpen}
          onCloseMobile={handleCloseMobile}
          openGroups={openGroups}
          onToggleGroup={handleToggleGroup}
          badges={{
            openAlerts: summary?.openAlerts,
            openExceptions: summary?.openExceptions,
          }}
          isPageAllowed={canAccessPage}
        />

        {/* Main Content Area */}
        <div className="flex-1 flex flex-col min-w-0 h-[calc(100vh-56px)] overflow-y-auto sidebar-scroll">
          <main className="flex-1 p-2 max-w-[1440px] w-full mx-auto">
            <RouteGuard
              isAllowed={canAccessPage(page)}
              isAuthenticated={isAuthenticated}
              isLocked={isLocked}
              onRedirectToLogin={handleRedirectToLogin}
              onUnlock={unlockSession}
              onGoHome={handleGoHome}
              onLogout={handleSignOut}
              userEmail={user?.email}
              userName={user?.fullName}
              userRoleLabel={user?.roleLabel}
              pageLabel={findPageLabel(page)}
            >
              {/* Dismissible API Error Toast */}
              {error && (
                <div
                  role="alert"
                  className="fixed top-[68px] right-5 z-50 max-w-sm flex items-start gap-2.5 pl-4 pr-3.5 py-3 rounded-xl bg-white border border-red-200 shadow-[inset_4px_0_0_0_#ef4444,0_10px_15px_-3px_rgba(0,0,0,0.1)] text-xs text-slate-800"
                >
                  <div className="flex-1 min-w-0">
                    <div className="font-semibold text-red-700">Request Failed</div>
                    <div className="text-slate-600 mt-0.5 break-words">{error}</div>
                  </div>
                  <button
                    type="button"
                    onClick={() => setError(null)}
                    aria-label="Dismiss error"
                    className="p-1 rounded-md text-slate-400 hover:text-slate-600 hover:bg-slate-100 shrink-0"
                  >
                    <span aria-hidden="true" className="text-xs leading-none font-bold">✕</span>
                  </button>
                </div>
              )}

            {page === 'live' && (
              <LiveDashboard
                summary={summary}
                assets={assets}
                zones={zones}
                liveEvents={liveEvents}
                onSimulate={async (scenario, assetTag) => {
                  await api.triggerSimulation(scenario, assetTag);
                  await loadAll();
                }}
              />
            )}

            {page === 'assets' && (
              <AssetsAndReadersView
                assets={assets}
                readers={readers}
                onBindTag={async (id, body) => {
                  await api.bindTag(id, body);
                  await loadAll();
                }}
                onIngestTelemetry={async (tag, reader, rssi) => {
                  await api.ingestTelemetry(tag, reader, rssi);
                  await loadAll();
                }}
              />
            )}

            {page === 'barcode' && <BarcodeGeneratorView assets={assets} />}

            {(page === 'alerts' || page === 'reconciliation') && (
              <AlertsAndReconciliationView
                mode={page}
                alerts={alerts}
                rules={rules}
                approvals={approvals}
                exceptions={exceptions}
                assets={assets}
                zones={zones}
                onUpdateAlert={async (id, status, notes) => {
                  await api.updateAlertStatus(id, status, 'Security Ops', notes);
                  await loadAll();
                }}
                onToggleRule={async (rule) => {
                  await api.updateAlertRule(rule.id, { ...rule, enabled: !rule.enabled });
                  await loadAll();
                }}
                onCreateApproval={async (assetId, toZoneId, reason) => {
                  await api.createApproval(assetId, toZoneId, 'Facilities Manager', reason);
                  await loadAll();
                }}
                onRunReconciliation={async () => {
                  await api.runReconciliation();
                  await loadAll();
                }}
                onResolveException={async (id, action, notes) => {
                  await api.resolveReconciliation(id, action, 'Audit Officer', notes);
                  await loadAll();
                }}
              />
            )}

            {page === 'custody' && (
              <OperationsModulesView
                title="Asset Custody & Branch Transfers"
                subtitle="Track custodian handovers and branch-to-branch asset transfers (inspoasset Core)."
                recordTypes={['CUSTODY_TRANSFER']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'audit-inspections' && (
              <OperationsModulesView
                title="Physical Audits & Scheduled Inspections"
                subtitle="Periodic verification audits & scheduled inspection forms."
                recordTypes={['AUDIT_INSPECTION']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'maintenance' && (
              <OperationsModulesView
                title="Maintenance & Repairs"
                subtitle="Preventive maintenance schedules, servicing, and hardware repairs."
                recordTypes={['MAINTENANCE']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'incidents' && (
              <OperationsModulesView
                title="Incident Management"
                subtitle="Report and track asset damage, loss, or security incidents."
                recordTypes={['INCIDENT']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'contracts' && (
              <OperationsModulesView
                title="Vendor Contracts & SLAs"
                subtitle="Manage hardware SLAs, support agreements, and vendor contracts."
                recordTypes={['CONTRACT']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'insurance' && (
              <InsuranceView
                policies={insurancePolicies}
                assets={assets}
                onCreate={async (pol) => { await api.createInsurancePolicy(pol); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateInsurancePolicyStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'disposal' && (
              <OperationsModulesView
                title="Asset Disposal & Decommissioning"
                subtitle="Manage end-of-life disposal approvals, sales, and auctions."
                recordTypes={['DISPOSAL']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'bidders' && (
              <BiddersView
                bidders={bidders}
                assets={assets}
                onCreate={async (b) => { await api.createBidder(b); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateBidderStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'auctions' && (
              <AuctionsView
                auctions={auctions}
                assets={assets}
                onCreate={async (auc) => { await api.createAuction(auc); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateAuctionStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'audit-reports' && <AuditAndReportsView events={auditEvents} report={report} />}

            {page === 'locations' && (
              <LocationAndAdminView
                mode="locations"
                zones={zones}
                onCreateZone={async (z) => {
                  await api.createZone(z);
                  await loadAll();
                }}
              />
            )}

            {page === 'security' && (
              <SecurityAndPlansView
                assetCount={assets.length}
                gatewayCount={readers.length}
                currentPlanId={user?.planId ?? 'TRIAL'}
              />
            )}

            {page === 'tenant' && (
              <TenantOrganizationView onTenantChanged={loadAll} />
            )}

            {page === 'users-roles' && <UsersRolesView />}

            {page === 'profile' && <ProfileSettingsView />}
            </RouteGuard>
          </main>

          {/* Footer (inspoasset template) - removed
          <footer className="bg-white border-t border-slate-200 px-6 py-3 text-xs text-slate-500 flex flex-wrap items-center justify-between gap-2">
            <div>© {new Date().getFullYear()} Stanbic Bank Botswana • Powered by InspoAsset / Asatrax</div>
            <div className="flex gap-4">
              <span>EOI Live Fixed Asset Monitoring</span>
              <span>PostgreSQL + Spring Boot + React</span>
            </div>
          </footer>
          */}
        </div>
      </div>
    </div>
  );
}
