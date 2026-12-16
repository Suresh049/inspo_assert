import React, { useEffect, useRef, useState } from 'react';
import { ChevronDown, ChevronRight, Lock, Shield, X } from 'lucide-react';
import { BadgeKey, NAV_GROUPS, NavItem, PageId } from '../navigation';

export interface SidebarProps {
  activePage: PageId;
  onSelectPage: (page: PageId) => void;
  sidebarOpen: boolean;
  mobileOpen: boolean;
  onCloseMobile: () => void;
  openGroups: Record<string, boolean>;
  onToggleGroup: (groupId: string) => void;
  badges?: Partial<Record<BadgeKey, number>>;
  isPageAllowed?: (page: PageId) => boolean;
}

function getIsDesktop(): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return true;
  }
  return window.matchMedia('(min-width: 1024px)').matches;
}

export const Sidebar: React.FC<SidebarProps> = ({
  activePage,
  onSelectPage,
  sidebarOpen,
  mobileOpen,
  onCloseMobile,
  openGroups,
  onToggleGroup,
  badges,
  isPageAllowed,
}) => {
  const [isDesktop, setIsDesktop] = useState<boolean>(getIsDesktop);
  const [flyoutGroupId, setFlyoutGroupId] = useState<string | null>(null);
  const [pinnedFlyoutGroupId, setPinnedFlyoutGroupId] = useState<string | null>(null);

  const asideRef = useRef<HTMLElement | null>(null);
  const groupButtonRefs = useRef<Record<string, HTMLButtonElement | null>>({});
  const closeTimerRef = useRef<number | null>(null);

  const isCollapsedDesktop = isDesktop && !sidebarOpen;

  const clearCloseTimer = () => {
    if (closeTimerRef.current !== null) {
      window.clearTimeout(closeTimerRef.current);
      closeTimerRef.current = null;
    }
  };

  useEffect(() => {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return;
    }
    const mq = window.matchMedia('(min-width: 1024px)');
    const handleChange = (event: MediaQueryListEvent) => {
      setIsDesktop(event.matches);
      if (event.matches && mobileOpen) {
        onCloseMobile();
      }
    };
    setIsDesktop(mq.matches);
    mq.addEventListener('change', handleChange);
    return () => mq.removeEventListener('change', handleChange);
  }, [mobileOpen, onCloseMobile]);

  useEffect(() => {
    if (!isCollapsedDesktop) {
      clearCloseTimer();
      setFlyoutGroupId(null);
      setPinnedFlyoutGroupId(null);
    }
  }, [isCollapsedDesktop]);

  useEffect(() => {
    return () => clearCloseTimer();
  }, []);

  useEffect(() => {
    if (!flyoutGroupId && !mobileOpen) {
      return;
    }

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key !== 'Escape') {
        return;
      }
      if (flyoutGroupId) {
        const closedGroupId = flyoutGroupId;
        setFlyoutGroupId(null);
        setPinnedFlyoutGroupId(null);
        groupButtonRefs.current[closedGroupId]?.focus();
        return;
      }
      if (mobileOpen) {
        onCloseMobile();
      }
    };

    const handlePointerDown = (event: MouseEvent) => {
      if (!flyoutGroupId) {
        return;
      }
      if (asideRef.current && !asideRef.current.contains(event.target as Node)) {
        setFlyoutGroupId(null);
        setPinnedFlyoutGroupId(null);
      }
    };

    document.addEventListener('keydown', handleKeyDown);
    document.addEventListener('mousedown', handlePointerDown);
    return () => {
      document.removeEventListener('keydown', handleKeyDown);
      document.removeEventListener('mousedown', handlePointerDown);
    };
  }, [flyoutGroupId, mobileOpen, onCloseMobile]);

  const handleSelectPage = (pageId: PageId) => {
    onSelectPage(pageId);
    setFlyoutGroupId(null);
    setPinnedFlyoutGroupId(null);
    if (!isDesktop && mobileOpen) {
      onCloseMobile();
    }
  };

  const renderNavItem = (item: NavItem) => {
    const restricted = Boolean(isPageAllowed && !isPageAllowed(item.id));
    if (restricted) return null;

    const active = activePage === item.id;
    const badgeCount = item.badgeKey ? badges?.[item.badgeKey] : undefined;
    const hasBadge = badgeCount !== undefined && badgeCount > 0;
    const ItemIcon = item.icon;

    return (
      <button
        key={item.id}
        type="button"
        aria-current={active ? 'page' : undefined}
        title={restricted ? 'Restricted to authorized roles' : undefined}
        onClick={() => handleSelectPage(item.id)}
        className={`group relative w-full flex items-center justify-between gap-2.5 px-3 py-2 rounded-xl text-[13px] transition-all duration-150 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849] ${
          active
            ? 'pl-4 bg-gradient-to-r from-[#eaf7eb] to-[#f4fbf4] text-[#2f8f2c] font-semibold border border-[#cdeccf] shadow-[inset_4px_0_0_0_#4eb849]'
            : restricted
              ? 'text-slate-400 hover:bg-slate-50 hover:text-slate-600 font-medium border border-transparent'
              : 'text-slate-600 hover:bg-slate-50/90 hover:text-slate-900 hover:translate-x-0.5 font-medium border border-transparent'
        }`}
      >
        <span className="flex items-center gap-2.5 min-w-0">
          <ItemIcon
            aria-hidden="true"
            className={`w-[18px] h-[18px] stroke-[2.25] shrink-0 transition-colors ${
              active
                ? 'text-[#2f8f2c]'
                : restricted
                  ? 'text-slate-400'
                  : 'text-slate-500 group-hover:text-slate-700'
            }`}
          />
          <span className="truncate">{item.label}</span>
        </span>
        {(hasBadge || restricted) && (
          <span className="flex items-center gap-1.5 shrink-0">
            {hasBadge && (
              <span
                className={`px-1.5 py-0.5 text-[10px] leading-none rounded-full font-bold ${
                  active ? 'bg-[#52b847] text-white' : 'bg-red-500 text-white'
                }`}
              >
                {badgeCount}
              </span>
            )}
            {restricted && (
              <Lock className="w-3 h-3 text-slate-400 shrink-0" aria-hidden="true" />
            )}
          </span>
        )}
      </button>
    );
  };

  return (
    <>
      {mobileOpen && (
        <div
          className="fixed inset-0 bg-slate-900/40 z-40 lg:hidden"
          onClick={onCloseMobile}
          aria-hidden="true"
        />
      )}

      <aside
        ref={asideRef}
        aria-label="Primary Sidebar"
        className={`fixed inset-y-0 left-0 z-50 w-[240px] ${
          mobileOpen ? 'translate-x-0 visible' : '-translate-x-full invisible pointer-events-none'
        } lg:visible lg:pointer-events-auto lg:translate-x-0 lg:sticky lg:top-[56px] lg:h-[calc(100vh-56px)] lg:z-30 ${
          sidebarOpen ? 'lg:w-[240px] overflow-hidden' : 'lg:w-[64px] overflow-hidden lg:overflow-visible'
        } bg-white border-r border-slate-200 shrink-0 transition-all duration-200 flex flex-col justify-between`}
      >
        {/* Mobile Drawer Header */}
        <div className="lg:hidden h-[56px] px-4 border-b border-slate-200 flex items-center justify-between shrink-0">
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
                  <linearGradient id="sidebarLogoLeft" x1="6" y1="4" x2="18" y2="32" gradientUnits="userSpaceOnUse">
                    <stop offset="0%" stopColor="#72c052" />
                    <stop offset="100%" stopColor="#4eb849" />
                  </linearGradient>
                  <linearGradient id="sidebarLogoRight" x1="18" y1="4" x2="30" y2="32" gradientUnits="userSpaceOnUse">
                    <stop offset="0%" stopColor="#4eb849" />
                    <stop offset="100%" stopColor="#2f8f2c" />
                  </linearGradient>
                </defs>
                <path d="M18 3L6 8.2V16.6C6 24.3 11.1 31.1 18 33V3Z" fill="url(#sidebarLogoLeft)" />
                <path d="M18 3L30 8.2V16.6C30 24.3 24.9 31.1 18 33V3Z" fill="url(#sidebarLogoRight)" />
                <path d="M18 5.2L8.2 9.4V16.5C8.2 22.8 12.4 28.4 18 30.2C23.6 28.4 27.8 22.8 27.8 16.5V9.4L18 5.2Z" stroke="white" strokeOpacity="0.28" strokeWidth="1" />
                <path d="M12.4 23.8L18 10.6L23.6 23.8" stroke="white" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" />
                <path d="M14.3 19.6H21.7" stroke="white" strokeWidth="2.4" strokeLinecap="round" />
                <circle cx="18" cy="10.6" r="1.5" fill="white" />
              </svg>
            </div>
            <div className="leading-tight">
              <div className="text-xs font-extrabold text-slate-800 tracking-wide">STANBIC ASSET</div>
              <div className="text-[10px] font-medium text-slate-500">Live Fixed Asset Monitoring</div>
            </div>
          </div>
          <button
            type="button"
            onClick={onCloseMobile}
            aria-label="Close navigation sidebar"
            className="p-1.5 rounded-lg text-slate-500 hover:bg-slate-100 hover:text-slate-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <nav
          aria-label="Sidebar Navigation"
          className={`sidebar-scroll flex-1 p-2.5 space-y-1 ${
            isCollapsedDesktop ? 'overflow-visible' : 'overflow-y-auto'
          }`}
        >
          {NAV_GROUPS.map((group) => {
            const GroupIcon = group.icon;
            const expanded = !!openGroups[group.id];
            const visibleItems = group.items.filter((item) => !isPageAllowed || isPageAllowed(item.id));
            if (visibleItems.length === 0) return null;

            // Render primary monitoring & asset menus directly at top level (not nested),
            // and also render any single-item group directly
            if (group.label !== 'Masters & Security' || visibleItems.length === 1) {
              if (isCollapsedDesktop) {
                return (
                  <div key={group.id} className="mb-1 space-y-1 flex flex-col items-center">
                    {visibleItems.map((item) => {
                      const active = activePage === item.id;
                      const ItemIcon = item.icon;
                      return (
                        <button
                          key={item.id}
                          type="button"
                          title={item.label}
                          aria-label={item.label}
                          aria-current={active ? 'page' : undefined}
                          onClick={() => handleSelectPage(item.id)}
                          className={`w-10 h-10 rounded-lg flex items-center justify-center transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849] ${
                            active
                              ? 'bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf]'
                              : 'text-slate-500 hover:bg-slate-50 hover:text-slate-800 border border-transparent'
                          }`}
                        >
                          <ItemIcon className="w-[18px] h-[18px] stroke-[2.25] shrink-0" aria-hidden="true" />
                        </button>
                      );
                    })}
                  </div>
                );
              }
              return (
                <div key={group.id} className="mb-1 space-y-1">
                  {visibleItems.map((item) => renderNavItem(item))}
                </div>
              );
            }

            const groupContainsActive = visibleItems.some((item) => item.id === activePage);
            const groupBadgeCount = visibleItems.reduce(
              (sum, item) => sum + (item.badgeKey ? Math.max(0, badges?.[item.badgeKey] ?? 0) : 0),
              0
            );
            const isFlyoutOpen = isCollapsedDesktop && flyoutGroupId === group.id;
            const subgroupId = `sidebar-group-${group.id}`;
            const flyoutId = `sidebar-flyout-${group.id}`;

            return (
              <div
                key={group.id}
                className="relative mt-2 pt-2 border-t border-slate-100 mb-1"
                onMouseEnter={() => {
                  if (!isCollapsedDesktop) return;
                  clearCloseTimer();
                  setFlyoutGroupId(group.id);
                }}
                onMouseLeave={() => {
                  if (!isCollapsedDesktop) return;
                  clearCloseTimer();
                  closeTimerRef.current = window.setTimeout(() => {
                    setFlyoutGroupId((curr) =>
                      curr === group.id && pinnedFlyoutGroupId !== group.id ? null : curr
                    );
                  }, 120);
                }}
                onBlur={(e) => {
                  if (!isCollapsedDesktop) return;
                  const next = e.relatedTarget as Node | null;
                  if (next && !e.currentTarget.contains(next)) {
                    setFlyoutGroupId((curr) => (curr === group.id ? null : curr));
                    setPinnedFlyoutGroupId((curr) => (curr === group.id ? null : curr));
                  }
                }}
              >
                <button
                  ref={(el) => {
                    groupButtonRefs.current[group.id] = el;
                  }}
                  type="button"
                  aria-expanded={isCollapsedDesktop ? isFlyoutOpen : expanded}
                  aria-controls={isCollapsedDesktop ? flyoutId : subgroupId}
                  aria-label={isCollapsedDesktop ? group.label : undefined}
                  title={group.label}
                  onFocus={() => {
                    if (!isCollapsedDesktop) return;
                    clearCloseTimer();
                    setFlyoutGroupId(group.id);
                  }}
                  onClick={() => {
                    if (!isCollapsedDesktop) {
                      onToggleGroup(group.id);
                      return;
                    }
                    if (pinnedFlyoutGroupId === group.id) {
                      setPinnedFlyoutGroupId(null);
                      setFlyoutGroupId(null);
                    } else {
                      setPinnedFlyoutGroupId(group.id);
                      setFlyoutGroupId(group.id);
                    }
                  }}
                  className={
                    isCollapsedDesktop
                      ? `w-full relative flex items-center justify-center p-2.5 rounded-lg text-xs font-semibold transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849] ${
                          groupContainsActive
                            ? 'bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf]'
                            : 'text-slate-700 hover:bg-slate-50 border border-transparent'
                        }`
                      : 'w-full flex items-center justify-between px-3 py-2 rounded-lg text-xs font-semibold text-slate-700 hover:bg-slate-50 transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]'
                  }
                >
                  {isCollapsedDesktop ? (
                    <>
                      <GroupIcon
                        className={`w-4 h-4 shrink-0 ${
                          groupContainsActive ? 'text-[#3da639]' : 'text-slate-500'
                        }`}
                      />
                      {groupBadgeCount > 0 && (
                        <span
                          aria-label={`${groupBadgeCount} notifications`}
                          className={`absolute -top-1 -right-1 min-w-[16px] h-4 px-1 inline-flex items-center justify-center rounded-full text-[9px] font-bold leading-none ${
                            groupContainsActive ? 'bg-[#52b847] text-white' : 'bg-red-500 text-white'
                          }`}
                        >
                          {groupBadgeCount > 99 ? '99+' : groupBadgeCount}
                        </span>
                      )}
                    </>
                  ) : (
                    <>
                      <span className="flex items-center gap-2.5 min-w-0">
                        <GroupIcon className="w-4 h-4 text-slate-500 shrink-0" />
                        <span className="truncate">{group.label}</span>
                      </span>
                      {expanded ? (
                        <ChevronDown className="w-3.5 h-3.5 text-slate-400 shrink-0" />
                      ) : (
                        <ChevronRight className="w-3.5 h-3.5 text-slate-400 shrink-0" />
                      )}
                    </>
                  )}
                </button>

                {/* Expanded Inline Subgroup */}
                {!isCollapsedDesktop && expanded && (
                  <div id={subgroupId} className="mt-0.5 pl-3 space-y-0.5">
                    {visibleItems.map((item) => renderNavItem(item))}
                  </div>
                )}

                {/* Collapsed Desktop Floating Flyout */}
                {isFlyoutOpen && (
                  <div
                    id={flyoutId}
                    role="region"
                    aria-label={group.label}
                    className={`hidden lg:block absolute left-full ${
                      group.label === 'Masters & Security' ? 'bottom-0' : 'top-0'
                    } ml-2 w-60 bg-white border border-slate-200 rounded-xl shadow-lg p-2 z-50 before:content-[''] before:absolute before:inset-y-0 before:-left-3 before:w-3`}
                  >
                    <div className="px-2.5 py-1.5 mb-1 border-b border-slate-100 text-xs font-bold text-slate-800 flex items-center gap-2">
                      <GroupIcon className="w-3.5 h-3.5 text-slate-500 shrink-0" />
                      <span className="truncate">{group.label}</span>
                    </div>
                    <div className="space-y-0.5">
                      {group.items.map((item) => renderNavItem(item))}
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </nav>

        {!isCollapsedDesktop && (
          <div className="shrink-0 px-3.5 py-2.5 border-t border-slate-100 bg-slate-50/70 flex items-center justify-between text-[11px]">
            <span className="inline-flex items-center gap-1.5 font-medium text-slate-600">
              <span className="relative flex h-2 w-2" aria-hidden="true">
                <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-[#4eb849] opacity-75" />
                <span className="relative inline-flex rounded-full h-2 w-2 bg-[#4eb849]" />
              </span>
              InspoAsset EOI
            </span>
            <span className="px-2 py-0.5 rounded-full bg-[#eaf7eb] text-[#2f8f2c] border border-[#cdeccf] font-semibold text-[10px]">
              v1.0.0
            </span>
          </div>
        )}
      </aside>
    </>
  );
};
