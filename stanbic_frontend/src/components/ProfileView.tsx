import React, { useState } from 'react';
import { Building2, LogOut, Mail, ShieldCheck, User } from 'lucide-react';
import { AuthUser } from './LoginView';

interface Props {
  user: AuthUser;
  onUpdateUser: (u: AuthUser) => void;
  onLogout: () => void;
}

export const ProfileView: React.FC<Props> = ({ user, onUpdateUser, onLogout }) => {
  const [name, setName] = useState(user.name);
  const [branch, setBranch] = useState(user.branch);
  const [saved, setSaved] = useState(false);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const parts = name.trim().split(/\s+/);
    const initials = parts.length >= 2 ? (parts[0][0] + parts[1][0]).toUpperCase() : name.slice(0, 2).toUpperCase();
    onUpdateUser({ ...user, name, branch, initials });
    setSaved(true);
    setTimeout(() => setSaved(false), 2500);
  };

  return (
    <div className="max-w-3xl space-y-6">
      <div className="bg-white border border-slate-200 rounded-xl p-6 shadow-sm flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-4">
          <div className="w-16 h-16 rounded-full bg-[#52b847] text-white text-xl font-extrabold flex items-center justify-center">
            {user.initials}
          </div>
          <div>
            <h3 className="text-lg font-extrabold text-slate-900">{user.name}</h3>
            <div className="text-xs text-slate-500 flex items-center gap-2 mt-0.5">
              <Mail className="w-3.5 h-3.5" /> {user.email}
            </div>
            <div className="inline-flex items-center gap-1 mt-2 px-2.5 py-0.5 rounded-full bg-[#eaf7eb] border border-[#cdeccf] text-[#3da639] text-[11px] font-semibold">
              <ShieldCheck className="w-3.5 h-3.5" /> {user.role}
            </div>
          </div>
        </div>

        <button
          onClick={onLogout}
          className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg bg-red-600 text-white text-xs font-semibold hover:bg-red-700"
        >
          <LogOut className="w-4 h-4" /> Logout
        </button>
      </div>

      <form onSubmit={handleSave} className="bg-white border border-slate-200 rounded-xl p-6 shadow-sm space-y-4 text-xs">
        <h4 className="text-sm font-bold text-slate-800 flex items-center gap-2">
          <User className="w-4 h-4 text-[#4eb849]" /> My Profile Details
        </h4>

        {saved && (
          <div className="p-2.5 rounded-lg bg-[#eaf7eb] border border-[#cdeccf] text-[#3da639] font-semibold">
            Profile updated successfully.
          </div>
        )}

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label className="block font-semibold text-slate-600 mb-1">Full Name</label>
            <input value={name} onChange={(e) => setName(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
          </div>
          <div>
            <label className="block font-semibold text-slate-600 mb-1">Email (Read-only)</label>
            <input disabled value={user.email} className="w-full border border-slate-200 bg-slate-50 text-slate-500 rounded-lg px-3 py-2" />
          </div>
          <div>
            <label className="block font-semibold text-slate-600 mb-1">Role</label>
            <input disabled value={user.role} className="w-full border border-slate-200 bg-slate-50 text-slate-500 rounded-lg px-3 py-2" />
          </div>
          <div>
            <label className="block font-semibold text-slate-600 mb-1 flex items-center gap-1">
              <Building2 className="w-3.5 h-3.5" /> Assigned Facility / Branch
            </label>
            <input value={branch} onChange={(e) => setBranch(e.target.value)} className="w-full border border-slate-300 rounded-lg px-3 py-2" />
          </div>
        </div>

        <div className="flex justify-end">
          <button type="submit" className="px-4 py-2 rounded-lg bg-[#52b847] text-white font-semibold hover:bg-[#45a33b]">
            Save Profile
          </button>
        </div>
      </form>
    </div>
  );
};
