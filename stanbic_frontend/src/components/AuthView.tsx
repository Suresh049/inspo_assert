import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Building2,
  Check,
  CheckCircle2,
  Clock,
  Eye,
  EyeOff,
  KeyRound,
  Lock,
  Mail,
  Radio,
  Shield,
  ShieldCheck,
  Sparkles,
  User,
  UserCheck,
} from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import {
  DEMO_ACCOUNTS,
  DEMO_OTP_CODE,
  SUBSCRIPTION_PLANS,
  getLockoutStatus,
} from '../auth/authService';
import type { LockoutStatus, SubscriptionPlanId } from '../auth/authTypes';

export type AuthMode = 'login' | 'register' | 'forgot';

export interface AuthViewProps {
  initialMode?: AuthMode;
  onSuccess?: () => void;
  onNavigateMode?: (mode: AuthMode) => void;
}

interface PasswordStrength {
  score: number; // 0..4
  label: string;
  barClass: string;
  textClass: string;
  checks: {
    length: boolean;
    upperLower: boolean;
    number: boolean;
    special: boolean;
  };
}

const PLAN_ORDER: SubscriptionPlanId[] = ['TRIAL', 'STANDARD', 'ENTERPRISE'];

const SHORT_ROLE_LABELS: Record<string, string> = {
  SYSTEM_ADMIN: 'Admin',
  SECURITY_OPS: 'SecOps',
  AUDIT_OFFICER: 'Audit',
  FACILITIES_MANAGER: 'Facilities',
};

function evaluatePasswordStrength(password: string, minLen: number): PasswordStrength {
  const length = password.length >= minLen;
  const upperLower = /[a-z]/.test(password) && /[A-Z]/.test(password);
  const number = /\d/.test(password);
  const special = /[^A-Za-z0-9]/.test(password);

  const score = [length, upperLower, number, special].filter(Boolean).length;

  if (!password) {
    return {
      score: 0,
      label: 'Enter a password',
      barClass: 'bg-slate-200',
      textClass: 'text-slate-500',
      checks: { length, upperLower, number, special },
    };
  }
  if (score <= 1) {
    return {
      score: 1,
      label: 'Weak',
      barClass: 'bg-red-500',
      textClass: 'text-red-600',
      checks: { length, upperLower, number, special },
    };
  }
  if (score === 2) {
    return {
      score: 2,
      label: 'Fair',
      barClass: 'bg-amber-500',
      textClass: 'text-amber-600',
      checks: { length, upperLower, number, special },
    };
  }
  if (score === 3) {
    return {
      score: 3,
      label: 'Good',
      barClass: 'bg-[#72c052]',
      textClass: 'text-[#3da639]',
      checks: { length, upperLower, number, special },
    };
  }
  return {
    score: 4,
    label: 'Strong',
    barClass: 'bg-[#4eb849]',
    textClass: 'text-[#3da639]',
    checks: { length, upperLower, number, special },
  };
}

export const AuthView: React.FC<AuthViewProps> = ({
  initialMode = 'login',
  onSuccess,
  onNavigateMode,
}) => {
  const {
    login,
    verifyOtp,
    cancelMfa,
    register,
    requestPasswordReset,
    resetPassword,
    pendingMfa,
    pendingMfaEmail,
    securitySettings,
  } = useAuth();

  const [mode, setMode] = useState<AuthMode>(initialMode);

  // Sign In state
  const [loginEmail, setLoginEmail] = useState('admin@stanbic.co.bw');
  const [loginPassword, setLoginPassword] = useState('Stanbic@2026');
  const [rememberMe, setRememberMe] = useState(true);
  const [showLoginPassword, setShowLoginPassword] = useState(false);
  const [selectedDemoEmail, setSelectedDemoEmail] = useState<string>('admin@stanbic.co.bw');
  const [lockout, setLockout] = useState<LockoutStatus>(() =>
    getLockoutStatus('admin@stanbic.co.bw'),
  );

  // 2FA / OTP state
  const [otpCode, setOtpCode] = useState('');

  // Sign Up state
  const [orgName, setOrgName] = useState('');
  const [fullName, setFullName] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [regPassword, setRegPassword] = useState('');
  const [showRegPassword, setShowRegPassword] = useState(false);
  const [selectedPlanId, setSelectedPlanId] = useState<SubscriptionPlanId>('TRIAL');
  const [acceptedTerms, setAcceptedTerms] = useState(false);

  // Forgot / Reset state
  const [forgotStep, setForgotStep] = useState<'request' | 'reset' | 'done'>('request');
  const [resetEmail, setResetEmail] = useState('');
  const [resetCode, setResetCode] = useState('');
  const [resetNewPassword, setResetNewPassword] = useState('');
  const [resetConfirmPassword, setResetConfirmPassword] = useState('');
  const [showResetPassword, setShowResetPassword] = useState(false);
  const [resetDemoHint, setResetDemoHint] = useState<string | null>(null);

  // Shared submission & error feedback
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    setMode(initialMode);
    setErrorMsg(null);
    setFieldErrors({});
    if (initialMode === 'forgot') {
      setForgotStep('request');
    }
  }, [initialMode]);

  // Refresh brute-force lockout status when loginEmail changes or countdown ticks
  useEffect(() => {
    const syncLockout = () => {
      setLockout(getLockoutStatus(loginEmail));
    };
    syncLockout();
    const timer = window.setInterval(syncLockout, 1000);
    return () => window.clearInterval(timer);
  }, [loginEmail]);

  const regStrength = useMemo(
    () => evaluatePasswordStrength(regPassword, securitySettings.minPasswordLength),
    [regPassword, securitySettings.minPasswordLength],
  );

  const resetStrength = useMemo(
    () => evaluatePasswordStrength(resetNewPassword, securitySettings.minPasswordLength),
    [resetNewPassword, securitySettings.minPasswordLength],
  );

  const switchMode = (nextMode: AuthMode) => {
    setMode(nextMode);
    setErrorMsg(null);
    setFieldErrors({});
    if (nextMode === 'forgot') {
      setForgotStep('request');
      setResetEmail(loginEmail);
      setResetCode('');
      setResetNewPassword('');
      setResetConfirmPassword('');
      setResetDemoHint(null);
    }
    onNavigateMode?.(nextMode);
  };

  const handleQuickFill = (email: string, passwordHint: string) => {
    setLoginEmail(email);
    setLoginPassword(passwordHint);
    setSelectedDemoEmail(email);
    setErrorMsg(null);
    setFieldErrors({});
    setLockout(getLockoutStatus(email));
  };

  const handleLoginSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    const errors: Record<string, string> = {};

    if (!loginEmail.trim()) {
      errors.loginEmail = 'Corporate email address is required.';
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(loginEmail.trim())) {
      errors.loginEmail = 'Please enter a valid email address.';
    }
    if (!loginPassword) {
      errors.loginPassword = 'Password is required.';
    }

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      const result = await login(loginEmail, loginPassword, rememberMe);
      setLockout(getLockoutStatus(loginEmail));
      if (!result.ok) {
        setErrorMsg(result.error ?? 'Unable to sign in.');
        return;
      }
      if (result.mfaRequired) {
        setOtpCode('');
        return;
      }
      onSuccess?.();
    } finally {
      setSubmitting(false);
    }
  };

  const handleOtpSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    const trimmed = otpCode.trim();
    if (!/^\d{6}$/.test(trimmed)) {
      setFieldErrors({ otpCode: `Enter the 6-digit verification code (demo: ${DEMO_OTP_CODE}).` });
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      const result = await verifyOtp(trimmed);
      if (!result.ok) {
        setErrorMsg(result.error ?? 'Verification failed.');
        return;
      }
      onSuccess?.();
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegisterSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    const errors: Record<string, string> = {};

    if (orgName.trim().length < 2) {
      errors.orgName = 'Organization name must be at least 2 characters.';
    }
    if (fullName.trim().length < 2) {
      errors.fullName = 'Full name is required.';
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(regEmail.trim())) {
      errors.regEmail = 'Please enter a valid corporate email address.';
    }
    if (regPassword.length < securitySettings.minPasswordLength) {
      errors.regPassword = `Password must be at least ${securitySettings.minPasswordLength} characters.`;
    }
    if (!acceptedTerms) {
      errors.acceptedTerms = 'Please accept the Terms of Service and Privacy Policy to continue.';
    }

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      const result = await register({
        orgName,
        fullName,
        email: regEmail,
        password: regPassword,
        planId: selectedPlanId,
      });
      if (!result.ok) {
        setErrorMsg(result.error ?? 'Registration failed.');
        return;
      }
      onSuccess?.();
    } finally {
      setSubmitting(false);
    }
  };

  const handleForgotRequest = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(resetEmail.trim())) {
      setFieldErrors({ resetEmail: 'Please enter a valid corporate email address.' });
      return;
    }
    setFieldErrors({});
    setSubmitting(true);
    try {
      const result = await requestPasswordReset(resetEmail);
      if (!result.ok) {
        setErrorMsg(result.error ?? 'Could not send verification code.');
        return;
      }
      setResetDemoHint(result.demoCode ?? DEMO_OTP_CODE);
      setForgotStep('reset');
    } finally {
      setSubmitting(false);
    }
  };

  const handleForgotResetSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    const errors: Record<string, string> = {};

    if (!/^\d{6}$/.test(resetCode.trim())) {
      errors.resetCode = `Enter the 6-digit verification code (demo: ${DEMO_OTP_CODE}).`;
    }
    if (resetNewPassword.length < securitySettings.minPasswordLength) {
      errors.resetNewPassword = `New password must be at least ${securitySettings.minPasswordLength} characters.`;
    }
    if (resetNewPassword !== resetConfirmPassword) {
      errors.resetConfirmPassword = 'Passwords do not match.';
    }

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      const result = await resetPassword(resetEmail, resetCode, resetNewPassword);
      if (!result.ok) {
        setErrorMsg(result.error ?? 'Password reset failed.');
        return;
      }
      setLoginEmail(resetEmail.trim());
      setLoginPassword('');
      setForgotStep('done');
    } finally {
      setSubmitting(false);
    }
  };

  const selectedDemoAccount = DEMO_ACCOUNTS.find((d) => d.email === selectedDemoEmail);

  return (
    <div className="min-h-screen w-full flex flex-col lg:flex-row bg-white text-slate-900">
      {/* Left Hero Panel (InspoAsset split-screen grid style) */}
      <section
        aria-label="Platform Overview"
        className="relative lg:w-[54%] flex flex-col justify-between px-6 py-8 sm:px-12 lg:px-14 lg:py-12 bg-[#f5fbf5] border-b lg:border-b-0 lg:border-r border-slate-200 overflow-hidden"
      >
        {/* Subtle InspoAsset grid backdrop */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 opacity-60"
          style={{
            backgroundImage:
              'linear-gradient(to right, rgba(78, 184, 73, 0.10) 1px, transparent 1px), linear-gradient(to bottom, rgba(78, 184, 73, 0.10) 1px, transparent 1px)',
            backgroundSize: '24px 24px',
          }}
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -bottom-24 -right-24 w-80 h-80 rounded-full bg-[#4eb849]/10 blur-3xl animate-pulse"
          style={{ animationDuration: '5s' }}
        />
        {/* Subtle RFID/BLE radar rings */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -top-20 -right-20 w-72 h-72 rounded-full border border-[#4eb849]/15 animate-ping"
          style={{ animationDuration: '6s' }}
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -top-10 -right-10 w-52 h-52 rounded-full border border-[#4eb849]/10"
        />

        {/* Brand Header */}
        <div className="relative z-10 flex items-center gap-3.5">
          <div
            className="w-11 h-11 rounded-xl bg-white border border-slate-200/90 flex items-center justify-center shadow-sm shrink-0"
            aria-hidden="true"
          >
            <svg
              viewBox="0 0 36 36"
              fill="none"
              className="w-8 h-8"
              xmlns="http://www.w3.org/2000/svg"
            >
              <defs>
                <linearGradient id="inspoShieldLeft" x1="6" y1="4" x2="18" y2="32" gradientUnits="userSpaceOnUse">
                  <stop offset="0%" stopColor="#72c052" />
                  <stop offset="100%" stopColor="#4eb849" />
                </linearGradient>
                <linearGradient id="inspoShieldRight" x1="18" y1="4" x2="30" y2="32" gradientUnits="userSpaceOnUse">
                  <stop offset="0%" stopColor="#4eb849" />
                  <stop offset="100%" stopColor="#2f8f2c" />
                </linearGradient>
              </defs>
              {/* Two-tone faceted shield for depth */}
              <path
                d="M18 3L6 8.2V16.6C6 24.3 11.1 31.1 18 33V3Z"
                fill="url(#inspoShieldLeft)"
              />
              <path
                d="M18 3L30 8.2V16.6C30 24.3 24.9 31.1 18 33V3Z"
                fill="url(#inspoShieldRight)"
              />
              {/* Crisp inner shield rim */}
              <path
                d="M18 5.2L8.2 9.4V16.5C8.2 22.8 12.4 28.4 18 30.2C23.6 28.4 27.8 22.8 27.8 16.5V9.4L18 5.2Z"
                stroke="white"
                strokeOpacity="0.28"
                strokeWidth="1"
              />
              {/* Geometric "A" monogram with integrated telemetry node */}
              <path
                d="M12.4 23.8L18 10.6L23.6 23.8"
                stroke="white"
                strokeWidth="2.6"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
              <path
                d="M14.3 19.6H21.7"
                stroke="white"
                strokeWidth="2.4"
                strokeLinecap="round"
              />
              <circle cx="18" cy="10.6" r="1.5" fill="white" />
            </svg>
          </div>
          <div>
            <div className="text-sm font-bold tracking-wider uppercase text-slate-900">
              Stanbic Bank Botswana
            </div>
            <div className="text-[11px] font-semibold text-[#3da639]">
              InspoAsset EOI • Live Fixed Asset Monitor
            </div>
          </div>
        </div>

        {/* Core Hero Copy */}
        <div className="relative z-10 my-8 lg:my-auto max-w-xl">
          <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-semibold bg-[#eaf7eb] text-[#2f8f2c] border border-[#cdeccf] mb-5 shadow-2xs">
            <span className="relative flex h-2 w-2" aria-hidden="true">
              <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-[#4eb849] opacity-75" />
              <span className="relative inline-flex rounded-full h-2 w-2 bg-[#4eb849]" />
            </span>
            <ShieldCheck className="w-3.5 h-3.5 shrink-0" aria-hidden="true" />
            <span>Fixed Asset Security • Real-Time RFID/BLE Telemetry</span>
          </span>

          <h1 className="text-2xl sm:text-3xl lg:text-[36px] font-bold tracking-tight text-slate-900 leading-[1.15] mb-4">
            Manage and Track Your Fixed Assets{' '}
            <span className="text-[#3da639]">in Real Time</span>
          </h1>

          <p className="text-sm sm:text-[15px] text-slate-600 leading-relaxed mb-6">
            Gain continuous branch-to-HQ visibility across tagged IT equipment, vaults, and
            facilities with automated exit-gate security alerts, register reconciliation, and
            7-year audit governance.
          </p>

          <ul className="grid grid-cols-1 sm:grid-cols-3 gap-2.5 mb-8" aria-label="Security and trial highlights">
            {[
              '14-Day Free Trial',
              'Role-Based Access',
              'No Credit Card',
            ].map((highlight) => (
              <li
                key={highlight}
                className="flex items-center gap-2 text-xs font-semibold text-slate-700 bg-white/90 border border-slate-200/90 rounded-lg px-3 py-2 shadow-2xs transition-all duration-200 hover:-translate-y-0.5 hover:border-[#4eb849]/40 hover:shadow-sm"
              >
                <span className="w-4 h-4 rounded-full bg-[#eaf7eb] text-[#4eb849] flex items-center justify-center shrink-0">
                  <Check className="w-2.5 h-2.5" aria-hidden="true" />
                </span>
                <span className="truncate">{highlight}</span>
              </li>
            ))}
          </ul>

          {/* Bank Asset Monitoring & Telemetry Showcase */}
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <div className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                Live Banking Asset Telemetry
              </div>
              <span className="inline-flex items-center gap-1.5 text-[11px] font-semibold text-[#3da639]">
                <span className="relative flex h-2 w-2" aria-hidden="true">
                  <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-[#4eb849] opacity-75" />
                  <span className="relative inline-flex rounded-full h-2 w-2 bg-[#4eb849]" />
                </span>
                All Gateways Online
              </span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              {/* Card 1: Branch Vaults */}
              <div className="group rounded-xl p-3.5 bg-white/95 border border-slate-200/90 shadow-2xs transition-all duration-200 hover:-translate-y-0.5 hover:border-[#4eb849]/50 hover:shadow-sm">
                <div className="flex items-center justify-between mb-2.5">
                  <div className="w-8 h-8 rounded-lg bg-[#eaf7eb] text-[#3da639] flex items-center justify-center">
                    <Building2 className="w-4 h-4 transition-transform duration-300 group-hover:scale-110" aria-hidden="true" />
                  </div>
                  <span className="text-[10px] font-bold uppercase tracking-wide px-2 py-0.5 rounded-full bg-[#eaf7eb] text-[#2f8f2c]">
                    Secured
                  </span>
                </div>
                <div className="text-[13px] font-bold text-slate-900 mb-0.5">
                  Branch Vaults
                </div>
                <div className="text-[11px] text-slate-500">
                  Continuous perimeter &amp; seal telemetry
                </div>
              </div>

              {/* Card 2: IT & ATM Fleet */}
              <div className="group rounded-xl p-3.5 bg-white/95 border border-slate-200/90 shadow-2xs transition-all duration-200 hover:-translate-y-0.5 hover:border-[#4eb849]/50 hover:shadow-sm">
                <div className="flex items-center justify-between mb-2.5">
                  <div className="relative w-8 h-8 rounded-lg bg-[#eaf7eb] text-[#3da639] flex items-center justify-center">
                    <Radio className="w-4 h-4 animate-pulse" aria-hidden="true" />
                  </div>
                  <span className="text-[10px] font-bold uppercase tracking-wide px-2 py-0.5 rounded-full bg-[#eaf7eb] text-[#2f8f2c]">
                    RFID / BLE
                  </span>
                </div>
                <div className="text-[13px] font-bold text-slate-900 mb-0.5">
                  IT &amp; ATM Fleet
                </div>
                <div className="text-[11px] text-slate-500">
                  Real-time zone &amp; custody tracking
                </div>
              </div>

              {/* Card 3: Exit-Gate & Audit */}
              <div className="group rounded-xl p-3.5 bg-white/95 border border-slate-200/90 shadow-2xs transition-all duration-200 hover:-translate-y-0.5 hover:border-[#4eb849]/50 hover:shadow-sm">
                <div className="flex items-center justify-between mb-2.5">
                  <div className="w-8 h-8 rounded-lg bg-[#eaf7eb] text-[#3da639] flex items-center justify-center">
                    <ShieldCheck className="w-4 h-4 transition-transform duration-300 group-hover:scale-110" aria-hidden="true" />
                  </div>
                  <span className="text-[10px] font-bold uppercase tracking-wide px-2 py-0.5 rounded-full bg-[#eaf7eb] text-[#2f8f2c]">
                    7-Yr Audit
                  </span>
                </div>
                <div className="text-[13px] font-bold text-slate-900 mb-0.5">
                  Exit-Gate Guard
                </div>
                <div className="text-[11px] text-slate-500">
                  Automated alerts &amp; reconciliation
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Hero Footer */}
        <div className="relative z-10 hidden lg:flex items-center justify-between text-[11px] text-slate-500 pt-4 border-t border-slate-200/80">
          <span>TLS 1.3 / WSS Transport • Actor-Attributed Audit Trail</span>
          <span>Powered by InspoAsset / Asatrax</span>
        </div>
      </section>

      {/* Right Auth Panel */}
      <section
        aria-label="Authentication Form"
        className="lg:w-[46%] flex flex-col justify-center px-6 py-8 sm:px-10 lg:px-14 bg-white"
      >
        <div className="w-full max-w-[460px] mx-auto">
          {/* 2FA / OTP Step */}
          {pendingMfa ? (
            <div className="space-y-5">
              <div>
                <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#3da639] mb-2">
                  <KeyRound className="w-4 h-4" aria-hidden="true" />
                  Step 2 of 2 • Multi-Factor Verification
                </span>
                <h2 className="text-2xl font-bold text-slate-900">
                  Verify Your Identity
                </h2>
                <p className="text-xs text-slate-600 mt-1">
                  Enter the 6-digit one-time passcode for{' '}
                  <strong className="text-slate-900">
                    {pendingMfaEmail ?? 'your account'}
                  </strong>
                  .
                </p>
              </div>

              <div className="flex items-center justify-between gap-3 p-3 rounded-xl bg-[#eaf7eb] border border-[#cdeccf] text-xs">
                <div className="text-slate-700">
                  Demo OTP Code:{' '}
                  <code className="font-mono font-bold text-[#3da639] bg-white/80 px-1.5 py-0.5 rounded">
                    {DEMO_OTP_CODE}
                  </code>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    setOtpCode(DEMO_OTP_CODE);
                    setFieldErrors({});
                    setErrorMsg(null);
                  }}
                  className="px-2.5 py-1 rounded-md text-[11px] font-semibold bg-[#4eb849] text-white hover:bg-[#3da639] transition-colors shrink-0"
                >
                  Fill {DEMO_OTP_CODE}
                </button>
              </div>

              {errorMsg && (
                <div
                  role="alert"
                  className="flex items-start gap-2 p-3 rounded-lg bg-red-50 border border-red-200 text-xs text-red-700"
                >
                  <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
                  <span>{errorMsg}</span>
                </div>
              )}

              <form onSubmit={handleOtpSubmit} className="space-y-4" noValidate>
                <div>
                  <label
                    htmlFor="auth-otp-input"
                    className="block text-xs font-semibold text-slate-700 mb-1.5"
                  >
                    6-Digit Verification Code
                  </label>
                  <input
                    id="auth-otp-input"
                    type="text"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    maxLength={6}
                    autoFocus
                    value={otpCode}
                    onChange={(e) => setOtpCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                    placeholder="••••••"
                    aria-invalid={Boolean(fieldErrors.otpCode)}
                    className="w-full text-center font-mono text-2xl tracking-[0.5em] py-3 px-4 rounded-xl border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                  />
                  {fieldErrors.otpCode && (
                    <p className="mt-1.5 text-xs text-red-600" role="alert">
                      {fieldErrors.otpCode}
                    </p>
                  )}
                </div>

                <button
                  type="submit"
                  disabled={submitting}
                  className="w-full py-2.5 px-4 rounded-xl bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-white text-sm font-semibold shadow-sm transition-colors cursor-pointer"
                >
                  {submitting ? 'Verifying...' : 'Verify & Continue'}
                </button>

                <button
                  type="button"
                  onClick={() => {
                    cancelMfa();
                    setOtpCode('');
                    setErrorMsg(null);
                    setFieldErrors({});
                  }}
                  className="w-full inline-flex items-center justify-center gap-1.5 py-2 text-xs font-semibold text-slate-600 hover:text-slate-900 transition-colors"
                >
                  <ArrowLeft className="w-3.5 h-3.5" aria-hidden="true" />
                  Cancel & Back to Sign In
                </button>
              </form>
            </div>
          ) : (
            <>
              {/* Mode Tabs for Login / Register */}
              {mode !== 'forgot' && (
                <div
                  role="tablist"
                  aria-label="Authentication mode"
                  className="grid grid-cols-2 p-1 rounded-xl bg-slate-100 border border-slate-200 mb-6"
                >
                  <button
                    type="button"
                    role="tab"
                    aria-selected={mode === 'login'}
                    onClick={() => switchMode('login')}
                    className={`py-2 px-3 rounded-lg text-xs font-semibold transition-all cursor-pointer ${
                      mode === 'login'
                        ? 'bg-white text-[#3da639] shadow-xs'
                        : 'text-slate-600 hover:text-slate-900'
                    }`}
                  >
                    Sign In
                  </button>
                  <button
                    type="button"
                    role="tab"
                    aria-selected={mode === 'register'}
                    onClick={() => switchMode('register')}
                    className={`py-2 px-3 rounded-lg text-xs font-semibold transition-all cursor-pointer ${
                      mode === 'register'
                        ? 'bg-white text-[#3da639] shadow-xs'
                        : 'text-slate-600 hover:text-slate-900'
                    }`}
                  >
                    Create Account
                  </button>
                </div>
              )}

              {/* SIGN IN MODE */}
              {mode === 'login' && (
                <div className="space-y-4">
                  <div>
                    <h2 className="text-2xl font-bold text-slate-900">
                      Sign In
                    </h2>
                    <p className="text-xs text-slate-500 mt-1">
                      Access the Stanbic Botswana EOI Live Asset Monitoring console.
                    </p>
                  </div>

                  {/* Brute-force Lockout Countdown Alert */}
                  {lockout.isLockedOut && (
                    <div
                      role="alert"
                      aria-live="assertive"
                      className="flex items-start gap-2.5 p-3 rounded-xl bg-amber-50 border border-amber-300 text-xs text-amber-900"
                    >
                      <Clock className="w-4 h-4 shrink-0 mt-0.5 text-amber-600" aria-hidden="true" />
                      <div>
                        <div className="font-bold">Brute-Force Protection Active</div>
                        <div>
                          Too many failed sign-in attempts. Please wait{' '}
                          <strong className="font-mono">{lockout.remainingSeconds}s</strong> before
                          retrying, or reset your password.
                        </div>
                      </div>
                    </div>
                  )}

                  {errorMsg && !lockout.isLockedOut && (
                    <div
                      role="alert"
                      className="flex items-start gap-2 p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-red-700"
                    >
                      <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
                      <span>{errorMsg}</span>
                    </div>
                  )}

                  <form onSubmit={handleLoginSubmit} className="space-y-4" noValidate>
                    <div>
                      <label
                        htmlFor="login-email"
                        className="block text-xs font-semibold text-slate-700 mb-1.5"
                      >
                        Corporate Email
                      </label>
                      <div className="relative">
                        <Mail
                          className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                          aria-hidden="true"
                        />
                        <input
                          id="login-email"
                          type="email"
                          autoComplete="email"
                          value={loginEmail}
                          onChange={(e) => setLoginEmail(e.target.value)}
                          placeholder="name@stanbic.co.bw"
                          aria-invalid={Boolean(fieldErrors.loginEmail)}
                          aria-describedby={fieldErrors.loginEmail ? 'login-email-err' : undefined}
                          className="w-full pl-9 pr-3 py-2.5 text-sm rounded-xl border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        />
                      </div>
                      {fieldErrors.loginEmail && (
                        <p id="login-email-err" role="alert" className="mt-1 text-xs text-red-600">
                          {fieldErrors.loginEmail}
                        </p>
                      )}
                    </div>

                    <div>
                      <label
                        htmlFor="login-password"
                        className="block text-xs font-semibold text-slate-700 mb-1.5"
                      >
                        Password
                      </label>
                      <div className="relative">
                        <Lock
                          className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                          aria-hidden="true"
                        />
                        <input
                          id="login-password"
                          type={showLoginPassword ? 'text' : 'password'}
                          autoComplete="current-password"
                          value={loginPassword}
                          onChange={(e) => setLoginPassword(e.target.value)}
                          placeholder="Enter your password"
                          aria-invalid={Boolean(fieldErrors.loginPassword)}
                          aria-describedby={fieldErrors.loginPassword ? 'login-pwd-err' : undefined}
                          className="w-full pl-9 pr-10 py-2.5 text-sm rounded-xl border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        />
                        <button
                          type="button"
                          onClick={() => setShowLoginPassword((prev) => !prev)}
                          aria-label={showLoginPassword ? 'Hide password' : 'Show password'}
                          className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1 text-slate-400 hover:text-[#4eb849] transition-colors cursor-pointer"
                        >
                          {showLoginPassword ? (
                            <EyeOff className="w-4 h-4" aria-hidden="true" />
                          ) : (
                            <Eye className="w-4 h-4" aria-hidden="true" />
                          )}
                        </button>
                      </div>
                      {fieldErrors.loginPassword && (
                        <p id="login-pwd-err" role="alert" className="mt-1 text-xs text-red-600">
                          {fieldErrors.loginPassword}
                        </p>
                      )}
                    </div>

                    <div className="flex items-center justify-between text-xs">
                      <label className="inline-flex items-center gap-2 text-slate-600 cursor-pointer select-none">
                        <input
                          type="checkbox"
                          checked={rememberMe}
                          onChange={(e) => setRememberMe(e.target.checked)}
                          className="rounded border-slate-300 text-[#4eb849] focus:ring-[#4eb849]"
                        />
                        <span>Remember me (7 days)</span>
                      </label>

                      <button
                        type="button"
                        onClick={() => switchMode('forgot')}
                        className="font-semibold text-[#3da639] hover:underline cursor-pointer"
                      >
                        Forgot password?
                      </button>
                    </div>

                    <button
                      type="submit"
                      disabled={submitting || lockout.isLockedOut}
                      className="w-full py-2.5 px-4 rounded-xl bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-55 disabled:cursor-not-allowed text-white text-sm font-semibold shadow-sm transition-colors cursor-pointer"
                    >
                      {submitting
                        ? 'Signing in...'
                        : lockout.isLockedOut
                          ? `Locked (${lockout.remainingSeconds}s)`
                          : 'Sign In'}
                    </button>
                  </form>

                  {/* Compact Demo Role Quick-Fill Bar */}
                  <div className="pt-4 border-t border-slate-200 space-y-2.5">
                    <div className="flex items-center justify-between text-[11px]">
                      <span className="font-semibold text-slate-600 flex items-center gap-1.5">
                        <UserCheck className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
                        Demo Role Quick-Fill (RBAC Testing)
                      </span>
                      <span className="text-slate-400">1-click fill</span>
                    </div>

                    <div className="grid grid-cols-4 gap-1.5">
                      {DEMO_ACCOUNTS.map((acct) => {
                        const active = loginEmail.trim().toLowerCase() === acct.email;
                        return (
                          <button
                            key={acct.email}
                            type="button"
                            onClick={() => handleQuickFill(acct.email, acct.passwordHint)}
                            title={`${acct.roleLabel} (${acct.email})`}
                            className={`px-2 py-1.5 rounded-lg text-[11px] font-semibold border transition-colors cursor-pointer ${
                              active
                                ? 'bg-[#eaf7eb] border-[#4eb849] text-[#3da639]'
                                : 'bg-slate-50 border-slate-200 text-slate-700 hover:bg-slate-100'
                            }`}
                          >
                            {SHORT_ROLE_LABELS[acct.role] ?? acct.roleLabel}
                          </button>
                        );
                      })}
                    </div>

                    {selectedDemoAccount && (
                      <div className="text-[11px] text-slate-500 flex items-center justify-between bg-slate-50 rounded-lg px-2.5 py-1.5 border border-slate-200/70">
                        <span className="truncate">
                          <strong className="text-slate-700">
                            {selectedDemoAccount.roleLabel}
                          </strong>{' '}
                          · {selectedDemoAccount.email}
                        </span>
                        <code className="font-mono text-[10px] text-slate-600 shrink-0 ml-2">
                          {selectedDemoAccount.passwordHint}
                        </code>
                      </div>
                    )}
                  </div>
                </div>
              )}

              {/* SIGN UP & SUBSCRIPTION PLANS MODE */}
              {mode === 'register' && (
                <div className="space-y-4">
                  <div>
                    <h2 className="text-2xl font-bold text-slate-900">
                      Create Organization Account
                    </h2>
                    <p className="text-xs text-[#3da639] font-medium mt-0.5">
                      14-day free trial included • No credit card required
                    </p>
                  </div>

                  {errorMsg && (
                    <div
                      role="alert"
                      className="flex items-start gap-2 p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-red-700"
                    >
                      <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
                      <span>{errorMsg}</span>
                    </div>
                  )}

                  <form onSubmit={handleRegisterSubmit} className="space-y-3.5" noValidate>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                      <div>
                        <label
                          htmlFor="reg-org"
                          className="block text-xs font-semibold text-slate-700 mb-1"
                        >
                          Organization Name
                        </label>
                        <div className="relative">
                          <Building2
                            className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                            aria-hidden="true"
                          />
                          <input
                            id="reg-org"
                            type="text"
                            value={orgName}
                            onChange={(e) => setOrgName(e.target.value)}
                            placeholder="Stanbic Bank Botswana"
                            aria-invalid={Boolean(fieldErrors.orgName)}
                            className="w-full pl-8 pr-3 py-2 text-xs rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                          />
                        </div>
                        {fieldErrors.orgName && (
                          <p role="alert" className="mt-1 text-[11px] text-red-600">
                            {fieldErrors.orgName}
                          </p>
                        )}
                      </div>

                      <div>
                        <label
                          htmlFor="reg-fullname"
                          className="block text-xs font-semibold text-slate-700 mb-1"
                        >
                          Full Name
                        </label>
                        <div className="relative">
                          <User
                            className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                            aria-hidden="true"
                          />
                          <input
                            id="reg-fullname"
                            type="text"
                            value={fullName}
                            onChange={(e) => setFullName(e.target.value)}
                            placeholder="Kagiso Molefe"
                            aria-invalid={Boolean(fieldErrors.fullName)}
                            className="w-full pl-8 pr-3 py-2 text-xs rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                          />
                        </div>
                        {fieldErrors.fullName && (
                          <p role="alert" className="mt-1 text-[11px] text-red-600">
                            {fieldErrors.fullName}
                          </p>
                        )}
                      </div>
                    </div>

                    <div>
                      <label
                        htmlFor="reg-email"
                        className="block text-xs font-semibold text-slate-700 mb-1"
                      >
                        Corporate Email
                      </label>
                      <div className="relative">
                        <Mail
                          className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                          aria-hidden="true"
                        />
                        <input
                          id="reg-email"
                          type="email"
                          autoComplete="email"
                          value={regEmail}
                          onChange={(e) => setRegEmail(e.target.value)}
                          placeholder="assets@organization.co.bw"
                          aria-invalid={Boolean(fieldErrors.regEmail)}
                          className="w-full pl-8 pr-3 py-2 text-xs rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                        />
                      </div>
                      {fieldErrors.regEmail && (
                        <p role="alert" className="mt-1 text-[11px] text-red-600">
                          {fieldErrors.regEmail}
                        </p>
                      )}
                    </div>

                    <div>
                      <label
                        htmlFor="reg-password"
                        className="block text-xs font-semibold text-slate-700 mb-1"
                      >
                        Password
                      </label>
                      <div className="relative">
                        <Lock
                          className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                          aria-hidden="true"
                        />
                        <input
                          id="reg-password"
                          type={showRegPassword ? 'text' : 'password'}
                          autoComplete="new-password"
                          value={regPassword}
                          onChange={(e) => setRegPassword(e.target.value)}
                          placeholder={`Minimum ${securitySettings.minPasswordLength} characters`}
                          aria-invalid={Boolean(fieldErrors.regPassword)}
                          className="w-full pl-8 pr-9 py-2 text-xs rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                        />
                        <button
                          type="button"
                          onClick={() => setShowRegPassword((prev) => !prev)}
                          aria-label={showRegPassword ? 'Hide password' : 'Show password'}
                          className="absolute right-2.5 top-1/2 -translate-y-1/2 p-0.5 text-slate-400 hover:text-[#4eb849] cursor-pointer"
                        >
                          {showRegPassword ? (
                            <EyeOff className="w-3.5 h-3.5" aria-hidden="true" />
                          ) : (
                            <Eye className="w-3.5 h-3.5" aria-hidden="true" />
                          )}
                        </button>
                      </div>

                      {/* Password Strength Meter */}
                      <div className="mt-1.5 space-y-1">
                        <div className="grid grid-cols-4 gap-1" aria-hidden="true">
                          {[1, 2, 3, 4].map((seg) => (
                            <div
                              key={seg}
                              className={`h-1.5 rounded-full transition-colors ${
                                regStrength.score >= seg
                                  ? regStrength.barClass
                                  : 'bg-slate-200'
                              }`}
                            />
                          ))}
                        </div>
                        <div className="flex items-center justify-between text-[11px]">
                          <span className={`font-semibold ${regStrength.textClass}`}>
                            Strength: {regStrength.label}
                          </span>
                          <span className="text-slate-400">
                            {securitySettings.minPasswordLength}+ chars, A-z, 0-9, symbol
                          </span>
                        </div>
                      </div>

                      {fieldErrors.regPassword && (
                        <p role="alert" className="mt-1 text-[11px] text-red-600">
                          {fieldErrors.regPassword}
                        </p>
                      )}
                    </div>

                    {/* Interactive Subscription Plan Cards (commented out to keep signup form compact)
                    <div>
                      <div className="flex items-center justify-between mb-1.5">
                        <span className="text-xs font-semibold text-slate-700 flex items-center gap-1">
                          <Sparkles className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
                          Select Subscription Plan
                        </span>
                        <span className="text-[11px] text-slate-400">Upgrade anytime</span>
                      </div>

                      <div className="space-y-2" role="radiogroup" aria-label="Subscription plans">
                        {PLAN_ORDER.map((planKey) => {
                          const plan = SUBSCRIPTION_PLANS[planKey];
                          const selected = selectedPlanId === plan.id;
                          return (
                            <button
                              key={plan.id}
                              type="button"
                              role="radio"
                              aria-checked={selected}
                              onClick={() => setSelectedPlanId(plan.id)}
                              className={`w-full text-left p-2.5 rounded-xl border transition-all cursor-pointer ${
                                selected
                                  ? 'bg-[#eaf7eb] border-[#4eb849] ring-1 ring-[#4eb849]'
                                  : 'bg-white border-slate-200 hover:border-slate-300'
                              }`}
                            >
                              <div className="flex items-center justify-between gap-2">
                                <div className="flex items-center gap-2 min-w-0">
                                  <span
                                    className={`w-4 h-4 rounded-full border flex items-center justify-center shrink-0 ${
                                      selected
                                        ? 'border-[#4eb849] bg-[#4eb849] text-white'
                                        : 'border-slate-300'
                                    }`}
                                  >
                                    {selected && <Check className="w-2.5 h-2.5" aria-hidden="true" />}
                                  </span>
                                  <span className="text-xs font-bold text-slate-900 truncate">
                                    {plan.name}
                                  </span>
                                  {plan.badge && (
                                    <span className="text-[9px] font-bold uppercase px-1.5 py-0.5 rounded bg-[#4eb849] text-white">
                                      {plan.badge}
                                    </span>
                                  )}
                                </div>
                                <div className="text-xs font-bold text-[#3da639] shrink-0">
                                  {plan.priceLabel}{' '}
                                  <span className="text-[10px] font-normal text-slate-500">
                                    {plan.billingCycle}
                                  </span>
                                </div>
                              </div>
                              <div className="mt-1 pl-6 text-[11px] text-slate-600 flex flex-wrap gap-x-2 gap-y-0.5">
                                <span>
                                  {plan.maxAssets === null ? 'Unlimited' : plan.maxAssets} assets
                                </span>
                                <span>•</span>
                                <span>
                                  {plan.maxGateways === null ? 'Unlimited' : plan.maxGateways} gateways
                                </span>
                                <span>•</span>
                                <span>{plan.retentionDays}d retention</span>
                              </div>
                              <div className="mt-1 pl-6 text-[10px] text-slate-500 truncate">
                                {plan.features.slice(0, 3).join(' · ')}
                              </div>
                            </button>
                          );
                        })}
                      </div>
                    </div>
                    */}

                    <div>
                      <label className="flex items-start gap-2 text-xs text-slate-600 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={acceptedTerms}
                          onChange={(e) => setAcceptedTerms(e.target.checked)}
                          className="mt-0.5 rounded border-slate-300 text-[#4eb849] focus:ring-[#4eb849]"
                        />
                        <span>
                          I agree to the{' '}
                          <span className="font-semibold text-[#3da639]">
                            Terms of Service
                          </span>{' '}
                          and{' '}
                          <span className="font-semibold text-[#3da639]">
                            Data Security Policy
                          </span>
                          .
                        </span>
                      </label>
                      {fieldErrors.acceptedTerms && (
                        <p role="alert" className="mt-1 text-[11px] text-red-600">
                          {fieldErrors.acceptedTerms}
                        </p>
                      )}
                    </div>

                    <button
                      type="submit"
                      disabled={submitting}
                      className="w-full py-2.5 px-4 rounded-xl bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-white text-sm font-semibold shadow-sm transition-colors cursor-pointer"
                    >
                      {submitting ? 'Creating Account...' : 'Create Account'}
                    </button>
                  </form>
                </div>
              )}

              {/* FORGOT / RESET PASSWORD MODE */}
              {mode === 'forgot' && (
                <div className="space-y-4">
                  <button
                    type="button"
                    onClick={() => switchMode('login')}
                    className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600 hover:text-[#3da639] transition-colors cursor-pointer"
                  >
                    <ArrowLeft className="w-3.5 h-3.5" aria-hidden="true" />
                    Back to Sign In
                  </button>

                  <div>
                    <h2 className="text-2xl font-bold text-slate-900">
                      Reset Password
                    </h2>
                    <p className="text-xs text-slate-500 mt-1">
                      {forgotStep === 'request' &&
                        'Enter your corporate email to receive a 6-digit password reset code.'}
                      {forgotStep === 'reset' &&
                        'Enter the 6-digit verification code and choose a strong new password.'}
                      {forgotStep === 'done' &&
                        'Your password has been updated and any login lockout has been cleared.'}
                    </p>
                  </div>

                  {errorMsg && (
                    <div
                      role="alert"
                      className="flex items-start gap-2 p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-red-700"
                    >
                      <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
                      <span>{errorMsg}</span>
                    </div>
                  )}

                  {forgotStep === 'request' && (
                    <form onSubmit={handleForgotRequest} className="space-y-4" noValidate>
                      <div>
                        <label
                          htmlFor="forgot-email"
                          className="block text-xs font-semibold text-slate-700 mb-1.5"
                        >
                          Corporate Email
                        </label>
                        <div className="relative">
                          <Mail
                            className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                            aria-hidden="true"
                          />
                          <input
                            id="forgot-email"
                            type="email"
                            value={resetEmail}
                            onChange={(e) => setResetEmail(e.target.value)}
                            placeholder="admin@stanbic.co.bw"
                            aria-invalid={Boolean(fieldErrors.resetEmail)}
                            className="w-full pl-9 pr-3 py-2.5 text-sm rounded-xl border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                          />
                        </div>
                        {fieldErrors.resetEmail && (
                          <p role="alert" className="mt-1 text-xs text-red-600">
                            {fieldErrors.resetEmail}
                          </p>
                        )}
                      </div>

                      <button
                        type="submit"
                        disabled={submitting}
                        className="w-full py-2.5 px-4 rounded-xl bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-white text-sm font-semibold shadow-sm transition-colors cursor-pointer"
                      >
                        {submitting ? 'Sending Code...' : 'Send Verification Code'}
                      </button>
                    </form>
                  )}

                  {forgotStep === 'reset' && (
                    <form onSubmit={handleForgotResetSubmit} className="space-y-3.5" noValidate>
                      <div className="flex items-center justify-between gap-2 p-3 rounded-xl bg-[#eaf7eb] border border-[#cdeccf] text-xs">
                        <span className="text-slate-700">
                          Verification code for <strong>{resetEmail}</strong>:{' '}
                          <code className="font-mono font-bold text-[#3da639]">
                            {resetDemoHint ?? DEMO_OTP_CODE}
                          </code>
                        </span>
                        <button
                          type="button"
                          onClick={() => setResetCode(resetDemoHint ?? DEMO_OTP_CODE)}
                          className="px-2 py-1 rounded text-[11px] font-semibold bg-[#4eb849] text-white hover:bg-[#3da639] shrink-0 cursor-pointer"
                        >
                          Fill Code
                        </button>
                      </div>

                      <div>
                        <label
                          htmlFor="reset-code"
                          className="block text-xs font-semibold text-slate-700 mb-1"
                        >
                          6-Digit Verification Code
                        </label>
                        <input
                          id="reset-code"
                          type="text"
                          inputMode="numeric"
                          maxLength={6}
                          value={resetCode}
                          onChange={(e) => setResetCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                          placeholder={DEMO_OTP_CODE}
                          className="w-full px-3 py-2 font-mono text-sm tracking-widest rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                        />
                        {fieldErrors.resetCode && (
                          <p role="alert" className="mt-1 text-[11px] text-red-600">
                            {fieldErrors.resetCode}
                          </p>
                        )}
                      </div>

                      <div>
                        <label
                          htmlFor="reset-new-password"
                          className="block text-xs font-semibold text-slate-700 mb-1"
                        >
                          New Password
                        </label>
                        <div className="relative">
                          <input
                            id="reset-new-password"
                            type={showResetPassword ? 'text' : 'password'}
                            value={resetNewPassword}
                            onChange={(e) => setResetNewPassword(e.target.value)}
                            placeholder={`Minimum ${securitySettings.minPasswordLength} characters`}
                            className="w-full pl-3 pr-9 py-2 text-xs rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                          />
                          <button
                            type="button"
                            onClick={() => setShowResetPassword((prev) => !prev)}
                            aria-label={showResetPassword ? 'Hide password' : 'Show password'}
                            className="absolute right-2.5 top-1/2 -translate-y-1/2 p-0.5 text-slate-400 hover:text-[#4eb849] cursor-pointer"
                          >
                            {showResetPassword ? (
                              <EyeOff className="w-3.5 h-3.5" aria-hidden="true" />
                            ) : (
                              <Eye className="w-3.5 h-3.5" aria-hidden="true" />
                            )}
                          </button>
                        </div>
                        <div className="mt-1.5 flex items-center justify-between text-[11px]">
                          <span className={`font-semibold ${resetStrength.textClass}`}>
                            Strength: {resetStrength.label}
                          </span>
                          <span className="text-slate-400">Min {securitySettings.minPasswordLength} chars</span>
                        </div>
                        {fieldErrors.resetNewPassword && (
                          <p role="alert" className="mt-1 text-[11px] text-red-600">
                            {fieldErrors.resetNewPassword}
                          </p>
                        )}
                      </div>

                      <div>
                        <label
                          htmlFor="reset-confirm-password"
                          className="block text-xs font-semibold text-slate-700 mb-1"
                        >
                          Confirm New Password
                        </label>
                        <input
                          id="reset-confirm-password"
                          type={showResetPassword ? 'text' : 'password'}
                          value={resetConfirmPassword}
                          onChange={(e) => setResetConfirmPassword(e.target.value)}
                          placeholder="Re-enter new password"
                          className="w-full px-3 py-2 text-xs rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                        />
                        {fieldErrors.resetConfirmPassword && (
                          <p role="alert" className="mt-1 text-[11px] text-red-600">
                            {fieldErrors.resetConfirmPassword}
                          </p>
                        )}
                      </div>

                      <button
                        type="submit"
                        disabled={submitting}
                        className="w-full py-2.5 px-4 rounded-xl bg-[#4eb849] hover:bg-[#3da639] disabled:opacity-60 text-white text-sm font-semibold shadow-sm transition-colors cursor-pointer"
                      >
                        {submitting ? 'Updating Password...' : 'Update Password'}
                      </button>
                    </form>
                  )}

                  {forgotStep === 'done' && (
                    <div className="space-y-4">
                      <div
                        role="status"
                        className="flex items-start gap-2.5 p-4 rounded-xl bg-[#eaf7eb] border border-[#cdeccf] text-xs text-slate-800"
                      >
                        <CheckCircle2 className="w-5 h-5 text-[#4eb849] shrink-0" aria-hidden="true" />
                        <div>
                          <div className="font-bold text-sm text-slate-900">
                            Password Reset Complete
                          </div>
                          <p className="mt-1">
                            You can now sign in to <strong>{resetEmail}</strong> with your new
                            password.
                          </p>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => switchMode('login')}
                        className="w-full py-2.5 px-4 rounded-xl bg-[#4eb849] hover:bg-[#3da639] text-white text-sm font-semibold transition-colors cursor-pointer"
                      >
                        Return to Sign In
                      </button>
                    </div>
                  )}
                </div>
              )}

              {/* Footer */}
              <div className="mt-7 pt-4 border-t border-slate-100 flex items-center justify-between text-[11px] text-slate-400">
                <span className="inline-flex items-center gap-1">
                  <Shield className="w-3 h-3 text-[#4eb849]" aria-hidden="true" />
                  EOI Sec 3 Compliant
                </span>
                <span>© {new Date().getFullYear()} Stanbic Bank Botswana</span>
              </div>
            </>
          )}
        </div>
      </section>
    </div>
  );
};
