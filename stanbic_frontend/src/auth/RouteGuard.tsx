import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  Eye,
  EyeOff,
  Lock,
  LogOut,
  ShieldAlert,
  ShieldCheck,
} from 'lucide-react';

export interface RouteGuardProps {
  isAllowed: boolean;
  isAuthenticated: boolean;
  isLocked: boolean;
  onRedirectToLogin: () => void;
  onUnlock: (
    password: string,
  ) =>
    | Promise<{ ok: boolean; error?: string } | boolean | void>
    | { ok: boolean; error?: string }
    | boolean
    | void;
  onGoHome: () => void;
  onLogout?: () => void;
  userEmail?: string;
  userName?: string;
  userRoleLabel?: string;
  pageLabel?: string;
  children: React.ReactNode;
}

export const RouteGuard: React.FC<RouteGuardProps> = ({
  isAllowed,
  isAuthenticated,
  isLocked,
  onRedirectToLogin,
  onUnlock,
  onGoHome,
  onLogout,
  userEmail,
  userName,
  userRoleLabel,
  pageLabel,
  children,
}) => {
  const [unlockPassword, setUnlockPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [unlockError, setUnlockError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!isAuthenticated) {
      onRedirectToLogin();
    }
  }, [isAuthenticated, onRedirectToLogin]);

  useEffect(() => {
    if (!isLocked) {
      setUnlockPassword('');
      setUnlockError(null);
      setShowPassword(false);
    }
  }, [isLocked]);

  if (!isAuthenticated) {
    return (
      <div
        role="status"
        aria-live="polite"
        className="flex items-center justify-center min-h-[360px] p-6"
      >
        <div className="max-w-md w-full bg-white border border-slate-200 rounded-2xl p-6 shadow-sm text-center space-y-4">
          <div className="w-12 h-12 rounded-xl bg-[#eaf7eb] border border-[#cdeccf] flex items-center justify-center mx-auto">
            <Lock className="w-6 h-6 text-[#4eb849]" aria-hidden="true" />
          </div>
          <div className="space-y-1">
            <h2 className="text-base font-bold text-slate-900">
              Authentication Required
            </h2>
            <p className="text-xs text-slate-600">
              Your session is not active or has expired. Redirecting to sign in.
            </p>
          </div>
          <button
            type="button"
            onClick={onRedirectToLogin}
            className="inline-flex items-center justify-center px-4 py-2 rounded-lg bg-[#4eb849] hover:bg-[#3da639] text-white text-xs font-semibold transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]"
          >
            Go to Sign In
          </button>
        </div>
      </div>
    );
  }

  if (isLocked) {
    const handleUnlockSubmit = async (e: React.FormEvent) => {
      e.preventDefault();
      if (!unlockPassword.trim()) {
        setUnlockError('Enter your password to unlock this session.');
        return;
      }
      setSubmitting(true);
      setUnlockError(null);
      try {
        const result = await onUnlock(unlockPassword);
        if (result === false) {
          setUnlockError('Incorrect password. Please try again.');
        } else if (
          result &&
          typeof result === 'object' &&
          'ok' in result &&
          !result.ok
        ) {
          setUnlockError(result.error || 'Incorrect password. Please try again.');
        } else {
          setUnlockPassword('');
        }
      } catch (err) {
        setUnlockError(
          err instanceof Error ? err.message : 'Unable to unlock session.',
        );
      } finally {
        setSubmitting(false);
      }
    };

    const handleSignOut = () => {
      if (onLogout) {
        onLogout();
      } else {
        onRedirectToLogin();
      }
    };

    return (
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="route-guard-lock-title"
        className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4"
      >
        <div className="max-w-md w-full bg-white border border-slate-200 rounded-2xl shadow-2xl p-6 space-y-5">
          <div className="flex items-start gap-3">
            <div className="w-11 h-11 rounded-xl bg-[#eaf7eb] border border-[#cdeccf] flex items-center justify-center shrink-0">
              <Lock className="w-5 h-5 text-[#3da639]" aria-hidden="true" />
            </div>
            <div className="min-w-0">
              <h2
                id="route-guard-lock-title"
                className="text-base font-bold text-slate-900"
              >
                Session Locked
              </h2>
              <p className="text-xs text-slate-600 mt-0.5">
                For Stanbic security compliance, your session was locked due to
                inactivity or manual lock.
              </p>
            </div>
          </div>

          {(userName || userEmail) && (
            <div className="p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between gap-2 text-xs">
              <div className="min-w-0">
                {userName && (
                  <div className="font-semibold text-slate-800 truncate">
                    {userName}
                  </div>
                )}
                {userEmail && (
                  <div className="text-slate-500 truncate">{userEmail}</div>
                )}
              </div>
              {userRoleLabel && (
                <span className="px-2 py-0.5 rounded-full bg-[#eaf7eb] text-[#3da639] border border-[#cdeccf] text-[10px] font-semibold shrink-0">
                  {userRoleLabel}
                </span>
              )}
            </div>
          )}

          <form onSubmit={handleUnlockSubmit} className="space-y-4">
            <div>
              <label
                htmlFor="session-unlock-password"
                className="block text-xs font-semibold text-slate-700 mb-1.5"
              >
                Account Password
              </label>
              <div className="relative">
                <input
                  id="session-unlock-password"
                  type={showPassword ? 'text' : 'password'}
                  autoFocus
                  autoComplete="current-password"
                  value={unlockPassword}
                  onChange={(e) => setUnlockPassword(e.target.value)}
                  placeholder="Enter password to resume"
                  className="w-full border border-slate-300 rounded-lg px-3 py-2 pr-10 text-sm text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((prev) => !prev)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  className="absolute inset-y-0 right-0 px-2.5 flex items-center text-slate-400 hover:text-slate-600"
                >
                  {showPassword ? (
                    <EyeOff className="w-4 h-4" aria-hidden="true" />
                  ) : (
                    <Eye className="w-4 h-4" aria-hidden="true" />
                  )}
                </button>
              </div>
            </div>

            {unlockError && (
              <div
                role="alert"
                className="p-2.5 rounded-lg bg-red-50 border border-red-200 text-xs text-red-700 font-medium"
              >
                {unlockError}
              </div>
            )}

            <div className="flex items-center gap-2.5 pt-1">
              <button
                type="submit"
                disabled={submitting}
                className="flex-1 inline-flex items-center justify-center gap-1.5 px-4 py-2.5 rounded-lg bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-white text-xs font-semibold transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]"
              >
                <ShieldCheck className="w-4 h-4" aria-hidden="true" />
                {submitting ? 'Verifying...' : 'Unlock Session'}
              </button>
              <button
                type="button"
                onClick={handleSignOut}
                className="inline-flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-slate-400"
              >
                <LogOut className="w-3.5 h-3.5" aria-hidden="true" />
                Sign Out
              </button>
            </div>
          </form>
        </div>
      </div>
    );
  }

  if (!isAllowed) {
    return (
      <div
        role="region"
        aria-labelledby="route-guard-rbac-title"
        className="flex items-center justify-center min-h-[380px] p-6"
      >
        <div className="max-w-lg w-full bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-4">
          <div className="flex items-start gap-3.5">
            <div className="w-11 h-11 rounded-xl bg-amber-50 border border-amber-200 flex items-center justify-center shrink-0">
              <ShieldAlert
                className="w-5 h-5 text-amber-600"
                aria-hidden="true"
              />
            </div>
            <div className="space-y-1">
              <h2
                id="route-guard-rbac-title"
                className="text-base font-bold text-slate-900"
              >
                Access Restricted (RBAC)
              </h2>
              <p className="text-xs text-slate-600 leading-relaxed">
                {pageLabel ? (
                  <>
                    Your current role does not have permission to open{' '}
                    <span className="font-semibold text-slate-800">
                      {pageLabel}
                    </span>
                    .
                  </>
                ) : (
                  'Your current role does not have permission to access this module.'
                )}{' '}
                Contact a Stanbic System Administrator if you require elevated
                access.
              </p>
            </div>
          </div>

          {userRoleLabel && (
            <div className="px-3 py-2 rounded-lg bg-slate-50 border border-slate-200 text-xs text-slate-600 flex items-center justify-between">
              <span>Assigned Role</span>
              <span className="font-semibold text-slate-800">
                {userRoleLabel}
              </span>
            </div>
          )}

          <div className="flex items-center justify-end pt-1">
            <button
              type="button"
              onClick={onGoHome}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-[#4eb849] hover:bg-[#3da639] text-white text-xs font-semibold transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#4eb849]"
            >
              <ArrowLeft className="w-3.5 h-3.5" aria-hidden="true" />
              Return to Dashboard
            </button>
          </div>
        </div>
      </div>
    );
  }

  return <>{children}</>;
};
