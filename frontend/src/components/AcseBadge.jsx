import React from 'react';
import { ShieldCheck, RefreshCw, Layers } from 'lucide-react';

export default function AcseBadge({ session }) {
  if (!session) return null;

  const isRerouted = !!session.reroutedFromMentorId;

  return (
    <div className="flex items-center gap-2">
      {isRerouted ? (
        <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-purple-50 dark:bg-purple-500/10 text-purple-700 dark:text-purple-300 border border-purple-200 dark:border-purple-500/30 shadow-sm">
          <RefreshCw className="w-3.5 h-3.5 text-purple-600 dark:text-purple-400 animate-spin-slow" />
          <span>ACSE Rerouted Allocation</span>
        </div>
      ) : (
        <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-50 dark:bg-emerald-500/10 text-emerald-700 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-500/30 shadow-sm">
          <ShieldCheck className="w-3.5 h-3.5 text-emerald-600 dark:text-emerald-400" />
          <span>Direct ACSE Lock</span>
        </div>
      )}

      <div className="inline-flex items-center gap-1 px-2 py-0.5 rounded text-[10px] font-mono bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-400 border border-slate-200 dark:border-slate-700">
        <Layers className="w-3 h-3 text-indigo-600 dark:text-indigo-400" />
        <span>Ref: {session.bookingReference}</span>
      </div>
    </div>
  );
}
