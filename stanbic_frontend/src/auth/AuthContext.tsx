import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import { api, AUTH_UNAUTHORIZED_EVENT, refreshAccessToken } from '../api';
import type { PageId } from '../navigation';
import {
  canRoleAccessPage,
  changeUserPassword,
  clearPendingMfaSession,
  clearSession,
  completePasswordReset,
  fetchSessionRefresh,
  loadPendingMfaSession,
  loadSecuritySettings,
  loadSession,
  loginWithCredentials,
  registerAccount,
  requestPasswordReset as requestPasswordResetService,
  saveSecuritySettings,
  saveSession,
  switchSessionTenant,
  updateProfileForSession,
  updateStoredUserFields,
  verifyMfaOtp,
  verifyUserPassword,
} from './authService';
import type {
  AuthActionResult,
  AuthSession,
  AuthUser,
  PasswordResetRequestResult,
  RegisterAccountInput,
  SecuritySettings,
  SubscriptionPlanId,
  UpdateProfileInput,
} from './authTypes';

const LOCK_STATE_STORAGE_KEY = 'stanbic_auth_locked_v1';

function readLockState(): boolean {
  try {
    return (
      typeof window !== 'undefined' &&
      window.sessionStorage.getItem(LOCK_STATE_STORAGE_KEY) === 'true'
    );
  } catch {
    return false;
  }
}

function writeLockState(locked: boolean): void {
  try {
    if (typeof window === 'undefined') return;
    if (locked) {
      window.sessionStorage.setItem(LOCK_STATE_STORAGE_KEY, 'true');
    } else {
      window.sessionStorage.removeItem(LOCK_STATE_STORAGE_KEY);
    }
  } catch {
    // Ignore storage access errors
  }
}

export interface AuthContextValue {
  session: AuthSession | null;
  user: AuthUser | null;
  isAuthenticated: boolean;
  isLocked: boolean;
  pendingMfa: boolean;
  pendingMfaEmail: string | null;
  securitySettings: SecuritySettings;
  canAccessPage: (page: PageId) => boolean;
  login: (
    email: string,
    password: string,
    rememberMe?: boolean,
  ) => Promise<AuthActionResult>;
  verifyOtp: (code: string) => Promise<AuthActionResult>;
  cancelMfa: () => void;
  register: (input: RegisterAccountInput) => Promise<AuthActionResult>;
  logout: () => void;
  lockSession: () => void;
  unlockSession: (password: string) => Promise<AuthActionResult>;
  changePassword: (
    currentPassword: string,
    newPassword: string,
  ) => Promise<AuthActionResult>;
  updatePlan: (planId: SubscriptionPlanId) => void;
  updateSecuritySettings: (partial: Partial<SecuritySettings>) => void;
  requestPasswordReset: (email: string) => Promise<PasswordResetRequestResult>;
  resetPassword: (
    email: string,
    code: string,
    newPassword: string,
  ) => Promise<AuthActionResult>;
  switchTenant: (orgId: string) => Promise<AuthActionResult>;
  updateProfile: (profile: UpdateProfileInput) => Promise<AuthActionResult>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const [session, setSession] = useState<AuthSession | null>(() => loadSession());
  const [pendingMfaSession, setPendingMfaSession] = useState<AuthSession | null>(
    () => loadPendingMfaSession(),
  );
  const [isLocked, setIsLocked] = useState<boolean>(() =>
    loadSession() ? readLockState() : false,
  );
  const [securitySettings, setSecuritySettings] = useState<SecuritySettings>(() =>
    loadSecuritySettings(),
  );

  const lastActivityRef = useRef<number>(Date.now());

  const isAuthenticated = Boolean(
    session && session.mfaVerified && session.expiresAt > Date.now(),
  );
  const pendingMfa = Boolean(pendingMfaSession) && !isAuthenticated;
  const user = isAuthenticated && session ? session.user : null;

  const logout = useCallback(() => {
    clearSession();
    clearPendingMfaSession();
    writeLockState(false);
    setSession(null);
    setPendingMfaSession(null);
    setIsLocked(false);
  }, []);

  const lockSession = useCallback(() => {
    if (!session || !session.mfaVerified) return;
    writeLockState(true);
    setIsLocked(true);
  }, [session]);

  const unlockSession = useCallback(
    async (password: string): Promise<AuthActionResult> => {
      if (!session) {
        return { ok: false, error: 'Session expired. Please sign in again.' };
      }
      if (session.expiresAt <= Date.now()) {
        logout();
        return { ok: false, error: 'Session expired. Please sign in again.' };
      }
      const res = await verifyUserPassword(session.user.email, password);
      if (res.ok) {
        lastActivityRef.current = Date.now();
        writeLockState(false);
        setIsLocked(false);
      }
      return res;
    },
    [logout, session],
  );

  const login = useCallback(
    async (
      email: string,
      password: string,
      rememberMe = false,
    ): Promise<AuthActionResult> => {
      const result = await loginWithCredentials(email, password, rememberMe);
      if (!result.ok) {
        return result;
      }
      if (result.mfaRequired && result.session) {
        setPendingMfaSession(result.session);
        setSession(null);
        writeLockState(false);
        setIsLocked(false);
        return result;
      }
      if (result.session) {
        lastActivityRef.current = Date.now();
        setPendingMfaSession(null);
        setSession(result.session);
        writeLockState(false);
        setIsLocked(false);
      }
      return result;
    },
    [],
  );

  const verifyOtp = useCallback(
    async (code: string): Promise<AuthActionResult> => {
      const result = await verifyMfaOtp(code, pendingMfaSession);
      if (result.ok && result.session) {
        lastActivityRef.current = Date.now();
        setPendingMfaSession(null);
        setSession(result.session);
        writeLockState(false);
        setIsLocked(false);
      }
      return result;
    },
    [pendingMfaSession],
  );

  const cancelMfa = useCallback(() => {
    clearPendingMfaSession();
    setPendingMfaSession(null);
  }, []);

  const register = useCallback(
    async (input: RegisterAccountInput): Promise<AuthActionResult> => {
      const result = await registerAccount(input);
      if (result.ok && result.session) {
        lastActivityRef.current = Date.now();
        setPendingMfaSession(null);
        setSession(result.session);
        writeLockState(false);
        setIsLocked(false);
      }
      return result;
    },
    [],
  );

  const changePassword = useCallback(
    async (
      currentPassword: string,
      newPassword: string,
    ): Promise<AuthActionResult> => {
      if (!session) {
        return { ok: false, error: 'You must be signed in to change your password.' };
      }
      const result = await changeUserPassword(
        session.user.email,
        currentPassword,
        newPassword,
      );
      if (result.ok && result.session) {
        setSession(result.session);
      }
      return result;
    },
    [session],
  );

  const updatePlan = useCallback(
    (planId: SubscriptionPlanId) => {
      if (!session) return;
      const updatedUser = updateStoredUserFields(session.user.email, { planId });
      const nextUser: AuthUser = updatedUser
        ? { ...session.user, ...updatedUser, planId }
        : { ...session.user, planId };
      const nextSession: AuthSession = {
        ...session,
        user: nextUser,
        tenant: session.tenant ? { ...session.tenant, plan: planId } : session.tenant,
      };
      saveSession(nextSession);
      setSession(nextSession);
      if (session.authMode === 'backend') {
        void api.updateTenantOrganization({ plan: planId }).catch(() => {
          // Non-fatal if offline or permission-restricted
        });
      }
    },
    [session],
  );

  const updateSecuritySettings = useCallback(
    (partial: Partial<SecuritySettings>) => {
      setSecuritySettings((prev) => {
        const next: SecuritySettings = { ...prev, ...partial };
        saveSecuritySettings(next);
        return next;
      });
      if (partial.enforceMfa !== undefined && session) {
        const updatedUser = updateStoredUserFields(session.user.email, {
          mfaEnabled: partial.enforceMfa,
        });
        const nextUser: AuthUser = updatedUser
          ? { ...session.user, ...updatedUser, mfaEnabled: partial.enforceMfa }
          : { ...session.user, mfaEnabled: partial.enforceMfa };
        const nextSession: AuthSession = { ...session, user: nextUser };
        saveSession(nextSession);
        setSession(nextSession);
        if (session.authMode === 'backend') {
          void api.updateMfaSetting(partial.enforceMfa).catch(() => {
            // Non-fatal if offline
          });
        }
      }
    },
    [session],
  );

  const requestPasswordReset = useCallback(
    async (email: string): Promise<PasswordResetRequestResult> => {
      return requestPasswordResetService(email);
    },
    [],
  );

  const resetPassword = useCallback(
    async (
      email: string,
      code: string,
      newPassword: string,
    ): Promise<AuthActionResult> => {
      return completePasswordReset(email, code, newPassword);
    },
    [],
  );

  const switchTenant = useCallback(
    async (orgId: string): Promise<AuthActionResult> => {
      if (!session) {
        return { ok: false, error: 'You must be signed in to switch tenants.' };
      }
      const res = await switchSessionTenant(session, orgId);
      if (res.ok && res.session) {
        setSession(res.session);
      }
      return res;
    },
    [session],
  );

  const updateProfile = useCallback(
    async (profile: UpdateProfileInput): Promise<AuthActionResult> => {
      if (!session) {
        return { ok: false, error: 'You must be signed in to update your profile.' };
      }
      const res = await updateProfileForSession(session, profile);
      if (res.ok && res.session) {
        setSession(res.session);
      }
      return res;
    },
    [session],
  );

  const refreshUser = useCallback(async (): Promise<void> => {
    if (!session) return;
    const updated = await fetchSessionRefresh(session);
    if (updated) {
      setSession(updated);
    }
  }, [session]);

  const canAccessPage = useCallback(
    (page: PageId): boolean => {
      if (!user) return false;
      return canRoleAccessPage(user.role, page);
    },
    [user],
  );

  // Track user activity and enforce session expiry + idle timeout lock
  useEffect(() => {
    if (!isAuthenticated || !session) return;

    const recordActivity = () => {
      const now = Date.now();
      if (now - lastActivityRef.current > 3000) {
        lastActivityRef.current = now;
      }
    };

    const checkSessionAndIdle = () => {
      const now = Date.now();
      if (session.expiresAt <= now) {
        logout();
        return;
      }
      const timeoutMs = securitySettings.sessionTimeoutMinutes * 60_000;
      if (!isLocked && timeoutMs > 0 && now - lastActivityRef.current >= timeoutMs) {
        lockSession();
      }
    };

    const activityEvents: Array<keyof WindowEventMap> = [
      'mousemove',
      'mousedown',
      'keydown',
      'touchstart',
      'scroll',
    ];

    if (!isLocked) {
      for (const evt of activityEvents) {
        window.addEventListener(evt, recordActivity, { passive: true });
      }
    }

    const handleVisibilityChange = () => {
      if (document.visibilityState === 'visible') {
        checkSessionAndIdle();
      }
    };
    document.addEventListener('visibilitychange', handleVisibilityChange);

    const intervalId = window.setInterval(checkSessionAndIdle, 10_000);

    return () => {
      for (const evt of activityEvents) {
        window.removeEventListener(evt, recordActivity);
      }
      document.removeEventListener('visibilitychange', handleVisibilityChange);
      window.clearInterval(intervalId);
    };
  }, [
    isAuthenticated,
    isLocked,
    lockSession,
    logout,
    securitySettings.sessionTimeoutMinutes,
    session,
  ]);

  // Background periodic JWT refresh (FuelBee tokenRefreshService pattern)
  useEffect(() => {
    if (!isAuthenticated || session?.authMode !== 'backend' || !session.refreshToken) {
      return;
    }

    const checkAndRefresh = async () => {
      const current = loadSession();
      if (!current || !current.refreshToken) return;
      if (current.expiresAt - Date.now() <= 60_000) {
        const refreshed = await refreshAccessToken();
        if (refreshed) {
          const updated = loadSession();
          if (updated) setSession(updated);
        } else {
          logout();
        }
      }
    };

    const intervalId = window.setInterval(() => {
      void checkAndRefresh();
    }, 60_000);

    return () => window.clearInterval(intervalId);
  }, [isAuthenticated, logout, session?.authMode, session?.refreshToken]);

  // Clear expired/revoked backend session when api.ts receives HTTP 401
  useEffect(() => {
    const handleUnauthorized = () => {
      if (session?.authMode === 'backend') {
        logout();
      }
    };
    window.addEventListener(AUTH_UNAUTHORIZED_EVENT, handleUnauthorized);
    return () => window.removeEventListener(AUTH_UNAUTHORIZED_EVENT, handleUnauthorized);
  }, [logout, session?.authMode]);

  // Sync sign-out across browser tabs when localStorage session is cleared
  useEffect(() => {
    const handleStorage = (event: StorageEvent) => {
      if (event.key === 'stanbic_auth_session_v1' && event.newValue === null) {
        const active = loadSession();
        if (!active) {
          setSession(null);
          setIsLocked(false);
          writeLockState(false);
        }
      }
    };
    window.addEventListener('storage', handleStorage);
    return () => window.removeEventListener('storage', handleStorage);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      session,
      user,
      isAuthenticated,
      isLocked,
      pendingMfa,
      pendingMfaEmail: pendingMfaSession?.user.email ?? null,
      securitySettings,
      canAccessPage,
      login,
      verifyOtp,
      cancelMfa,
      register,
      logout,
      lockSession,
      unlockSession,
      changePassword,
      updatePlan,
      updateSecuritySettings,
      requestPasswordReset,
      resetPassword,
      switchTenant,
      updateProfile,
      refreshUser,
    }),
    [
      session,
      user,
      isAuthenticated,
      isLocked,
      pendingMfa,
      pendingMfaSession,
      securitySettings,
      canAccessPage,
      login,
      verifyOtp,
      cancelMfa,
      register,
      logout,
      lockSession,
      unlockSession,
      changePassword,
      updatePlan,
      updateSecuritySettings,
      requestPasswordReset,
      resetPassword,
      switchTenant,
      updateProfile,
      refreshUser,
    ],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
