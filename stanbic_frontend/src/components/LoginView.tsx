import React, { useState } from 'react';
import { Activity, ArrowRight, CheckCircle2, Lock, Mail, Radio, Shield, ShieldAlert, Tag } from 'lucide-react';

export interface AuthUser {
  name: string;
  email: string;
  role: string;
  initials: string;
  branch: string;
}

const DEMO_USERS: Record<string, { password: string; user: AuthUser }> = {
  'admin@stanbic.co.bw': {
    password: 'Admin@123',
    user: {
      name: 'Stanbic Admin',
      email: 'admin@stanbic.co.bw',
      role: 'System Administrator',
      initials: 'SA',
      branch: 'Stanbic House HQ (Gaborone)',
    },
  },
  'security@stanbic.co.bw': {
    password: 'Security@123',
    user: {
      name: 'Neo Sebego',
      email: 'security@stanbic.co.bw',
      role: 'Physical Security Ops',
      initials: 'NS',
      branch: 'Stanbic House HQ (Gaborone)',
    },
  },
  'audit@stanbic.co.bw': {
    password: 'Audit@123',
    user: {
      name: 'Lesego Molefe',
      email: 'audit@stanbic.co.bw',
      role: 'Internal Audit Officer',
      initials: 'LM',
      branch: 'Head Office Governance',
    },
  },
};

export const LoginView: React.FC<{ onLogin: (user: AuthUser) => void }> = ({ onLogin }) => {
  const [email, setEmail] = useState('admin@stanbic.co.bw');
  const [password, setPassword] = useState('Admin@123');
  const [error, setError] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const match = DEMO_USERS[email.trim().toLowerCase()];
    if (!match || match.password !== password) {
      setError('Invalid email or password. Use one of the demo accounts below.');
      return;
    }
    setError('');
    onLogin(match.user);
  };

  return (
    <div className="min-h-screen bg-[#f8fafc] grid grid-cols-1 lg:grid-cols-12">
      {/* Left Side: Application Short Details */}
      <div className="lg:col-span-6 bg-gradient-to-br from-[#0b3b24] via-[#14532d] to-[#0f3d23] text-white p-8 lg:p-14 flex flex-col justify-between">
        <div className="space-y-8">
          <div className="inline-flex items-center gap-2.5 px-3 py-1.5 rounded-full bg-white/10 border border-[#72c052]/40 text-xs font-semibold text-[#bbf7d0]">
            <Radio className="w-3.5 h-3.5 text-[#72c052]" /> Stanbic Bank Botswana • EOI Live Solution
          </div>

          <div>
            <h1 className="text-3xl lg:text-4xl font-extrabold leading-tight tracking-tight">
              Live Fixed Asset <br />
              <span className="text-[#72c052]">Monitoring Platform</span>
            </h1>
            <p className="mt-3 text-sm text-emerald-100/90 max-w-lg leading-relaxed">
              Transitioning from periodic physical verification to continuous, real-time asset visibility, movement control, and automated Fixed Asset Register reconciliation.
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
            <FeatureItem
              icon={<Tag className="w-4 h-4 text-[#72c052]" />}
              title="Existing Tag Continuity"
              desc="Retains existing bank barcode tags and pairs UHF RFID & BLE beacons seamlessly."
            />
            <FeatureItem
              icon={<Activity className="w-4 h-4 text-[#72c052]" />}
              title="Live Location Visibility"
              desc="Real-time STOMP WebSocket tracking by Building, Floor, and Designated Area."
            />
            <FeatureItem
              icon={<ShieldAlert className="w-4 h-4 text-[#72c052]" />}
              title="Movement & Alert Engine"
              desc="Instant alerts for unauthorised moves, exit breaches, missing assets & signal loss."
            />
            <FeatureItem
              icon={<CheckCircle2 className="w-4 h-4 text-[#72c052]" />}
              title="FAR Reconciliation & Audit"
              desc="Auto-compares observed location vs. custodian & dept with immutable audit trail."
            />
          </div>
        </div>

        <div className="pt-8 mt-8 border-t border-white/15 flex flex-wrap items-center justify-between gap-2 text-[11px] text-emerald-200/80">
          <span>Powered by InspoAsset / Asatrax Enterprise Platform</span>
          <span>Spring Boot 3 • PostgreSQL • WebSocket • React</span>
        </div>
      </div>

      {/* Right Side: Login Form */}
      <div className="lg:col-span-6 flex items-center justify-center p-6 lg:p-12">
        <div className="w-full max-w-md bg-white border border-slate-200 rounded-2xl shadow-lg p-7 space-y-5">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-xl bg-[#eaf7eb] border border-[#cdeccf] flex items-center justify-center">
              <Shield className="w-6 h-6 text-[#4eb849]" />
            </div>
            <div>
              <h2 className="text-lg font-extrabold text-slate-900">STANBIC ASSET</h2>
              <p className="text-xs text-slate-500">Sign in to Command Center</p>
            </div>
          </div>

          <form onSubmit={handleSubmit} className="space-y-4 text-xs">
            {error && (
              <div className="p-2.5 rounded-lg bg-red-50 border border-red-200 text-red-700 font-medium">
                {error}
              </div>
            )}

            <div>
              <label className="block font-semibold text-slate-700 mb-1">Work Email</label>
              <div className="relative">
                <Mail className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="w-full border border-slate-300 rounded-lg pl-9 pr-3 py-2 focus:outline-none focus:border-[#52b847]"
                  placeholder="admin@stanbic.co.bw"
                />
              </div>
            </div>

            <div>
              <label className="block font-semibold text-slate-700 mb-1">Password</label>
              <div className="relative">
                <Lock className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="w-full border border-slate-300 rounded-lg pl-9 pr-3 py-2 focus:outline-none focus:border-[#52b847]"
                  placeholder="••••••••"
                />
              </div>
            </div>

            <button
              type="submit"
              className="w-full py-2.5 rounded-lg bg-[#52b847] text-white font-semibold hover:bg-[#45a33b] flex items-center justify-center gap-2 transition"
            >
              Sign In <ArrowRight className="w-4 h-4" />
            </button>
          </form>

          <div className="pt-3 border-t border-slate-100">
            <div className="text-[11px] font-semibold text-slate-500 mb-2">Quick Demo Accounts (1-Click Sign In):</div>
            <div className="grid grid-cols-3 gap-2 text-[11px]">
              {Object.entries(DEMO_USERS).map(([mail, entry]) => (
                <button
                  key={mail}
                  type="button"
                  onClick={() => {
                    setEmail(mail);
                    setPassword(entry.password);
                    onLogin(entry.user);
                  }}
                  className="p-2 rounded-lg border border-slate-200 bg-slate-50 hover:bg-[#eaf7eb] hover:border-[#cdeccf] text-left transition"
                >
                  <div className="font-bold text-slate-800 truncate">{entry.user.name}</div>
                  <div className="text-[10px] text-[#3da639] truncate">{entry.user.role}</div>
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

const FeatureItem: React.FC<{ icon: React.ReactNode; title: string; desc: string }> = ({ icon, title, desc }) => (
  <div className="p-3.5 rounded-xl bg-white/5 border border-white/10 space-y-1.5">
    <div className="flex items-center gap-2 text-xs font-bold text-white">
      {icon}
      <span>{title}</span>
    </div>
    <p className="text-[11px] text-emerald-100/80 leading-relaxed">{desc}</p>
  </div>
);
