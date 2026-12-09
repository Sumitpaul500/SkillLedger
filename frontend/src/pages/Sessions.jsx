import React, { useEffect, useState, useCallback } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useSearchParams } from 'react-router-dom';
import api from '../services/api';
import {
  fetchMySessions,
  fetchIncomingRequests,
  acceptSessionRequest,
  rejectSessionRequest,
  cancelSession,
  completeSession,
  requestReschedule,
  acceptReschedule,
  declineReschedule,
} from '../store/sessionSlice';
import {
  Calendar, Clock, User, CheckCircle2, XCircle, Inbox,
  AlertTriangle, Video, RefreshCw, Star
} from 'lucide-react';
import AcseBadge from '../components/AcseBadge';
import VideoCallModal from '../components/VideoCallModal';

const STATUS_TABS = [
  'ALL',
  'PENDING',
  'CONFIRMED',
  'RESCHEDULE_REQUESTED',
  'IN_PROGRESS',
  'SETTLED',
  'REJECTED',
  'CANCELLED',
  'EXPIRED',
];

export default function Sessions() {
  const dispatch = useDispatch();
  const [searchParams, setSearchParams] = useSearchParams();
  const { sessions, incomingRequests, loading, actionLoading, error } = useSelector((state) => state.session);
  const { user } = useSelector((state) => state.auth);

  const [mainTab, setMainTab] = useState('MY_SESSIONS');
  const [filterTab, setFilterTab] = useState('ALL');
  const [localError, setLocalError] = useState(null);
  const [nowMs, setNowMs] = useState(Date.now());

  // Accept/Reject Modal
  const [responseNotesModal, setResponseNotesModal] = useState(null);
  const [responseNotes, setResponseNotes] = useState('');

  // Reschedule Modal
  const [rescheduleModal, setRescheduleModal] = useState(null);
  const [reschedDate, setReschedDate] = useState('');
  const [reschedTime, setReschedTime] = useState('14:00');
  const [reschedDuration, setReschedDuration] = useState(60);
  const [reschedReason, setReschedReason] = useState('');

  // Video Call Modal
  const [joinInfo, setJoinInfo] = useState(null);
  const [joiningId, setJoiningId] = useState(null);

  // Review Modal
  const [reviewModal, setReviewModal] = useState(null);
  const [reviewRating, setReviewRating] = useState(5);
  const [reviewComment, setReviewComment] = useState('');
  const [reviewSuccess, setReviewSuccess] = useState(null);

  useEffect(() => {
    dispatch(fetchMySessions());
    dispatch(fetchIncomingRequests());

    const poll = setInterval(() => {
      dispatch(fetchMySessions());
      dispatch(fetchIncomingRequests());
      setNowMs(Date.now());
    }, 15000);

    const clockTick = setInterval(() => setNowMs(Date.now()), 30000);
    return () => {
      clearInterval(poll);
      clearInterval(clockTick);
    };
  }, [dispatch]);

  const handleJoinSession = useCallback(async (sessionId) => {
    setLocalError(null);
    setJoiningId(sessionId);
    try {
      const res = await api.get(`/sessions/${sessionId}/join`);
      setJoinInfo(res.data.data);
      dispatch(fetchMySessions());
    } catch (err) {
      setLocalError(err.response?.data?.message || 'Unable to join video session.');
    } finally {
      setJoiningId(null);
    }
  }, [dispatch]);

  useEffect(() => {
    const joinParam = searchParams.get('join');
    if (joinParam) {
      handleJoinSession(joinParam);
      searchParams.delete('join');
      setSearchParams(searchParams, { replace: true });
    }
  }, [searchParams, setSearchParams, handleJoinSession]);

  const handleOpenActionModal = (session, action) => {
    setResponseNotesModal({ session, action });
    setResponseNotes('');
  };

  const handleConfirmAction = async (e) => {
    e.preventDefault();
    if (!responseNotesModal) return;
    const { session, action } = responseNotesModal;

    if (action === 'ACCEPT') {
      await dispatch(acceptSessionRequest({ sessionId: session.id, responseNotes }));
    } else {
      await dispatch(rejectSessionRequest({ sessionId: session.id, responseNotes }));
    }
    setResponseNotesModal(null);
  };

  const handleOpenReschedule = (session) => {
    setRescheduleModal(session);
    const tomorrow = new Date(Date.now() + 24 * 60 * 60 * 1000);
    setReschedDate(tomorrow.toISOString().split('T')[0]);
    setReschedTime('14:00');
    setReschedDuration(session.durationMinutes || 60);
    setReschedReason('');
  };

  const handleSubmitReschedule = async (e) => {
    e.preventDefault();
    if (!rescheduleModal) return;
    const start = new Date(`${reschedDate}T${reschedTime}:00`);
    const end = new Date(start.getTime() + reschedDuration * 60 * 1000);
    await dispatch(requestReschedule({
      sessionId: rescheduleModal.id,
      startTime: start.toISOString(),
      endTime: end.toISOString(),
      reason: reschedReason,
    }));
    setRescheduleModal(null);
  };

  const handleCancelSession = (sessionId) => {
    if (window.confirm('Are you sure you want to cancel this session? Any reserved credit will be refunded to the learner immediately.')) {
      dispatch(cancelSession(sessionId));
    }
  };

  const handleCompleteSession = (sessionId) => {
    if (window.confirm('Confirm completion of session? Idempotent settlement will execute and transfer credits to the mentor.')) {
      dispatch(completeSession(sessionId));
    }
  };

  const handleSubmitReview = async (e) => {
    e.preventDefault();
    if (!reviewModal) return;
    setLocalError(null);
    try {
      await api.post('/reviews', {
        sessionId: reviewModal.id,
        rating: Number(reviewRating),
        comment: reviewComment,
      });
      setReviewSuccess('Thank you! Your review has been submitted.');
      setReviewModal(null);
      setReviewComment('');
    } catch (err) {
      setLocalError(err.response?.data?.message || 'Failed to submit review');
    }
  };

  const getJoinWindowState = (session) => {
    const startMs = new Date(session.startTime).getTime();
    const endMs = new Date(session.endTime).getTime();
    const openMs = startMs - 10 * 60 * 1000;
    const closeMs = endMs + 15 * 60 * 1000;
    const isActiveStatus = session.status === 'CONFIRMED' || session.status === 'ACCEPTED' || session.status === 'IN_PROGRESS';

    if (!isActiveStatus) return { visible: false, enabled: false };
    if (nowMs < openMs) {
      const mins = Math.ceil((openMs - nowMs) / 60000);
      const label = mins > 60 ? `Opens 10m before start` : `Opens in ${mins}m`;
      return { visible: true, enabled: false, label };
    }
    if (nowMs > closeMs) {
      return { visible: true, enabled: false, label: 'Session Window Ended' };
    }
    return { visible: true, enabled: true, label: 'Join Video Session' };
  };

  const getStatusBadgeClasses = (status) => {
    switch (status) {
      case 'PENDING':
        return 'bg-amber-50 dark:bg-amber-500/10 text-amber-700 dark:text-amber-300 border-amber-200 dark:border-amber-500/20';
      case 'CONFIRMED':
      case 'ACCEPTED':
        return 'bg-indigo-50 dark:bg-indigo-500/10 text-indigo-700 dark:text-indigo-300 border-indigo-200 dark:border-indigo-500/20';
      case 'IN_PROGRESS':
        return 'bg-sky-50 dark:bg-sky-500/10 text-sky-700 dark:text-sky-300 border-sky-200 dark:border-sky-500/20';
      case 'RESCHEDULE_REQUESTED':
        return 'bg-purple-50 dark:bg-purple-500/10 text-purple-700 dark:text-purple-300 border-purple-200 dark:border-purple-500/20';
      case 'SETTLED':
      case 'COMPLETED':
        return 'bg-emerald-50 dark:bg-emerald-500/10 text-emerald-700 dark:text-emerald-300 border-emerald-200 dark:border-emerald-500/20';
      default:
        return 'bg-red-50 dark:bg-red-500/10 text-red-700 dark:text-red-300 border-red-200 dark:border-red-500/20';
    }
  };

  const filteredSessions = sessions.filter((s) => {
    if (filterTab === 'ALL') return true;
    if (filterTab === 'SETTLED') return s.status === 'SETTLED' || s.status === 'COMPLETED';
    if (filterTab === 'CONFIRMED') return s.status === 'CONFIRMED' || s.status === 'ACCEPTED';
    return s.status === filterTab;
  });

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      {/* Top Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 theme-card p-6 rounded-3xl">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900 dark:text-slate-100 flex items-center gap-2">
            <Calendar className="w-6 h-6 text-indigo-600 dark:text-indigo-400" /> Session & Request Management
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Manage incoming session requests, reschedules, live video calls, and ACSE escrow locks.
          </p>
        </div>

        {/* View Switcher Tabs */}
        <div className="flex items-center gap-2 bg-slate-100 dark:bg-slate-800 p-1.5 rounded-2xl border border-slate-200 dark:border-slate-700">
          <button
            onClick={() => setMainTab('MY_SESSIONS')}
            className={`px-4 py-2 rounded-xl text-xs font-bold transition-all ${
              mainTab === 'MY_SESSIONS'
                ? 'bg-white dark:bg-slate-900 text-indigo-600 dark:text-indigo-400 shadow-md'
                : 'text-slate-600 dark:text-slate-400 hover:text-slate-900'
            }`}
          >
            My Sessions ({sessions.length})
          </button>

          <button
            onClick={() => setMainTab('INCOMING_REQUESTS')}
            className={`px-4 py-2 rounded-xl text-xs font-bold relative transition-all ${
              mainTab === 'INCOMING_REQUESTS'
                ? 'bg-white dark:bg-slate-900 text-indigo-600 dark:text-indigo-400 shadow-md'
                : 'text-slate-600 dark:text-slate-400 hover:text-slate-900'
            }`}
          >
            <span className="flex items-center gap-1.5">
              <Inbox className="w-4 h-4" /> Incoming Requests
              {incomingRequests.length > 0 && (
                <span className="px-1.5 py-0.5 text-[10px] font-extrabold bg-amber-500 text-white rounded-full">
                  {incomingRequests.length}
                </span>
              )}
            </span>
          </button>
        </div>
      </div>

      {(error || localError) && (
        <div className="bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/30 text-red-600 dark:text-red-300 p-4 rounded-2xl text-xs flex items-center gap-2">
          <AlertTriangle className="w-4 h-4 flex-shrink-0" />
          <span>{localError || error}</span>
        </div>
      )}

      {reviewSuccess && (
        <div className="bg-emerald-50 dark:bg-emerald-500/10 border border-emerald-200 dark:border-emerald-500/30 text-emerald-700 dark:text-emerald-300 p-4 rounded-2xl text-xs flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 flex-shrink-0" />
          <span>{reviewSuccess}</span>
        </div>
      )}

      {/* MAIN TAB 1: MY SESSIONS */}
      {mainTab === 'MY_SESSIONS' && (
        <div className="space-y-6">
          <div className="flex items-center gap-1.5 overflow-x-auto pb-1 scrollbar-none">
            {STATUS_TABS.map((tab) => (
              <button
                key={tab}
                onClick={() => setFilterTab(tab)}
                className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold whitespace-nowrap transition-all ${
                  filterTab === tab
                    ? 'bg-indigo-600 text-white shadow-sm'
                    : 'bg-white dark:bg-slate-800 text-slate-600 dark:text-slate-400 border border-slate-200 dark:border-slate-700'
                }`}
              >
                {tab.replace('_', ' ')}
              </button>
            ))}
          </div>

          {loading ? (
            <div className="space-y-4">
              {[1, 2].map((i) => (
                <div key={i} className="theme-card p-6 rounded-2xl animate-pulse h-36" />
              ))}
            </div>
          ) : filteredSessions.length === 0 ? (
            <div className="theme-card p-12 text-center rounded-2xl space-y-2">
              <Calendar className="w-10 h-10 text-slate-400 mx-auto" />
              <h3 className="text-sm font-bold text-slate-700 dark:text-slate-300">No sessions in this view</h3>
              <p className="text-xs text-slate-500">Explore mentors to send a session request.</p>
            </div>
          ) : (
            <div className="space-y-4">
              {filteredSessions.map((session) => {
                const isLearner = session.learner?.id === user?.userId;
                const otherParty = isLearner ? session.mentor : session.learner;
                const joinState = getJoinWindowState(session);
                const canAcceptReschedule =
                  session.status === 'RESCHEDULE_REQUESTED' &&
                  session.rescheduleRequestedBy !== user?.userId;

                return (
                  <div key={session.id} className="theme-card p-6 rounded-2xl space-y-4">
                    <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                      {/* Info */}
                      <div className="space-y-2 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <AcseBadge session={session} />
                          <span className={`text-[10px] font-bold px-2.5 py-0.5 rounded-full uppercase tracking-wider border ${getStatusBadgeClasses(session.status)}`}>
                            {session.status.replace('_', ' ')}
                          </span>
                        </div>

                        <h3 className="text-base font-extrabold text-slate-900 dark:text-slate-100">
                          {session.skill?.name || 'Skill Learning'}
                        </h3>

                        <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500 dark:text-slate-400">
                          <span className="flex items-center gap-1 font-medium">
                            <User className="w-3.5 h-3.5 text-indigo-600 dark:text-indigo-400" />
                            {isLearner ? 'Mentor:' : 'Learner:'}{' '}
                            <strong className="text-slate-900 dark:text-slate-200">{otherParty?.fullName}</strong>
                          </span>
                          <span className="flex items-center gap-1">
                            <Clock className="w-3.5 h-3.5 text-indigo-600 dark:text-indigo-400" />
                            {new Date(session.startTime).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })} ({session.durationMinutes} min)
                          </span>
                          <span className="text-emerald-600 dark:text-emerald-400 font-bold">
                            {session.creditAmount} Credit(s)
                          </span>
                        </div>

                        {session.learnerNotes && (
                          <div className="text-xs bg-slate-50 dark:bg-slate-800/60 p-2.5 rounded-xl text-slate-600 dark:text-slate-300 border border-slate-200 dark:border-slate-700">
                            <strong>Topic / Purpose:</strong> "{session.learnerNotes}"
                          </div>
                        )}
                        {session.mentorResponseNotes && (
                          <div className="text-xs bg-indigo-50 dark:bg-indigo-950/40 p-2.5 rounded-xl text-indigo-800 dark:text-indigo-300 border border-indigo-200 dark:border-indigo-800">
                            <strong>Mentor Response:</strong> "{session.mentorResponseNotes}"
                          </div>
                        )}
                        {session.status === 'RESCHEDULE_REQUESTED' && session.proposedStartTime && (
                          <div className="text-xs bg-purple-50 dark:bg-purple-950/40 p-3 rounded-xl text-purple-800 dark:text-purple-200 border border-purple-200 dark:border-purple-800 space-y-1">
                            <div>
                              <strong>Proposed New Time:</strong>{' '}
                              {new Date(session.proposedStartTime).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })}
                            </div>
                            {session.rescheduleReason && (
                              <div><strong>Reason:</strong> "{session.rescheduleReason}"</div>
                            )}
                          </div>
                        )}
                      </div>

                      {/* Actions */}
                      <div className="flex flex-wrap items-center gap-2">
                        {joinState.visible && (
                          <button
                            onClick={() => handleJoinSession(session.id)}
                            disabled={!joinState.enabled || joiningId === session.id}
                            className={`px-4 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
                              joinState.enabled
                                ? 'bg-indigo-600 hover:bg-indigo-500 text-white shadow-md'
                                : 'bg-slate-100 dark:bg-slate-800 text-slate-400 border border-slate-200 dark:border-slate-700 cursor-not-allowed'
                            }`}
                          >
                            <Video className="w-4 h-4" />
                            {joiningId === session.id ? 'Joining...' : joinState.label}
                          </button>
                        )}

                        {canAcceptReschedule && (
                          <>
                            <button
                              onClick={() => dispatch(acceptReschedule(session.id))}
                              className="px-3.5 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-bold flex items-center gap-1"
                            >
                              <CheckCircle2 className="w-4 h-4" /> Accept New Time
                            </button>
                            <button
                              onClick={() => dispatch(declineReschedule(session.id))}
                              className="px-3.5 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 hover:bg-red-50 text-slate-700 dark:text-slate-300 hover:text-red-600 text-xs font-semibold border border-slate-200 dark:border-slate-700"
                            >
                              Decline Change
                            </button>
                          </>
                        )}

                        {session.status === 'PENDING' && !isLearner && (
                          <>
                            <button
                              onClick={() => handleOpenActionModal(session, 'ACCEPT')}
                              className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold flex items-center gap-1.5 shadow-md"
                            >
                              <CheckCircle2 className="w-4 h-4" /> Accept & Lock Slot
                            </button>
                            <button
                              onClick={() => handleOpenActionModal(session, 'REJECT')}
                              className="px-3.5 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 hover:bg-red-50 text-slate-700 dark:text-slate-300 hover:text-red-600 border border-slate-200 dark:border-slate-700 text-xs font-bold"
                            >
                              Decline
                            </button>
                          </>
                        )}

                        {(session.status === 'CONFIRMED' || session.status === 'PENDING') && (
                          <button
                            onClick={() => handleOpenReschedule(session)}
                            className="px-3.5 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 hover:bg-indigo-50 dark:hover:bg-indigo-950/40 text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700 text-xs font-semibold flex items-center gap-1"
                          >
                            <RefreshCw className="w-3.5 h-3.5" /> Reschedule
                          </button>
                        )}

                        {(session.status === 'CONFIRMED' || session.status === 'PENDING' || session.status === 'RESCHEDULE_REQUESTED') && (
                          <button
                            onClick={() => handleCancelSession(session.id)}
                            className="px-3.5 py-2 rounded-xl bg-red-50 dark:bg-red-500/10 hover:bg-red-100 text-red-600 dark:text-red-400 border border-red-200 dark:border-red-500/30 text-xs font-semibold transition-colors flex items-center gap-1"
                          >
                            <XCircle className="w-4 h-4" /> Cancel
                          </button>
                        )}

                        {(session.status === 'CONFIRMED' || session.status === 'IN_PROGRESS') && !isLearner && (
                          <button
                            onClick={() => handleCompleteSession(session.id)}
                            className="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-bold transition-colors flex items-center gap-1 shadow-md"
                          >
                            <CheckCircle2 className="w-4 h-4" /> Complete & Settle
                          </button>
                        )}

                        {(session.status === 'SETTLED' || session.status === 'COMPLETED') && isLearner && (
                          <button
                            onClick={() => { setReviewModal(session); setReviewRating(5); setReviewComment(''); }}
                            className="px-3.5 py-2 rounded-xl bg-amber-50 dark:bg-amber-500/10 text-amber-700 dark:text-amber-300 border border-amber-200 dark:border-amber-500/30 text-xs font-bold flex items-center gap-1"
                          >
                            <Star className="w-3.5 h-3.5 fill-amber-500" /> Leave Review
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* MAIN TAB 2: INCOMING REQUESTS FOR MENTOR */}
      {mainTab === 'INCOMING_REQUESTS' && (
        <div className="space-y-4">
          {incomingRequests.length === 0 ? (
            <div className="theme-card p-12 text-center rounded-2xl space-y-2">
              <Inbox className="w-10 h-10 text-slate-400 mx-auto" />
              <h3 className="text-sm font-bold text-slate-700 dark:text-slate-300">No incoming pending requests</h3>
              <p className="text-xs text-slate-500">Learner session requests sent to you will appear here for acceptance.</p>
            </div>
          ) : (
            incomingRequests.map((req) => (
              <div key={req.id} className="theme-card p-6 rounded-2xl space-y-4 border-l-4 border-l-amber-500">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                  <div className="space-y-2">
                    <div className="flex items-center gap-2">
                      <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-amber-50 dark:bg-amber-500/10 text-amber-700 dark:text-amber-300 border border-amber-200 dark:border-amber-500/30">
                        NEW PENDING REQUEST
                      </span>
                    </div>

                    <h3 className="text-base font-extrabold text-slate-900 dark:text-slate-100">
                      Learner: {req.learner?.fullName}
                    </h3>
                    <p className="text-xs text-slate-600 dark:text-slate-400">
                      Wants to learn <strong>{req.skill?.name}</strong> on{' '}
                      {new Date(req.startTime).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })} ({req.durationMinutes} min)
                    </p>

                    {req.learnerNotes && (
                      <div className="text-xs bg-slate-50 dark:bg-slate-800/60 p-3 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-300">
                        <strong>Topic:</strong> "{req.learnerNotes}"
                      </div>
                    )}
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      onClick={() => handleOpenReschedule(req)}
                      className="px-3.5 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700 text-xs font-bold"
                    >
                      Propose New Time
                    </button>
                    <button
                      onClick={() => handleOpenActionModal(req, 'REJECT')}
                      className="px-4 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 hover:bg-red-50 dark:hover:bg-red-500/10 text-slate-700 dark:text-slate-300 hover:text-red-600 border border-slate-200 dark:border-slate-700 text-xs font-bold transition-colors"
                    >
                      Decline Request
                    </button>
                    <button
                      onClick={() => handleOpenActionModal(req, 'ACCEPT')}
                      className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-bold transition-all shadow-md flex items-center gap-1.5"
                    >
                      <CheckCircle2 className="w-4 h-4" /> Accept & Lock Slot
                    </button>
                  </div>
                </div>
              </div>
            ))
          )}
        </div>
      )}

      {/* Response Notes Modal */}
      {responseNotesModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <div className="theme-card w-full max-w-md p-6 rounded-3xl space-y-4">
            <h3 className="text-base font-extrabold text-slate-900 dark:text-slate-100">
              {responseNotesModal.action === 'ACCEPT' ? 'Accept Session Request' : 'Decline Session Request'}
            </h3>
            <p className="text-xs text-slate-500">
              {responseNotesModal.action === 'ACCEPT'
                ? 'Accepting will lock the time slot, escrow credits, provision a unique video room, and email both participants.'
                : 'Declining will set the request status to REJECTED and notify the learner via email.'}
            </p>

            <form onSubmit={handleConfirmAction} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Response Message</label>
                <textarea
                  rows={3}
                  value={responseNotes}
                  onChange={(e) => setResponseNotes(e.target.value)}
                  placeholder="Optional message..."
                  className="w-full px-3 py-2 rounded-xl theme-input text-xs focus:outline-none"
                />
              </div>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setResponseNotesModal(null)}
                  className="flex-1 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={actionLoading}
                  className={`flex-1 py-2 rounded-xl text-white text-xs font-bold ${
                    responseNotesModal.action === 'ACCEPT' ? 'bg-indigo-600 hover:bg-indigo-500' : 'bg-red-600 hover:bg-red-500'
                  }`}
                >
                  {actionLoading ? 'Processing...' : responseNotesModal.action === 'ACCEPT' ? 'Confirm Acceptance' : 'Confirm Decline'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Reschedule Modal */}
      {rescheduleModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <div className="theme-card w-full max-w-md p-6 rounded-3xl space-y-4">
            <h3 className="text-base font-extrabold text-slate-900 dark:text-slate-100">Propose Alternative Time</h3>
            <form onSubmit={handleSubmitReschedule} className="space-y-4">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">New Date</label>
                  <input
                    type="date"
                    required
                    min={new Date().toISOString().split('T')[0]}
                    value={reschedDate}
                    onChange={(e) => setReschedDate(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl theme-input text-xs"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Start Time</label>
                  <input
                    type="time"
                    required
                    value={reschedTime}
                    onChange={(e) => setReschedTime(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl theme-input text-xs"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Duration</label>
                <select
                  value={reschedDuration}
                  onChange={(e) => setReschedDuration(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-xl theme-input text-xs font-semibold"
                >
                  <option value={30}>30 minutes</option>
                  <option value={45}>45 minutes</option>
                  <option value={60}>60 minutes</option>
                  <option value={90}>90 minutes</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1">Reason</label>
                <textarea
                  rows={2}
                  value={reschedReason}
                  onChange={(e) => setReschedReason(e.target.value)}
                  placeholder="Optional reason for rescheduling..."
                  className="w-full px-3 py-2 rounded-xl theme-input text-xs"
                />
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setRescheduleModal(null)}
                  className="flex-1 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-semibold"
                >
                  Cancel
                </button>
                <button type="submit" className="flex-1 py-2 rounded-xl bg-indigo-600 text-white text-xs font-bold">
                  Send Proposal
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Review Modal */}
      {reviewModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <div className="theme-card w-full max-w-md p-6 rounded-3xl space-y-4">
            <h3 className="text-base font-extrabold text-slate-900 dark:text-slate-100">
              Review {reviewModal.mentor?.fullName}
            </h3>
            <form onSubmit={handleSubmitReview} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold mb-1">Rating (1-5)</label>
                <select
                  value={reviewRating}
                  onChange={(e) => setReviewRating(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-xl theme-input text-xs font-semibold"
                >
                  <option value={5}>5 Stars — Exceptional</option>
                  <option value={4}>4 Stars — Very Good</option>
                  <option value={3}>3 Stars — Good</option>
                  <option value={2}>2 Stars — Fair</option>
                  <option value={1}>1 Star — Needs Improvement</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">Comment</label>
                <textarea
                  rows={3}
                  required
                  value={reviewComment}
                  onChange={(e) => setReviewComment(e.target.value)}
                  placeholder="Share your mentorship experience..."
                  className="w-full px-3 py-2 rounded-xl theme-input text-xs"
                />
              </div>
              <div className="flex items-center gap-2">
                <button type="button" onClick={() => setReviewModal(null)} className="flex-1 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-semibold">
                  Cancel
                </button>
                <button type="submit" className="flex-1 py-2 rounded-xl bg-indigo-600 text-white text-xs font-bold">
                  Submit Review
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Video Call Modal */}
      {joinInfo && <VideoCallModal joinInfo={joinInfo} onClose={() => setJoinInfo(null)} />}
    </div>
  );
}
