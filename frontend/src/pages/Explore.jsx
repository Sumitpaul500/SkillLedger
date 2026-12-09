import React, { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import api from '../services/api';
import { sendSessionRequest, clearRequestResult } from '../store/sessionSlice';
import { Search, Star, Shield, Award, Calendar, Clock, ArrowRight, Zap, CheckCircle2, AlertTriangle, Sparkles, Filter, Send, MessageSquare } from 'lucide-react';
import AcseBadge from '../components/AcseBadge';

export default function Explore() {
  const [categories, setCategories] = useState([]);
  const [skills, setSkills] = useState([]);
  const [mentors, setMentors] = useState([]);
  const [selectedCategory, setSelectedCategory] = useState(null);
  const [selectedSkill, setSelectedSkill] = useState(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [loading, setLoading] = useState(true);

  // Request Modal State
  const [requestModalMentor, setRequestModalMentor] = useState(null);
  const [mentorAvailability, setMentorAvailability] = useState([]);
  const [mentorTimezone, setMentorTimezone] = useState('UTC');
  const [bookingDate, setBookingDate] = useState('');
  const [bookingTime, setBookingTime] = useState('14:00');
  const [durationMinutes, setDurationMinutes] = useState(60);
  const [requestNotes, setRequestNotes] = useState('');

  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { user } = useSelector((state) => state.auth);
  const { requestLoading, requestResult, error: requestError } = useSelector((state) => state.session);

  useEffect(() => {
    fetchInitialData();
  }, []);

  useEffect(() => {
    fetchMentors();
    const interval = setInterval(() => {
      fetchMentors(true);
    }, 30000);
    return () => clearInterval(interval);
  }, [selectedSkill, selectedCategory, searchQuery]);

  const fetchInitialData = async () => {
    try {
      const [catRes, skillRes] = await Promise.all([
        api.get('/categories'),
        api.get('/skills')
      ]);
      setCategories(catRes.data.data || []);
      setSkills(skillRes.data.data || []);
    } catch (err) {
      console.error('Failed to load metadata:', err);
    }
  };

  const fetchMentors = async (silent = false) => {
    if (!silent) setLoading(true);
    try {
      let params = {};
      if (selectedCategory) params.categoryId = selectedCategory.id;
      if (selectedSkill) params.skillId = selectedSkill.id;
      if (searchQuery) params.query = searchQuery;
      const res = await api.get('/mentors', { params });
      let allMentors = res.data.data || [];

      // Extra client-side validation
      if (selectedCategory) {
        allMentors = allMentors.filter(m => 
          m.teachingSkills?.some(s => 
            s.categoryId === selectedCategory.id ||
            s.categoryName?.toLowerCase() === selectedCategory.name?.toLowerCase() ||
            skills.find(sk => sk.id === s.id)?.category?.name?.toLowerCase() === selectedCategory.name?.toLowerCase()
          )
        );
      }

      setMentors(allMentors);
    } catch (err) {
      console.error('Failed to fetch mentors:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleOpenRequest = async (mentor) => {
    setRequestModalMentor(mentor);
    setMentorAvailability([]);
    setMentorTimezone('UTC');
    setRequestNotes('');
    setDurationMinutes(60);
    dispatch(clearRequestResult());
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    setBookingDate(tomorrow.toISOString().split('T')[0]);

    try {
      const [availRes, profRes] = await Promise.all([
        api.get(`/availability/${mentor.id}`),
        api.get(`/profiles/${mentor.id}`),
      ]);
      setMentorAvailability(availRes.data.data || []);
      setMentorTimezone(profRes.data.data?.timezone || 'UTC');
    } catch (_) {}
  };

  const handleConfirmRequest = async (e) => {
    e.preventDefault();
    if (!requestModalMentor) return;

    // Interpret chosen date & time in user's local timezone and convert to UTC ISO
    const startDate = new Date(`${bookingDate}T${bookingTime}:00`);
    const endDate = new Date(startDate.getTime() + durationMinutes * 60 * 1000);

    const skillId = selectedSkill
      ? selectedSkill.id
      : (requestModalMentor.teachingSkills?.[0]?.id || skills[0]?.id);

    const payload = {
      skillId: skillId,
      preferredMentorId: requestModalMentor.id,
      startTime: startDate.toISOString(),
      endTime: endDate.toISOString(),
      notes: requestNotes.trim()
    };

    dispatch(sendSessionRequest(payload));
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Header Banner */}
      <div className="theme-card p-8 rounded-3xl space-y-4 relative overflow-hidden">
        <div className="max-w-3xl space-y-3">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-semibold bg-indigo-50 dark:bg-indigo-950/40 text-indigo-600 dark:text-indigo-400 border border-indigo-200 dark:border-indigo-800">
            <Zap className="w-3.5 h-3.5" />
            <span>Peer-to-Peer Skill Credit Network</span>
          </div>
          <h1 className="text-3xl font-extrabold text-main tracking-tight sm:text-4xl">
            Find Mentors. Send Requests. Trade Knowledge.
          </h1>
          <p className="text-xs sm:text-sm text-muted leading-relaxed">
            Send session requests to verified mentors. Mentors accept or decline. Upon acceptance, the ACSE Concurrency Engine locks your time slot and holds escrow atomically.
          </p>

          {/* Search bar */}
          <div className="relative pt-2">
            <Search className="w-4 h-4 text-slate-400 absolute left-4 top-5" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search by mentor name, skill (e.g. Java, Creative Writing, Figma, Physics)..."
              className="w-full pl-11 pr-4 py-3 rounded-2xl theme-input text-xs font-medium focus:outline-none"
            />
          </div>
        </div>
      </div>

      {/* Category Pills (14 Categories) */}
      <div className="space-y-3">
        <div className="flex items-center justify-between">
          <h3 className="text-xs font-bold uppercase tracking-wider text-muted flex items-center gap-1.5">
            <Filter className="w-3.5 h-3.5 text-indigo-600 dark:text-indigo-400" /> Skill Categories ({categories.length})
          </h3>
          {(selectedCategory || selectedSkill) && (
            <button
              onClick={() => { setSelectedCategory(null); setSelectedSkill(null); setSearchQuery(''); }}
              className="text-xs text-indigo-600 dark:text-indigo-400 hover:underline font-semibold"
            >
              Clear Filters
            </button>
          )}
        </div>
        <div className="flex items-center gap-2 overflow-x-auto pb-2 scrollbar-none">
          <button
            onClick={() => { setSelectedCategory(null); setSelectedSkill(null); }}
            className={`px-3.5 py-2 rounded-xl text-xs font-semibold whitespace-nowrap transition-all ${
              !selectedCategory && !selectedSkill
                ? 'bg-indigo-600 text-white shadow-md'
                : 'theme-card hover:border-indigo-500'
            }`}
          >
            All Categories
          </button>
          {categories.map((cat) => (
            <button
              key={cat.id}
              onClick={() => {
                setSelectedCategory(cat);
                setSelectedSkill(null);
              }}
              className={`px-3.5 py-2 rounded-xl text-xs font-semibold whitespace-nowrap transition-all ${
                selectedCategory?.id === cat.id
                  ? 'bg-indigo-600 text-white shadow-md'
                  : 'theme-card hover:border-indigo-500'
              }`}
            >
              {cat.name}
            </button>
          ))}
        </div>
      </div>

      {/* Mentor Cards Grid */}
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-bold text-main flex items-center gap-2">
            <Award className="w-5 h-5 text-indigo-600 dark:text-indigo-400" /> Verified Candidate Mentors
            <span className="text-xs font-medium text-muted">({mentors.length} available)</span>
          </h2>
        </div>

        {loading ? (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {[1, 2, 3].map((i) => (
              <div key={i} className="theme-card p-6 rounded-2xl animate-pulse h-64"></div>
            ))}
          </div>
        ) : mentors.length === 0 ? (
          <div className="theme-card p-12 text-center rounded-2xl space-y-2">
            <p className="text-sm font-semibold text-muted">No mentors match your selected category or search filter.</p>
            <button onClick={() => { setSelectedCategory(null); setSelectedSkill(null); setSearchQuery(''); }} className="text-xs text-indigo-600 dark:text-indigo-400 font-bold hover:underline">
              Reset Filters
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {mentors.map((mentor) => (
              <div
                key={mentor.id}
                className="theme-card p-6 rounded-2xl hover:border-indigo-500/50 transition-all flex flex-col justify-between group"
              >
                <div className="space-y-4">
                  {/* Avatar & Info */}
                  <div className="flex items-start justify-between">
                    <div className="flex items-center gap-3">
                      <div className="w-12 h-12 rounded-2xl bg-indigo-600 text-white flex items-center justify-center font-extrabold text-base shadow-md">
                        {mentor.fullName.charAt(0)}
                      </div>
                      <div>
                        <h3 className="font-bold text-main text-base group-hover:text-indigo-600 dark:group-hover:text-indigo-400 transition-colors">
                          {mentor.fullName}
                        </h3>
                        <p className="text-xs text-muted line-clamp-1">{mentor.headline || 'Skill Ledger Mentor'}</p>
                      </div>
                    </div>
                    {/* ACSE Candidate Score */}
                    <div className="text-right">
                      <span className="text-[9px] text-muted block font-mono uppercase">ACSE Score</span>
                      <span className="text-xs font-bold text-indigo-600 dark:text-indigo-400 bg-indigo-50 dark:bg-indigo-950/40 px-2 py-0.5 rounded-full border border-indigo-200 dark:border-indigo-800">
                        {mentor.rankScore?.toFixed(1) || '85.0'} pts
                      </span>
                    </div>
                  </div>

                  {/* Skills tags with proficiency levels */}
                  <div className="space-y-1">
                    <span className="text-[10px] uppercase font-bold text-muted block">Teaching Skills & Levels</span>
                    <div className="flex flex-wrap gap-1.5">
                      {mentor.teachingSkills?.map((s, idx) => (
                        <span
                          key={idx}
                          className="text-[11px] theme-input text-main px-2.5 py-1 rounded-lg font-semibold"
                        >
                          {s.name} • <span className="text-indigo-600 dark:text-indigo-400 font-bold">{s.proficiencyLevel}</span>
                        </span>
                      ))}
                    </div>
                  </div>

                  {/* Rating & Rate */}
                  <div className="flex items-center justify-between pt-2 text-xs border-t border-slate-200 dark:border-slate-800 text-slate-500">
                    <div className="flex items-center gap-1 text-amber-500 font-bold">
                      <Star className="w-4 h-4 fill-amber-500" />
                      <span>{mentor.ratingAverage?.toFixed(1) || '5.0'}</span>
                      <span className="text-slate-400 font-normal">({mentor.totalReviews} reviews)</span>
                    </div>
                    <div className="text-emerald-600 dark:text-emerald-400 font-bold">
                      {mentor.hourlyCreditRate || 1} Credit / hr
                    </div>
                  </div>
                </div>

                {/* Request Button */}
                <div className="pt-4 mt-4 border-t border-slate-200 dark:border-slate-800">
                  {mentor.id === user?.userId ? (
                    <button
                      onClick={() => navigate('/profile')}
                      className="w-full py-2.5 px-4 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 hover:bg-emerald-100 dark:hover:bg-emerald-900/40 text-emerald-700 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-700 text-xs font-bold transition-all flex items-center justify-center gap-2"
                    >
                      <span>Your Mentor Profile — Edit Skills & Slots</span>
                    </button>
                  ) : (
                    <button
                      onClick={() => handleOpenRequest(mentor)}
                      className="w-full py-2.5 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold transition-all flex items-center justify-center gap-2 shadow-md"
                    >
                      <Send className="w-3.5 h-3.5" />
                      <span>Send Session Request</span>
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Request Modal */}
      {requestModalMentor && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <div className="theme-card w-full max-w-lg p-6 rounded-3xl shadow-2xl space-y-5 relative">
            <div className="flex items-start justify-between">
              <div>
                <span className="text-[10px] uppercase font-mono tracking-wider text-indigo-600 dark:text-indigo-400 font-bold">Session Request</span>
                <h3 className="text-lg font-extrabold text-slate-900 dark:text-slate-100">
                  Request Session with {requestModalMentor.fullName}
                </h3>
              </div>
              <button
                onClick={() => setRequestModalMentor(null)}
                className="text-slate-400 hover:text-slate-600 dark:hover:text-white p-1"
              >
                ✕
              </button>
            </div>

            {requestResult ? (
              <div className="space-y-4 bg-indigo-50 dark:bg-indigo-950/40 border border-indigo-200 dark:border-indigo-800 p-4 rounded-2xl">
                <div className="flex items-center gap-2 text-indigo-600 dark:text-indigo-400 font-bold text-sm">
                  <CheckCircle2 className="w-5 h-5" /> Request Sent to Mentor!
                </div>
                <p className="text-xs text-slate-700 dark:text-slate-300">
                  Your request is in <strong className="text-amber-600 dark:text-amber-400">PENDING</strong> state. No credits or slots have been locked yet. When {requestModalMentor.fullName} accepts, the ACSE engine will automatically lock your slot and hold 1 Credit in escrow.
                </p>
                <button
                  onClick={() => { setRequestModalMentor(null); navigate('/sessions'); }}
                  className="w-full py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold transition-colors"
                >
                  View in Sessions Dashboard
                </button>
              </div>
            ) : (
              <form onSubmit={handleConfirmRequest} className="space-y-4">
                {requestError && (
                  <div className="bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/30 text-red-600 dark:text-red-300 p-3 rounded-xl text-xs flex items-center gap-2">
                    <AlertTriangle className="w-4 h-4 flex-shrink-0" />
                    <span>{requestError}</span>
                  </div>
                )}

                <div>
                  <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Target Skill</label>
                  <select
                    className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none font-semibold"
                    value={selectedSkill?.id || requestModalMentor.teachingSkills?.[0]?.id || ''}
                    onChange={(e) => {
                      const s = skills.find(x => x.id === e.target.value);
                      if (s) setSelectedSkill(s);
                    }}
                  >
                    {requestModalMentor.teachingSkills?.map((s, idx) => (
                      <option key={idx} value={s.id}>
                        {s.name} ({s.proficiencyLevel})
                      </option>
                    ))}
                  </select>
                </div>

                {/* Mentor Availability Preview */}
                {mentorAvailability.length > 0 && (
                  <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-900/70 border border-slate-200 dark:border-slate-800 space-y-1.5">
                    <span className="text-[10px] font-bold uppercase tracking-wider text-slate-500 block">
                      Mentor Available Slots ({mentorTimezone})
                    </span>
                    <div className="flex flex-wrap gap-1.5">
                      {mentorAvailability.map((slot) => (
                        <span key={slot.id} className="text-[10px] font-semibold px-2 py-0.5 rounded-lg bg-indigo-50 dark:bg-indigo-950/50 text-indigo-700 dark:text-indigo-300 border border-indigo-200 dark:border-indigo-800">
                          {slot.dayOfWeek.slice(0, 3)} {slot.startTime.slice(0, 5)}–{slot.endTime.slice(0, 5)}
                        </span>
                      ))}
                    </div>
                  </div>
                )}

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Date</label>
                    <input
                      type="date"
                      required
                      min={new Date().toISOString().split('T')[0]}
                      value={bookingDate}
                      onChange={(e) => setBookingDate(e.target.value)}
                      className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Start Time (Local)</label>
                    <input
                      type="time"
                      required
                      value={bookingTime}
                      onChange={(e) => setBookingTime(e.target.value)}
                      className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Duration</label>
                    <select
                      value={durationMinutes}
                      onChange={(e) => setDurationMinutes(Number(e.target.value))}
                      className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none font-semibold"
                    >
                      <option value={30}>30 minutes</option>
                      <option value={45}>45 minutes</option>
                      <option value={60}>60 minutes</option>
                      <option value={90}>90 minutes</option>
                      <option value={120}>120 minutes</option>
                    </select>
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Session Purpose / Topic *</label>
                  <textarea
                    rows={2}
                    required
                    minLength={5}
                    value={requestNotes}
                    onChange={(e) => setRequestNotes(e.target.value)}
                    placeholder="Specify what topic or goal you'd like to cover in this mentorship session..."
                    className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none"
                  />
                </div>

                <div className="p-3 bg-slate-50 dark:bg-slate-900/80 rounded-xl border border-slate-200 dark:border-slate-800 text-xs space-y-1 text-slate-600 dark:text-slate-400">
                  <div className="flex justify-between">
                    <span>Initial Status:</span>
                    <span className="font-bold text-amber-600 dark:text-amber-400">PENDING (No Credit Lock)</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Credit Escrow on Accept:</span>
                    <span className="font-bold text-emerald-600 dark:text-emerald-400">{Math.max(1, Math.ceil(durationMinutes / 60))} Credit(s)</span>
                  </div>
                </div>

                <button
                  type="submit"
                  disabled={requestLoading}
                  className="w-full py-3 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs shadow-md transition-all flex items-center justify-center gap-2"
                >
                  {requestLoading ? (
                    <span>Sending Request...</span>
                  ) : (
                    <>
                      <Send className="w-4 h-4" />
                      <span>Send Session Request to {requestModalMentor.fullName}</span>
                    </>
                  )}
                </button>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
