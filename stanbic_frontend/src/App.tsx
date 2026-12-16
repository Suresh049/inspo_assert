import React, { useCallback, useEffect, useState } from 'react';
import { Client } from '@stomp/stompjs';
import {
  Activity,
  AlignLeft,
  Bell,
  Briefcase,
  CheckSquare,
  ChevronDown,
  ChevronRight,
  FileText,
  Lock,
  LogOut,
  MapPin,
  QrCode,
  Radio,
  Settings,
  Shield,
  ShieldAlert,
  Tag,
  User,
  Wrench,
} from 'lucide-react';
import { api } from './api';
import {
  AlertRule,
  AssetAlert,
  AuditTrailEvent,
  DashboardSummary,
  FixedAsset,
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
import { LocationAndAdminView } from './components/LocationAndAdminView';
import { AuthUser, LoginView } from './components/LoginView';
import { ProfileView } from './components/ProfileView';

type PageId =
  | 'live'
  | 'assets'
  | 'barcode'
  | 'alerts'
  | 'custody'
  | 'reconciliation'
  | 'audit-inspections'
  | 'maintenance'
  | 'contracts'
  | 'disposal'
  | 'locations'
  | 'audit-reports'
  | 'workflows-coi'
  | 'security'
  | 'profile';

interface NavGroup {
  id: string;
  label: string;
  icon: React.ReactNode;
  items: { id: PageId; label: string; badge?: number }[];
}

export default function App() {
  const [currentUser, setCurrentUser] = useState<AuthUser | null>(() => {
    try {
      const saved = localStorage.getItem('stanbic_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [page, setPage] = useState<PageId>('live');
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [showProfileMenu, setShowProfileMenu] = useState(false);
  const [openGroups, setOpenGroups] = useState<Record<string, boolean>>({
    monitoring: true,
    assets: true,
    operations: false,
    governance: true,
    masters: false,
  });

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
  const [report, setReport] = useState<Record<string, unknown> | null>(null);
  const [liveEvents, setLiveEvents] = useState<LiveEventMessage[]>([]);
  const [wsConnected, setWsConnected] = useState(false);
  const [showNotifMenu, setShowNotifMenu] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadAll = useCallback(async () => {
    try {
      const [s, a, z, r, al, rl, ap, ex, au, rep, ops] = await Promise.all([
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
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to connect to backend API (port 8085)');
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  useEffect(() => {
    const client = new Client({
      brokerURL: 'ws://localhost:8085/ws-asset-monitor-native',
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
  }, [loadAll]);

  const navGroups: NavGroup[] = [
    {
      id: 'monitoring',
      label: 'Live Monitoring (EOI)',
      icon: <Activity className="w-4 h-4" />,
      items: [
        { id: 'live', label: 'Live Location Dashboard' },
        { id: 'alerts', label: 'Movement & Alerts', badge: summary?.openAlerts },
        { id: 'reconciliation', label: 'Register Reconciliation', badge: summary?.openExceptions },
      ],
    },
    {
      id: 'assets',
      label: 'Assets & Tagging',
      icon: <Tag className="w-4 h-4" />,
      items: [
        { id: 'assets', label: 'Asset Register & Gateways' },
        { id: 'barcode', label: 'Barcode & Tag Generator' },
        { id: 'custody', label: 'Custody & Transfers' },
      ],
    },
    {
      id: 'operations',
      label: 'Lifecycle & Operations',
      icon: <Wrench className="w-4 h-4" />,
      items: [
        { id: 'audit-inspections', label: 'Audits & Inspections' },
        { id: 'maintenance', label: 'Maintenance & Incidents' },
        { id: 'contracts', label: 'Contracts & Insurance' },
        { id: 'disposal', label: 'Asset Disposal' },
      ],
    },
    {
      id: 'governance',
      label: 'Reports & Audit Trail',
      icon: <FileText className="w-4 h-4" />,
      items: [
        { id: 'audit-reports', label: 'Audit Trail & Governance' },
        { id: 'workflows-coi', label: 'State Approvals & COI' },
      ],
    },
    {
      id: 'masters',
      label: 'Masters & Security',
      icon: <Briefcase className="w-4 h-4" />,
      items: [
        { id: 'locations', label: 'Buildings, Floors & Zones' },
        { id: 'security', label: 'Security & Data Retention' },
      ],
    },
  ];

  const openAlertsList = alerts.filter((a) => a.status !== 'RESOLVED');

  const handleLogin = (user: AuthUser) => {
    localStorage.setItem('stanbic_user', JSON.stringify(user));
    setCurrentUser(user);
    setPage('live');
  };

  const handleLogout = () => {
    localStorage.removeItem('stanbic_user');
    setCurrentUser(null);
    setShowProfileMenu(false);
  };

  if (!currentUser) {
    return <LoginView onLogin={handleLogin} />;
  }

  return (
    <div className="min-h-screen bg-[#f8fafc] flex flex-col text-slate-900">
      {/* Top Header (FuelBee Light Green & White Theme) */}
      <header className="fixed top-0 left-0 right-0 h-[56px] bg-white border-b border-slate-200 z-40 flex items-center justify-between">
        <div className="flex items-center">
          {/* Logo Box */}
          <div className={`${sidebarOpen ? 'w-[240px]' : 'w-[64px]'} h-[56px] bg-white border-r border-slate-200 flex items-center px-4 transition-all duration-200`}>
            <div className="flex items-center gap-2.5 overflow-hidden">
              <div className="w-8 h-8 rounded-lg bg-[#eaf7eb] border border-[#cdeccf] flex items-center justify-center shrink-0">
                <Shield className="w-4 h-4 text-[#4eb849]" />
              </div>
              {sidebarOpen && (
                <div className="leading-tight">
                  <div className="text-xs font-extrabold text-slate-800 tracking-wide">STANBIC ASSET</div>
                  <div className="text-[10px] font-medium text-slate-500">Live Fixed Asset Monitoring</div>
                </div>
              )}
            </div>
          </div>

          {/* Sidebar Toggle & Page Title */}
          <button
            onClick={() => setSidebarOpen((v) => !v)}
            className="p-2 ml-3 rounded-lg text-slate-500 hover:bg-slate-100"
            title="Toggle Sidebar"
          >
            <AlignLeft className="w-4 h-4" />
          </button>
          <span className="ml-2 text-sm font-bold text-slate-800">
            {page === 'profile'
              ? 'My Profile'
              : navGroups.flatMap((g) => g.items).find((i) => i.id === page)?.label || 'Dashboard'}
          </span>
        </div>

        {/* Right Top Navbar Actions */}
        <div className="flex items-center gap-2.5 pr-4">
          <span
            className={`hidden sm:inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[11px] font-semibold border ${
              wsConnected
                ? 'bg-[#eaf7eb] text-[#3da639] border-[#cdeccf]'
                : 'bg-amber-50 text-amber-700 border-amber-200'
            }`}
          >
            <Radio className="w-3.5 h-3.5" /> {wsConnected ? 'Live Stream Connected' : 'Connecting...'}
          </span>

          <button
            onClick={() => setPage('barcode')}
            className="hidden md:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white text-slate-700 border border-slate-200 text-xs font-semibold hover:bg-slate-50"
          >
            <QrCode className="w-4 h-4 text-[#4eb849]" /> Barcode Generator
          </button>

          {/* Notifications Bell */}
          <div className="relative">
            <button
              onClick={() => setShowNotifMenu((v) => !v)}
              className="relative p-2 rounded-lg text-slate-600 hover:bg-slate-100"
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
                    onClick={() => {
                      setPage('alerts');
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

          <div className="relative pl-2 border-l border-slate-200">
            <button
              onClick={() => setShowProfileMenu((v) => !v)}
              className="flex items-center gap-2 text-xs px-2 py-1 rounded-lg hover:bg-slate-100 transition"
              title="Profile & Logout"
            >
              <div className="w-8 h-8 rounded-full bg-[#52b847] text-white font-bold flex items-center justify-center">
                {currentUser.initials}
              </div>
              <div className="hidden sm:block text-left leading-tight">
                <div className="font-semibold text-slate-800">{currentUser.name}</div>
                <div className="text-[10px] text-slate-400">{currentUser.email}</div>
              </div>
              <ChevronDown className="w-3.5 h-3.5 text-slate-400" />
            </button>

            {showProfileMenu && (
              <div className="absolute right-0 mt-2 w-56 bg-white border border-slate-200 rounded-xl shadow-xl py-1.5 z-50 text-xs">
                <div className="px-3 py-2 border-b border-slate-100">
                  <div className="font-bold text-slate-800">{currentUser.name}</div>
                  <div className="text-[11px] text-[#3da639] font-medium">{currentUser.role}</div>
                </div>
                <button
                  onClick={() => {
                    setPage('profile');
                    setShowProfileMenu(false);
                  }}
                  className="w-full flex items-center gap-2 px-3 py-2 text-slate-700 hover:bg-slate-50"
                >
                  <User className="w-3.5 h-3.5 text-[#4eb849]" /> My Profile
                </button>
                <button
                  onClick={() => {
                    setPage('security');
                    setShowProfileMenu(false);
                  }}
                  className="w-full flex items-center gap-2 px-3 py-2 text-slate-700 hover:bg-slate-50"
                >
                  <Settings className="w-3.5 h-3.5 text-slate-500" /> Security &amp; Settings
                </button>
                <div className="my-1 border-t border-slate-100" />
                <button
                  onClick={handleLogout}
                  className="w-full flex items-center gap-2 px-3 py-2 text-red-600 font-semibold hover:bg-red-50"
                >
                  <LogOut className="w-3.5 h-3.5" /> Logout
                </button>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Body Wrapper */}
      <div className="flex flex-1 pt-[56px]">
        {/* Left Treeview Sidebar (FuelBee Theme) */}
        <aside
          className={`${
            sidebarOpen ? 'w-[240px]' : 'w-[64px]'
          } bg-white border-r border-slate-200 shrink-0 transition-all duration-200 flex flex-col justify-between`}
        >
          <nav className="p-2.5 space-y-1 overflow-y-auto">
            {navGroups.map((group) => {
              const expanded = !!openGroups[group.id];
              return (
                <div key={group.id} className="mb-1">
                  <button
                    onClick={() =>
                      setOpenGroups((prev) => ({ ...prev, [group.id]: !prev[group.id] }))
                    }
                    className="w-full flex items-center justify-between px-3 py-2 rounded-lg text-xs font-semibold text-slate-700 hover:bg-slate-50"
                    title={group.label}
                  >
                    <span className="flex items-center gap-2.5">
                      <span className="text-slate-500">{group.icon}</span>
                      {sidebarOpen && <span>{group.label}</span>}
                    </span>
                    {sidebarOpen &&
                      (expanded ? (
                        <ChevronDown className="w-3.5 h-3.5 text-slate-400" />
                      ) : (
                        <ChevronRight className="w-3.5 h-3.5 text-slate-400" />
                      ))}
                  </button>

                  {sidebarOpen && expanded && (
                    <div className="mt-0.5 pl-4 space-y-0.5">
                      {group.items.map((item) => {
                        const active = page === item.id;
                        return (
                          <button
                            key={item.id}
                            onClick={() => setPage(item.id)}
                            className={`w-full flex items-center justify-between px-3 py-2 rounded-lg text-xs transition ${
                              active
                                ? 'bg-[#eaf7eb] text-[#3da639] font-semibold border border-[#cdeccf]'
                                : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900 font-medium'
                            }`}
                          >
                            <span className="truncate">{item.label}</span>
                            {item.badge !== undefined && item.badge > 0 && (
                              <span
                                className={`px-1.5 py-0.2 text-[10px] rounded-full font-bold ${
                                  active ? 'bg-[#52b847] text-white' : 'bg-red-500 text-white'
                                }`}
                              >
                                {item.badge}
                              </span>
                            )}
                          </button>
                        );
                      })}
                    </div>
                  )}
                </div>
              );
            })}
          </nav>

          {sidebarOpen && (
            <div className="py-3 text-center border-t border-slate-100 text-[11px] text-slate-400">
              Version 1.0.0
            </div>
          )}
        </aside>

        {/* Main Content Area */}
        <div className="flex-1 flex flex-col min-w-0">
          <main className="flex-1 p-5 max-w-[1440px] w-full mx-auto">
            {error && (
              <div className="mb-4 p-3 rounded-lg bg-red-50 border border-red-200 text-red-800 text-xs font-medium">
                {error}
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
                zones={zones}
                readers={readers}
                operations={operations}
                onBindTag={async (id, body) => {
                  await api.bindTag(id, body);
                  await loadAll();
                }}
                onCreateAsset={async (asset) => {
                  await api.createAsset(asset);
                  await loadAll();
                }}
                onLifecycleAction={async (id, action, notes) => {
                  await api.performLifecycleAction(id, action, notes);
                  await loadAll();
                }}
                onToggleReaderOffline={async (id) => {
                  await api.toggleReaderOffline(id);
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
                title="Maintenance & Incident Management"
                subtitle="Preventive maintenance schedules, repairs, and asset incident tickets."
                recordTypes={['MAINTENANCE', 'INCIDENT']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
              />
            )}

            {page === 'contracts' && (
              <OperationsModulesView
                title="Vendor Contracts & Insurance Policies"
                subtitle="Manage hardware SLAs, vendor contracts, and asset insurance coverage."
                recordTypes={['CONTRACT', 'INSURANCE']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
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

            {page === 'audit-reports' && <AuditAndReportsView events={auditEvents} report={report} />}

            {page === 'workflows-coi' && (
              <OperationsModulesView
                title="State-Transition Approvals & Conflict of Interest (COI)"
                subtitle="Maker-Checker state transition approvals and Conflict of Interest compliance declarations."
                recordTypes={['STATE_APPROVAL', 'CONFLICT_OF_INTEREST']}
                records={operations}
                assets={assets}
                onCreate={async (rec) => { await api.createOperation(rec); await loadAll(); }}
                onUpdateStatus={async (id, st) => { await api.updateOperationStatus(id, st); await loadAll(); }}
              />
            )}

            {(page === 'locations' || page === 'security') && (
              <LocationAndAdminView
                mode={page}
                zones={zones}
                onCreateZone={async (z) => {
                  await api.createZone(z);
                  await loadAll();
                }}
              />
            )}

            {page === 'profile' && (
              <ProfileView
                user={currentUser}
                onUpdateUser={(u) => {
                  localStorage.setItem('stanbic_user', JSON.stringify(u));
                  setCurrentUser(u);
                }}
                onLogout={handleLogout}
              />
            )}
          </main>

          {/* Footer (inspoasset template) */}
          <footer className="bg-white border-t border-slate-200 px-6 py-3 text-xs text-slate-500 flex flex-wrap items-center justify-between gap-2">
            <div>© {new Date().getFullYear()} Stanbic Bank Botswana • Powered by InspoAsset / Asatrax</div>
            <div className="flex gap-4">
              <span>EOI Live Fixed Asset Monitoring</span>
              <span>PostgreSQL + Spring Boot + React</span>
            </div>
          </footer>
        </div>
      </div>
    </div>
  );
}
