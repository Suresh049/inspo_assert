import type { ComponentType } from 'react';
import {
  Activity,
  AlertTriangle,
  Archive,
  ArrowLeftRight,
  BarChart3,
  Briefcase,
  Building,
  Building2,
  CheckSquare,
  ClipboardCheck,
  FileText,
  Gavel,
  Hammer,
  Lock,
  MapPin,
  Package,
  QrCode,
  ScrollText,
  ShieldAlert,
  ShieldCheck,
  Tag,
  UserCog,
  Users,
  Wrench,
} from 'lucide-react';

export type PageId =
  | 'live'
  | 'assets'
  | 'barcode'
  | 'alerts'
  | 'custody'
  | 'reconciliation'
  | 'audit-inspections'
  | 'maintenance'
  | 'incidents'
  | 'contracts'
  | 'insurance'
  | 'disposal'
  | 'bidders'
  | 'auctions'
  | 'locations'
  | 'audit-reports'
  | 'security'
  | 'tenant'
  | 'users-roles'
  | 'profile';

export type BadgeKey = 'openAlerts' | 'openExceptions';

export interface NavItem {
  id: PageId;
  label: string;
  icon: ComponentType<{ className?: string }>;
  badgeKey?: BadgeKey;
}

export interface NavGroup {
  id: string;
  label: string;
  icon: ComponentType<{ className?: string }>;
  items: NavItem[];
}

export const NAV_GROUPS: NavGroup[] = [
  {
    id: 'monitoring',
    label: 'Live Monitoring (EOI)',
    icon: Activity,
    items: [
      { id: 'live', label: 'Live Monitor', icon: MapPin },
      { id: 'alerts', label: 'Alerts', icon: ShieldAlert, badgeKey: 'openAlerts' },
      { id: 'reconciliation', label: 'Reconciliation', icon: CheckSquare, badgeKey: 'openExceptions' },
    ],
  },
  {
    id: 'assets',
    label: 'Assets & Tagging',
    icon: Tag,
    items: [
      { id: 'assets', label: 'Assets & Gateways', icon: Package },
      { id: 'barcode', label: 'Barcode Tags', icon: QrCode },
      { id: 'custody', label: 'Transfers', icon: ArrowLeftRight },
    ],
  },
  {
    id: 'operations',
    label: 'Lifecycle & Operations',
    icon: Wrench,
    items: [
      { id: 'audit-inspections', label: 'Inspections', icon: ClipboardCheck },
      { id: 'maintenance', label: 'Maintenance', icon: Hammer },
      { id: 'incidents', label: 'Incidents', icon: AlertTriangle },
      { id: 'contracts', label: 'Contracts', icon: ScrollText },
      { id: 'insurance', label: 'Insurance', icon: ShieldCheck },
      { id: 'disposal', label: 'Disposal', icon: Archive },
      { id: 'bidders', label: 'Bidders', icon: Gavel },
      { id: 'auctions', label: 'Auctions', icon: Hammer },
    ],
  },
  {
    id: 'governance',
    label: 'Reports & Audit Trail',
    icon: FileText,
    items: [{ id: 'audit-reports', label: 'Audit Trail', icon: BarChart3 }],
  },
  {
    id: 'masters',
    label: 'Masters & Security',
    icon: Briefcase,
    items: [
      { id: 'locations', label: 'Locations', icon: Building2 },
      { id: 'tenant', label: 'Organization', icon: Building },
      { id: 'users-roles', label: 'Users & Roles', icon: Users },
      { id: 'security', label: 'Security', icon: Lock },
      { id: 'profile', label: 'Profile', icon: UserCog },
    ],
  },
];

export const DEFAULT_OPEN_GROUPS: Record<string, boolean> = {
  monitoring: true,
  assets: false,
  operations: false,
  governance: false,
  masters: false,
};

export const PAGE_ROUTES: Record<PageId, string> = {
  live: '/live',
  alerts: '/alerts',
  reconciliation: '/reconciliation',
  assets: '/assets',
  barcode: '/barcode',
  custody: '/custody',
  'audit-inspections': '/audit-inspections',
  maintenance: '/maintenance',
  incidents: '/incidents',
  contracts: '/contracts',
  insurance: '/insurance',
  disposal: '/disposal',
  bidders: '/bidders',
  auctions: '/auctions',
  'audit-reports': '/audit-reports',
  locations: '/locations',
  tenant: '/tenant',
  'users-roles': '/users-roles',
  security: '/security',
  profile: '/profile',
};

const SIDEBAR_OPEN_STORAGE_KEY = 'stanbic_sidebar_open';
const SIDEBAR_OPEN_GROUPS_STORAGE_KEY = 'stanbic_sidebar_open_groups';

export function findGroupIdForPage(page: PageId): string | undefined {
  return NAV_GROUPS.find((group) => group.items.some((item) => item.id === page))?.id;
}

export function findPageLabel(page: PageId): string {
  for (const group of NAV_GROUPS) {
    const match = group.items.find((item) => item.id === page);
    if (match) {
      return match.label;
    }
  }
  return 'Dashboard';
}

export function getHashForPage(page: PageId): string {
  return `#${PAGE_ROUTES[page]}`;
}

export function getPageFromHash(hash: string): PageId | null {
  const cleaned = hash.trim().replace(/^#/, '').split('?')[0].replace(/\/+$/, '');
  if (!cleaned) {
    return null;
  }
  const normalized = cleaned.startsWith('/') ? cleaned : `/${cleaned}`;
  const match = (Object.entries(PAGE_ROUTES) as [PageId, string][]).find(
    ([, route]) => route === normalized,
  );
  return match ? match[0] : null;
}

export function toggleSingleOpenGroup(
  prev: Record<string, boolean>,
  groupId: string,
): Record<string, boolean> {
  const isCurrentlyOpen = Boolean(prev[groupId]);
  const next: Record<string, boolean> = {};
  for (const key of Object.keys(DEFAULT_OPEN_GROUPS)) {
    next[key] = false;
  }
  if (!isCurrentlyOpen && Object.prototype.hasOwnProperty.call(DEFAULT_OPEN_GROUPS, groupId)) {
    next[groupId] = true;
  }
  return next;
}

export function openOnlyGroupForPage(page: PageId): Record<string, boolean> {
  const targetGroupId = findGroupIdForPage(page);
  const next: Record<string, boolean> = {};
  for (const key of Object.keys(DEFAULT_OPEN_GROUPS)) {
    next[key] = key === targetGroupId;
  }
  return next;
}

function normalizeSingleOpenGroups(groups: Record<string, boolean>): Record<string, boolean> {
  const normalized: Record<string, boolean> = {};
  const keys = Object.keys(DEFAULT_OPEN_GROUPS);
  for (const key of keys) {
    normalized[key] = false;
  }
  const firstOpenKey = keys.find((key) => groups[key] === true);
  if (firstOpenKey) {
    normalized[firstOpenKey] = true;
  } else {
    normalized.monitoring = true;
  }
  return normalized;
}

export function loadSidebarOpen(): boolean {
  try {
    const raw = localStorage.getItem(SIDEBAR_OPEN_STORAGE_KEY);
    if (raw === null) {
      return true;
    }
    const parsed: unknown = JSON.parse(raw);
    return typeof parsed === 'boolean' ? parsed : true;
  } catch {
    return true;
  }
}

export function saveSidebarOpen(open: boolean): void {
  try {
    localStorage.setItem(SIDEBAR_OPEN_STORAGE_KEY, JSON.stringify(open));
  } catch {
    // Ignore storage quota or access errors
  }
}

export function loadOpenGroups(): Record<string, boolean> {
  const fallback: Record<string, boolean> = { ...DEFAULT_OPEN_GROUPS };
  try {
    const raw = localStorage.getItem(SIDEBAR_OPEN_GROUPS_STORAGE_KEY);
    if (!raw) {
      return fallback;
    }
    const parsed: unknown = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      return fallback;
    }
    const validated: Record<string, boolean> = {};
    for (const [key, value] of Object.entries(parsed)) {
      if (Object.prototype.hasOwnProperty.call(DEFAULT_OPEN_GROUPS, key) && typeof value === 'boolean') {
        validated[key] = value;
      }
    }
    return normalizeSingleOpenGroups(validated);
  } catch {
    return fallback;
  }
}

export function saveOpenGroups(groups: Record<string, boolean>): void {
  try {
    localStorage.setItem(SIDEBAR_OPEN_GROUPS_STORAGE_KEY, JSON.stringify(groups));
  } catch {
    // Ignore storage quota or access errors
  }
}
