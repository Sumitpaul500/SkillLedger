import React, { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate, Link } from 'react-router-dom';
import { loginUser, clearError } from '../store/authSlice';
import { Shield, Lock, Mail, ArrowRight, AlertCircle } from 'lucide-react';

export default function Login() {
  const [email, setEmail] = useState('alice@skilledger.io');
  const [password, setPassword] = useState('password123');
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { loading, error } = useSelector((state) => state.auth);

  const handleSubmit = async (e) => {
    e.preventDefault();
    dispatch(clearError());
    const res = await dispatch(loginUser({ email, password }));
    if (loginUser.fulfilled.match(res)) {
      navigate('/explore');
    }
  };

  return (
    <div className="min-h-[85vh] flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-md w-full space-y-8 theme-card p-8 rounded-3xl relative">
        <div>
          <div className="mx-auto w-14 h-14 rounded-2xl bg-indigo-600 text-white flex items-center justify-center shadow-lg">
            <Shield className="w-8 h-8" />
          </div>
          <h2 className="mt-6 text-center text-3xl font-extrabold text-slate-900 dark:text-slate-100 tracking-tight">
            Welcome Back
          </h2>
          <p className="mt-2 text-center text-xs sm:text-sm text-slate-600 dark:text-slate-400">
            Log in to access your SkillLedger credit account and mentor network
          </p>
        </div>

        {error && (
          <div className="bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/30 text-red-600 dark:text-red-300 p-3.5 rounded-xl text-xs flex items-center gap-2">
            <AlertCircle className="w-4 h-4 flex-shrink-0" />
            <span>{error}</span>
          </div>
        )}

        {/* Demo Users Quick Select */}
        <div className="bg-slate-100 dark:bg-slate-800/60 p-3.5 rounded-2xl border border-slate-200 dark:border-slate-700 space-y-2">
          <p className="text-xs font-bold text-slate-600 dark:text-slate-400 uppercase tracking-wider">Demo Quick One-Click Login:</p>
          <div className="grid grid-cols-2 gap-2 text-xs">
            <button
              type="button"
              onClick={async () => {
                setEmail('alice@skilledger.io');
                setPassword('password123');
                dispatch(clearError());
                const res = await dispatch(loginUser({ email: 'alice@skilledger.io', password: 'password123' }));
                if (loginUser.fulfilled.match(res)) navigate('/explore');
              }}
              className="p-3 rounded-xl bg-indigo-50 dark:bg-indigo-950/40 hover:bg-indigo-600 text-indigo-900 dark:text-slate-200 hover:text-white text-left transition-all border border-indigo-200 dark:border-indigo-800 group"
            >
              <div className="font-bold text-indigo-700 dark:text-indigo-300 group-hover:text-white">Alice (Python/React)</div>
              <div className="text-[10px] text-slate-500 dark:text-slate-400 group-hover:text-indigo-100">15 Credits available</div>
            </button>
            <button
              type="button"
              onClick={async () => {
                setEmail('bob@skilledger.io');
                setPassword('password123');
                dispatch(clearError());
                const res = await dispatch(loginUser({ email: 'bob@skilledger.io', password: 'password123' }));
                if (loginUser.fulfilled.match(res)) navigate('/explore');
              }}
              className="p-3 rounded-xl bg-purple-50 dark:bg-purple-950/40 hover:bg-purple-600 text-purple-900 dark:text-slate-200 hover:text-white text-left transition-all border border-purple-200 dark:border-purple-800 group"
            >
              <div className="font-bold text-purple-700 dark:text-purple-300 group-hover:text-white">Bob (UI/UX Figma)</div>
              <div className="text-[10px] text-slate-500 dark:text-slate-400 group-hover:text-purple-100">8 Credits available</div>
            </button>
          </div>
        </div>

        <form className="mt-6 space-y-4" onSubmit={handleSubmit}>
          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Email Address</label>
            <div className="relative">
              <Mail className="w-4 h-4 text-slate-400 absolute left-3 top-3.5" />
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full pl-9 pr-4 py-2.5 rounded-xl theme-input text-xs focus:outline-none"
                placeholder="you@example.com"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Password</label>
            <div className="relative">
              <Lock className="w-4 h-4 text-slate-400 absolute left-3 top-3.5" />
              <input
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full pl-9 pr-4 py-2.5 rounded-xl theme-input text-xs focus:outline-none"
                placeholder="••••••••"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-3 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs shadow-md transition-all flex items-center justify-center gap-2"
          >
            {loading ? (
              <span>Signing in...</span>
            ) : (
              <>
                <span>Sign In to Platform</span>
                <ArrowRight className="w-4 h-4" />
              </>
            )}
          </button>
        </form>

        <p className="text-center text-xs text-slate-500 dark:text-slate-400 mt-4">
          Don't have an account?{' '}
          <Link to="/register" className="text-indigo-600 dark:text-indigo-400 hover:underline font-bold">
            Create Account (+5 Bonus Credits)
          </Link>
        </p>
      </div>
    </div>
  );
}
