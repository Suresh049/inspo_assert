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
  getLockoutStatus,
  setPasswordFromVerification,
  signupOrganization,
} from '../auth/authService';
import type { LockoutStatus } from '../auth/authTypes';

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

const COMPANY_SIZES = ['1-10', '11-50', '51-200', '201-500', '500+'] as const;

const INDUSTRIES = [
  'Banking & Financial Services',
  'Mining & Resources',
  'Manufacturing',
  'Logistics & Transport',
  'Retail & Wholesale',
  'Healthcare',
  'Energy & Utilities',
  'Technology',
  'Government & Public Sector',
  'Other',
] as const;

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
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [rememberMe, setRememberMe] = useState(true);
  const [showLoginPassword, setShowLoginPassword] = useState(false);
  const [lockout, setLockout] = useState<LockoutStatus>(() =>
    getLockoutStatus(''),
  );

  // 2FA / OTP state
  const [otpCode, setOtpCode] = useState('');

  // Sign Up state
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [orgName, setOrgName] = useState('');
  const [address, setAddress] = useState('');
  const [companySize, setCompanySize] = useState<string>('1-10');
  const [industry, setIndustry] = useState('');
  const [acceptedTerms, setAcceptedTerms] = useState(false);
  const [signupPendingVerify, setSignupPendingVerify] = useState<{
    email: string;
    message: string;
    verificationToken?: string;
  } | null>(null);
  const [verifyPassword, setVerifyPassword] = useState('');
  const [verifySuccessMsg, setVerifySuccessMsg] = useState<string | null>(null);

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

    if (firstName.trim().length < 2) {
      errors.firstName = 'First name is required';
    }
    if (lastName.trim().length < 2) {
      errors.lastName = 'Last name is required';
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(regEmail.trim())) {
      errors.regEmail = 'Please enter a valid work email address';
    }
    if (orgName.trim().length < 2) {
      errors.orgName = 'Organization name is required';
    }
    if (!companySize.trim()) {
      errors.companySize = 'Company size is required';
    }
    if (!acceptedTerms) {
      errors.acceptedTerms = 'You must agree to the terms';
    }

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      const result = await signupOrganization({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        fullName: `${firstName.trim()} ${lastName.trim()}`,
        email: regEmail.trim(),
        phone: phone.trim() || undefined,
        orgName: orgName.trim(),
        address: address.trim() || undefined,
        companySize,
        industry: industry.trim() || undefined,
        planId: 'TRIAL',
      });
      if (!result.ok) {
        setErrorMsg(result.error ?? 'Registration failed.');
        return;
      }
      setSignupPendingVerify({
        email: result.email || regEmail.trim(),
        message: result.message || 'Registration done successfully, please check your email',
        verificationToken: result.verificationToken,
      });
      setVerifyPassword('');
      setVerifySuccessMsg(null);
    } finally {
      setSubmitting(false);
    }
  };

  const handleSetPasswordSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!signupPendingVerify?.verificationToken) return;
    setErrorMsg(null);
    if (verifyPassword.length < securitySettings.minPasswordLength) {
      setErrorMsg(`Password must be at least ${securitySettings.minPasswordLength} characters.`);
      return;
    }
    setSubmitting(true);
    try {
      const res = await setPasswordFromVerification(signupPendingVerify.verificationToken, verifyPassword);
      if (!res.ok) {
        setErrorMsg(res.error ?? 'Verification failed.');
        return;
      }
      setVerifySuccessMsg(res.message || 'Account verified! You can now sign in.');
      setLoginEmail(signupPendingVerify.email);
      setSignupPendingVerify(null);
      switchMode('login');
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
              INSPOASSET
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
              {/* SIGN IN MODE */}
              {mode === 'login' && (
                <div className="space-y-4">
                  <div className="text-center">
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

                  {verifySuccessMsg && (
                    <div className="flex items-start gap-2 p-3 rounded-xl bg-[#eaf7eb] border border-[#4eb849]/30 text-xs text-[#2e852b]">
                      <CheckCircle2 className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
                      <span>{verifySuccessMsg}</span>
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

                  {import.meta.env.VITE_ENABLE_MOCK_LOGIN === 'true' && (
                    <div className="pt-4 border-t border-slate-200 space-y-2">
                      <div className="flex items-center justify-between text-[11px]">
                        <span className="font-semibold text-slate-600 flex items-center gap-1.5">
                          <UserCheck className="w-3.5 h-3.5 text-[#4eb849]" aria-hidden="true" />
                          Demo Role Quick-Fill (Mock Login)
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
                              onClick={() => {
                                setLoginEmail(acct.email);
                                setLoginPassword(acct.passwordHint);
                                setErrorMsg(null);
                                setFieldErrors({});
                                setLockout(getLockoutStatus(acct.email));
                              }}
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
                    </div>
                  )}

                  <p className="text-center text-xs text-slate-500 pt-2">
                    Don&apos;t have an account?{' '}
                    <button
                      type="button"
                      onClick={() => switchMode('register')}
                      className="font-semibold text-[#3da639] hover:text-[#2e852b] hover:underline cursor-pointer"
                    >
                      Create Account
                    </button>
                  </p>
                </div>
              )}

              {/* SIGN UP MODE */}
              {mode === 'register' && signupPendingVerify && (
                <div className="space-y-4">
                  <div className="p-4 rounded-xl bg-[#eaf7eb] border border-[#4eb849]/30 text-xs text-slate-800 space-y-1.5">
                    <div className="flex items-center gap-2 font-semibold text-[#2e852b]">
                      <CheckCircle2 className="w-4 h-4 shrink-0" aria-hidden="true" />
                      <span>Check your email</span>
                    </div>
                    <p>{signupPendingVerify.message}</p>
                    <p className="text-slate-600">
                      Verification link sent to <span className="font-semibold">{signupPendingVerify.email}</span>.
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

                  {signupPendingVerify.verificationToken && (
                    <form onSubmit={handleSetPasswordSubmit} className="space-y-3 border border-slate-200 rounded-xl p-3.5 bg-slate-50/60">
                      <p className="text-[11px] font-medium text-slate-600">
                        Dev mode (SMTP not configured): verify &amp; set your Admin password now:
                      </p>
                      <div className="space-y-1">
                        <label htmlFor="verify-set-password" className="block text-xs font-medium text-slate-700">
                          Set Admin Password <span className="text-red-500">*</span>
                        </label>
                        <input
                          id="verify-set-password"
                          type="password"
                          value={verifyPassword}
                          onChange={(e) => setVerifyPassword(e.target.value)}
                          placeholder={`Minimum ${securitySettings.minPasswordLength} chars (A-z, 0-9, symbol)`}
                          className="w-full h-9 px-3 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849]"
                        />
                      </div>
                      <button
                        type="submit"
                        disabled={submitting}
                        className="w-full h-9 px-4 rounded-lg bg-[#5cb83b] hover:bg-[#4ea330] disabled:opacity-60 text-white text-xs font-semibold cursor-pointer"
                      >
                        {submitting ? 'Activating...' : 'Verify Email & Set Password'}
                      </button>
                    </form>
                  )}

                  <button
                    type="button"
                    onClick={() => {
                      setSignupPendingVerify(null);
                      switchMode('login');
                    }}
                    className="w-full h-9 px-4 rounded-lg border border-slate-200 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
                  >
                    Back to Sign in
                  </button>
                </div>
              )}

              {mode === 'register' && !signupPendingVerify && (
                <div className="space-y-4">
                  <div>
                    <h2 className="text-xl font-bold text-slate-900">
                      Create organization account
                    </h2>
                    <p className="text-xs text-slate-500 mt-1">
                      You become the Admin. Managers you invite have the same access.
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

                  <form onSubmit={handleRegisterSubmit} className="space-y-3" noValidate>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                      <div className="space-y-1">
                        <label
                          htmlFor="reg-first-name"
                          className="block text-xs font-medium text-slate-700"
                        >
                          First name <span className="text-red-500">*</span>
                        </label>
                        <input
                          id="reg-first-name"
                          type="text"
                          autoComplete="given-name"
                          value={firstName}
                          onChange={(e) => setFirstName(e.target.value)}
                          aria-invalid={Boolean(fieldErrors.firstName)}
                          className="w-full h-9 px-3 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        />
                        {fieldErrors.firstName && (
                          <p role="alert" className="text-[11px] text-red-600">
                            {fieldErrors.firstName}
                          </p>
                        )}
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor="reg-last-name"
                          className="block text-xs font-medium text-slate-700"
                        >
                          Last name <span className="text-red-500">*</span>
                        </label>
                        <input
                          id="reg-last-name"
                          type="text"
                          autoComplete="family-name"
                          value={lastName}
                          onChange={(e) => setLastName(e.target.value)}
                          aria-invalid={Boolean(fieldErrors.lastName)}
                          className="w-full h-9 px-3 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        />
                        {fieldErrors.lastName && (
                          <p role="alert" className="text-[11px] text-red-600">
                            {fieldErrors.lastName}
                          </p>
                        )}
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor="reg-email"
                          className="block text-xs font-medium text-slate-700"
                        >
                          Work email <span className="text-red-500">*</span>
                        </label>
                        <input
                          id="reg-email"
                          type="email"
                          autoComplete="email"
                          value={regEmail}
                          onChange={(e) => setRegEmail(e.target.value)}
                          aria-invalid={Boolean(fieldErrors.regEmail)}
                          className="w-full h-9 px-3 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        />
                        {fieldErrors.regEmail && (
                          <p role="alert" className="text-[11px] text-red-600">
                            {fieldErrors.regEmail}
                          </p>
                        )}
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor="reg-phone"
                          className="block text-xs font-medium text-slate-700"
                        >
                          Phone
                        </label>
                        <input
                          id="reg-phone"
                          type="tel"
                          autoComplete="tel"
                          value={phone}
                          onChange={(e) => setPhone(e.target.value)}
                          className="w-full h-9 px-3 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        />
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor="reg-org"
                          className="block text-xs font-medium text-slate-700"
                        >
                          Organization name <span className="text-red-500">*</span>
                        </label>
                        <input
                          id="reg-org"
                          type="text"
                          autoComplete="organization"
                          value={orgName}
                          onChange={(e) => setOrgName(e.target.value)}
                          aria-invalid={Boolean(fieldErrors.orgName)}
                          className="w-full h-9 px-3 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        />
                        {fieldErrors.orgName && (
                          <p role="alert" className="text-[11px] text-red-600">
                            {fieldErrors.orgName}
                          </p>
                        )}
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor="reg-address"
                          className="block text-xs font-medium text-slate-700"
                        >
                          Address
                        </label>
                        <input
                          id="reg-address"
                          type="text"
                          autoComplete="street-address"
                          value={address}
                          onChange={(e) => setAddress(e.target.value)}
                          className="w-full h-9 px-3 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        />
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor="reg-company-size"
                          className="block text-xs font-medium text-slate-700"
                        >
                          Company size <span className="text-red-500">*</span>
                        </label>
                        <select
                          id="reg-company-size"
                          value={companySize}
                          onChange={(e) => setCompanySize(e.target.value)}
                          aria-invalid={Boolean(fieldErrors.companySize)}
                          className="w-full h-9 px-2.5 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        >
                          {COMPANY_SIZES.map((size) => (
                            <option key={size} value={size}>
                              {size} employees
                            </option>
                          ))}
                        </select>
                        {fieldErrors.companySize && (
                          <p role="alert" className="text-[11px] text-red-600">
                            {fieldErrors.companySize}
                          </p>
                        )}
                      </div>

                      <div className="space-y-1">
                        <label
                          htmlFor="reg-industry"
                          className="block text-xs font-medium text-slate-700"
                        >
                          Industry
                        </label>
                        <select
                          id="reg-industry"
                          value={industry}
                          onChange={(e) => setIndustry(e.target.value)}
                          className="w-full h-9 px-2.5 text-xs rounded-lg border border-slate-200 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#4eb849] focus:border-[#4eb849]"
                        >
                          <option value="">Select industry</option>
                          {INDUSTRIES.map((ind) => (
                            <option key={ind} value={ind}>
                              {ind}
                            </option>
                          ))}
                        </select>
                      </div>
                    </div>

                    <div>
                      <label className="flex items-center gap-2 text-xs text-slate-500 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={acceptedTerms}
                          onChange={(e) => setAcceptedTerms(e.target.checked)}
                          className="h-4 w-4 rounded border-slate-300 text-[#4eb849] focus:ring-[#4eb849]"
                        />
                        <span>I agree to the terms and conditions</span>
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
                      className="w-full h-10 px-4 rounded-lg bg-[#5cb83b] hover:bg-[#4ea330] disabled:opacity-60 text-white text-xs font-semibold shadow-sm transition-colors cursor-pointer"
                    >
                      {submitting ? 'Creating account...' : 'Create account'}
                    </button>
                  </form>

                  <p className="text-center text-xs text-slate-500 pt-1">
                    Already have an account?{' '}
                    <button
                      type="button"
                      onClick={() => switchMode('login')}
                      className="font-medium text-[#5cb83b] hover:text-[#4ea330] hover:underline cursor-pointer"
                    >
                      Sign in
                    </button>
                  </p>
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
                <span>© {new Date().getFullYear()} INSPOASSET</span>
              </div>
            </>
          )}
        </div>
      </section>
    </div>
  );
};
