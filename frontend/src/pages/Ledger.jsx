import React, { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchCreditBalance, fetchCreditLedger } from '../store/creditSlice';
import { Wallet, Coins, ShieldCheck, Lock, Award, FileText } from 'lucide-react';

export default function Ledger() {
  const dispatch = useDispatch();
  const { balance, ledger, loading } = useSelector((state) => state.credit);

  useEffect(() => {
    dispatch(fetchCreditBalance());
    dispatch(fetchCreditLedger());
  }, [dispatch]);

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 theme-card p-6 rounded-3xl">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900 dark:text-slate-100 flex items-center gap-2">
            <Wallet className="w-6 h-6 text-emerald-600 dark:text-emerald-400" /> Credit Wallet & Audit Ledger
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Double-entry credit escrow tracking with immutable audit trail logged by ACSE.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <span className="text-xs bg-slate-100 dark:bg-slate-800 border border-slate-200 dark:border-slate-700 px-3 py-1.5 rounded-xl font-mono font-bold text-emerald-600 dark:text-emerald-400 flex items-center gap-1.5">
            <ShieldCheck className="w-4 h-4" /> ACSE Ledger v2.0
          </span>
        </div>
      </div>

      {/* Balance Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        {/* Available Balance */}
        <div className="theme-card p-6 rounded-3xl border-emerald-200 dark:border-emerald-500/30 bg-emerald-50/50 dark:bg-emerald-950/20 relative overflow-hidden">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-emerald-700 dark:text-emerald-400 uppercase tracking-wider">Available Credits</span>
            <div className="p-2.5 bg-emerald-100 dark:bg-emerald-500/20 rounded-xl text-emerald-600 dark:text-emerald-400">
              <Coins className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <span className="text-4xl font-extrabold text-slate-900 dark:text-slate-100">{balance.availableCredits}</span>
            <span className="text-xs text-slate-500 dark:text-slate-400 ml-2">Credits</span>
          </div>
          <p className="mt-2 text-[11px] text-emerald-700 dark:text-emerald-400/90 font-medium">Ready to use for booking session requests</p>
        </div>

        {/* Reserved Escrow */}
        <div className="theme-card p-6 rounded-3xl border-amber-200 dark:border-amber-500/30 bg-amber-50/50 dark:bg-amber-950/20 relative overflow-hidden">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-amber-700 dark:text-amber-400 uppercase tracking-wider">Reserved Escrow</span>
            <div className="p-2.5 bg-amber-100 dark:bg-amber-500/20 rounded-xl text-amber-600 dark:text-amber-400">
              <Lock className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <span className="text-4xl font-extrabold text-slate-900 dark:text-slate-100">{balance.reservedCredits}</span>
            <span className="text-xs text-slate-500 dark:text-slate-400 ml-2">Credits</span>
          </div>
          <p className="mt-2 text-[11px] text-amber-700 dark:text-amber-400/90 font-medium">Locked in active confirmed session reservations</p>
        </div>

        {/* Total Ledger Value */}
        <div className="theme-card p-6 rounded-3xl border-indigo-200 dark:border-indigo-500/30 bg-indigo-50/50 dark:bg-indigo-950/20 relative overflow-hidden">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-indigo-700 dark:text-indigo-400 uppercase tracking-wider">Total Position</span>
            <div className="p-2.5 bg-indigo-100 dark:bg-indigo-500/20 rounded-xl text-indigo-600 dark:text-indigo-400">
              <Award className="w-5 h-5" />
            </div>
          </div>
          <div className="mt-4">
            <span className="text-4xl font-extrabold text-slate-900 dark:text-slate-100">{balance.totalCredits}</span>
            <span className="text-xs text-slate-500 dark:text-slate-400 ml-2">Credits</span>
          </div>
          <p className="mt-2 text-[11px] text-indigo-700 dark:text-indigo-400/90 font-medium">Available + Reserved total balance</p>
        </div>
      </div>

      {/* Ledger Audit Table */}
      <div className="theme-card p-6 rounded-3xl space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-extrabold text-slate-900 dark:text-slate-100 flex items-center gap-2">
            <FileText className="w-5 h-5 text-indigo-600 dark:text-indigo-400" /> Immutable Audit Ledger
          </h2>
          <span className="text-xs text-slate-500 dark:text-slate-400 font-semibold">
            Total entries: {ledger.length}
          </span>
        </div>

        {loading ? (
          <div className="p-8 text-center text-slate-400">Loading audit ledger records...</div>
        ) : ledger.length === 0 ? (
          <div className="p-8 text-center text-slate-400">No ledger transactions recorded yet.</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 dark:border-slate-800 text-slate-500 dark:text-slate-400 font-bold uppercase tracking-wider">
                  <th className="py-3 px-4">Transaction ID</th>
                  <th className="py-3 px-4">Type</th>
                  <th className="py-3 px-4">Description</th>
                  <th className="py-3 px-4 text-right">Amount</th>
                  <th className="py-3 px-4 text-right">Running Balance</th>
                  <th className="py-3 px-4 text-right">Timestamp</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80 font-mono">
                {ledger.map((tx) => {
                  const isPositive = tx.amount > 0;
                  const typeStr = tx.transactionType || tx.type;
                  return (
                    <tr key={tx.id} className="hover:bg-slate-50 dark:hover:bg-slate-800/50 transition-colors">
                      <td className="py-3 px-4 font-bold text-slate-900 dark:text-slate-200">{tx.transactionId}</td>
                      <td className="py-3 px-4">
                        <span
                          className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                            typeStr === 'BONUS'
                              ? 'bg-purple-100 dark:bg-purple-500/20 text-purple-700 dark:text-purple-300'
                              : typeStr === 'EARNED' || typeStr === 'REFUND'
                              ? 'bg-emerald-100 dark:bg-emerald-500/20 text-emerald-700 dark:text-emerald-300'
                              : 'bg-indigo-100 dark:bg-indigo-500/20 text-indigo-700 dark:text-indigo-300'
                          }`}
                        >
                          {typeStr}
                        </span>
                      </td>
                      <td className="py-3 px-4 font-sans font-medium text-slate-800 dark:text-slate-200">{tx.description}</td>
                      <td className={`py-3 px-4 text-right font-extrabold ${isPositive ? 'text-emerald-600 dark:text-emerald-400' : 'text-amber-600 dark:text-amber-400'}`}>
                        {isPositive ? `+${tx.amount}` : tx.amount}
                      </td>
                      <td className="py-3 px-4 text-right text-slate-900 dark:text-slate-100 font-bold">{tx.balanceAfter ?? tx.runningBalance}</td>
                      <td className="py-3 px-4 text-right text-slate-500 dark:text-slate-400 font-sans">
                        {new Date(tx.createdAt).toLocaleString([], { dateStyle: 'short', timeStyle: 'short' })}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
