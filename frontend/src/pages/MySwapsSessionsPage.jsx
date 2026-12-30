import React, { useCallback, useEffect, useState } from 'react';
import { api } from '../api/client.js';
import { StatusBadge } from '../components/Badges.jsx';
import { useAuth } from '../context/AuthContext.jsx';

const TABS = ['ALL', 'INCOMING', 'OUTGOING', 'ACCEPTED', 'COMPLETED'];

export default function MySwapsSessionsPage() {
  const { user, refreshUser } = useAuth();
  const [swaps, setSwaps] = useState([]);
  const [sessionsBySwap, setSessionsBySwap] = useState({});
  const [tab, setTab] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [sessionModalSwap, setSessionModalSwap] = useState(null);
  const [sessionForm, setSessionForm] = useState({
    scheduledAt: '',
    durationMinutes: 60,
    meetingLink: '',
    notes: '',
  });

  const [reviewModalSwap, setReviewModalSwap] = useState(null);
  const [reviewForm, setReviewForm] = useState({ rating: 5, comment: '' });

  const loadSwaps = useCallback(async () => {
    setError('');
    try {
      const data = await api.getMySwaps();
      setSwaps(data);

      // Load sessions for accepted & completed swaps in parallel
      const relevant = data.filter((s) => s.status === 'ACCEPTED' || s.status === 'COMPLETED');
      const entries = await Promise.all(
        relevant.map(async (s) => {
          try {
            const list = await api.getSessions(s.id);
            return [s.id, list];
          } catch {
            return [s.id, []];
          }
        })
      );
      setSessionsBySwap(Object.fromEntries(entries));
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadSwaps();
  }, [loadSwaps]);

  const handleTransition = async (swapId, nextStatus) => {
    setError('');
    setNotice('');
    try {
      const updated = await api.updateSwapStatus(swapId, nextStatus);
      setSwaps((prev) => prev.map((s) => (s.id === swapId ? updated : s)));
      setNotice(`Swap #${swapId} updated to ${nextStatus}.`);
    } catch (err) {
      setError(err.message);
    }
  };

  const handleScheduleSession = async (e) => {
    e.preventDefault();
    if (!sessionModalSwap) return;
    setError('');
    setNotice('');
    try {
      const isoDate = new Date(sessionForm.scheduledAt).toISOString();
      const created = await api.scheduleSession(sessionModalSwap.id, {
        scheduledAt: isoDate,
        durationMinutes: Number(sessionForm.durationMinutes),
        meetingLink: sessionForm.meetingLink,
        notes: sessionForm.notes,
      });
      setSessionsBySwap((prev) => ({
        ...prev,
        [sessionModalSwap.id]: [...(prev[sessionModalSwap.id] || []), created],
      }));
      setNotice('Session scheduled!');
      setSessionModalSwap(null);
      setSessionForm({ scheduledAt: '', durationMinutes: 60, meetingLink: '', notes: '' });
    } catch (err) {
      setError(err.message);
    }
  };

  const handleSubmitReview = async (e) => {
    e.preventDefault();
    if (!reviewModalSwap) return;
    setError('');
    setNotice('');
    try {
      await api.submitReview(reviewModalSwap.id, {
        rating: Number(reviewForm.rating),
        comment: reviewForm.comment,
      });
      await refreshUser();
      setNotice('Review submitted and rating updated!');
      setReviewModalSwap(null);
      setReviewForm({ rating: 5, comment: '' });
    } catch (err) {
      setError(err.message);
    }
  };

  const filtered = swaps.filter((s) => {
    if (tab === 'ALL') return true;
    if (tab === 'INCOMING') return s.receiverId === user?.id;
    if (tab === 'OUTGOING') return s.requesterId === user?.id;
    return s.status === tab;
  });

  if (loading) {
    return <p className="text-sm text-slate-500">Loading your swaps &amp; sessions…</p>;
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">My Swaps &amp; Sessions</h1>
        <p className="mt-1 text-sm text-slate-500">
          Track proposals, manage the swap workflow, schedule live sessions, and leave feedback.
        </p>
      </div>

      {/* Filter tabs */}
      <div className="flex flex-wrap gap-2">
        {TABS.map((t) => (
          <button
            key={t}
            type="button"
            onClick={() => setTab(t)}
            className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
              tab === t
                ? 'bg-slate-900 text-white'
                : 'bg-white text-slate-600 ring-1 ring-inset ring-slate-200 hover:bg-slate-50'
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>
      )}
      {notice && (
        <div className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</div>
      )}

      {filtered.length === 0 ? (
        <div className="card p-10 text-center text-sm text-slate-500">
          No swaps in this view yet. Visit <strong>Match Explorer</strong> to propose a skill swap.
        </div>
      ) : (
        <div className="space-y-4">
          {filtered.map((s) => {
            const isRequester = s.requesterId === user?.id;
            const isReceiver = s.receiverId === user?.id;
            const partnerName = isRequester ? s.receiverName : s.requesterName;
            const sessions = sessionsBySwap[s.id] || [];

            return (
              <article key={s.id} className="card p-6">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="text-base font-semibold text-slate-900">
                        Swap with {partnerName}
                      </h2>
                      <StatusBadge status={s.status} />
                      <span className="rounded bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                        {isRequester ? 'Outgoing' : 'Incoming'}
                      </span>
                    </div>
                    <p className="mt-1.5 text-sm text-slate-600">
                      <strong>{s.requesterName}</strong> offers <strong>{s.offeredSkillName}</strong> ↔{' '}
                      <strong>{s.receiverName}</strong> offers <strong>{s.requestedSkillName}</strong>
                    </p>
                    {s.message && (
                      <p className="mt-2 rounded-lg bg-slate-50 px-3 py-2 text-sm italic text-slate-600">
                        “{s.message}”
                      </p>
                    )}
                  </div>

                  {/* State machine action buttons matching backend rules */}
                  <div className="flex flex-wrap gap-2">
                    {s.status === 'PENDING' && isReceiver && (
                      <>
                        <button type="button" onClick={() => handleTransition(s.id, 'ACCEPTED')} className="btn-primary py-1.5 text-xs">
                          Accept
                        </button>
                        <button type="button" onClick={() => handleTransition(s.id, 'REJECTED')} className="btn-danger">
                          Reject
                        </button>
                      </>
                    )}
                    {s.status === 'PENDING' && isRequester && (
                      <button type="button" onClick={() => handleTransition(s.id, 'CANCELLED')} className="btn-secondary py-1.5 text-xs">
                        Cancel Request
                      </button>
                    )}
                    {s.status === 'ACCEPTED' && (
                      <>
                        <button type="button" onClick={() => setSessionModalSwap(s)} className="btn-secondary py-1.5 text-xs">
                          + Schedule Session
                        </button>
                        <button type="button" onClick={() => handleTransition(s.id, 'COMPLETED')} className="btn-primary py-1.5 text-xs">
                          Mark Completed
                        </button>
                        <button type="button" onClick={() => handleTransition(s.id, 'CANCELLED')} className="btn-danger">
                          Cancel
                        </button>
                      </>
                    )}
                    {s.status === 'COMPLETED' && (
                      <button type="button" onClick={() => setReviewModalSwap(s)} className="btn-primary py-1.5 text-xs">
                        Leave Review
                      </button>
                    )}
                  </div>
                </div>

                {/* Sessions list */}
                {sessions.length > 0 && (
                  <div className="mt-4 border-t border-slate-100 pt-4">
                    <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                      Scheduled Sessions ({sessions.length})
                    </h3>
                    <div className="mt-2 grid grid-cols-1 gap-2 sm:grid-cols-2">
                      {sessions.map((sess) => (
                        <div key={sess.id} className="rounded-lg border border-slate-200 bg-slate-50 p-3 text-sm">
                          <p className="font-semibold text-slate-900">
                            {new Date(sess.scheduledAt).toLocaleString()} ({sess.durationMinutes} min)
                          </p>
                          {sess.meetingLink && (
                            <a
                              href={sess.meetingLink}
                              target="_blank"
                              rel="noreferrer"
                              className="mt-0.5 block truncate text-xs font-medium text-brand-600 hover:underline"
                            >
                              {sess.meetingLink}
                            </a>
                          )}
                          {sess.notes && <p className="mt-1 text-xs text-slate-600">{sess.notes}</p>}
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </article>
            );
          })}
        </div>
      )}

      {/* Schedule Session modal */}
      {sessionModalSwap && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4 backdrop-blur-sm">
          <div className="card w-full max-w-md p-6">
            <h3 className="text-lg font-semibold text-slate-900">Schedule Session</h3>
            <form onSubmit={handleScheduleSession} className="mt-4 space-y-4">
              <div>
                <label htmlFor="sess-at" className="label">Date &amp; Time</label>
                <input
                  id="sess-at"
                  type="datetime-local"
                  required
                  className="input"
                  value={sessionForm.scheduledAt}
                  onChange={(e) => setSessionForm((p) => ({ ...p, scheduledAt: e.target.value }))}
                />
              </div>
              <div>
                <label htmlFor="sess-dur" className="label">Duration (minutes)</label>
                <input
                  id="sess-dur"
                  type="number"
                  min={15}
                  max={480}
                  required
                  className="input"
                  value={sessionForm.durationMinutes}
                  onChange={(e) => setSessionForm((p) => ({ ...p, durationMinutes: e.target.value }))}
                />
              </div>
              <div>
                <label htmlFor="sess-link" className="label">Meeting Link</label>
                <input
                  id="sess-link"
                  type="url"
                  className="input"
                  placeholder="https://meet.google.com/..."
                  value={sessionForm.meetingLink}
                  onChange={(e) => setSessionForm((p) => ({ ...p, meetingLink: e.target.value }))}
                />
              </div>
              <div>
                <label htmlFor="sess-notes" className="label">Notes (optional)</label>
                <textarea
                  id="sess-notes"
                  rows={2}
                  className="input"
                  value={sessionForm.notes}
                  onChange={(e) => setSessionForm((p) => ({ ...p, notes: e.target.value }))}
                />
              </div>
              <div className="flex justify-end gap-2">
                <button type="button" onClick={() => setSessionModalSwap(null)} className="btn-secondary">
                  Cancel
                </button>
                <button type="submit" className="btn-primary">Save Session</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Leave Review modal */}
      {reviewModalSwap && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4 backdrop-blur-sm">
          <div className="card w-full max-w-md p-6">
            <h3 className="text-lg font-semibold text-slate-900">Leave a Review</h3>
            <form onSubmit={handleSubmitReview} className="mt-4 space-y-4">
              <div>
                <span className="label">Rating</span>
                <div className="flex gap-2">
                  {[1, 2, 3, 4, 5].map((star) => (
                    <button
                      key={star}
                      type="button"
                      onClick={() => setReviewForm((p) => ({ ...p, rating: star }))}
                      className={`h-10 w-10 rounded-lg text-lg transition ${
                        star <= reviewForm.rating
                          ? 'bg-amber-100 text-amber-500 ring-1 ring-amber-300'
                          : 'bg-slate-100 text-slate-400 hover:bg-slate-200'
                      }`}
                    >
                      ★
                    </button>
                  ))}
                </div>
              </div>
              <div>
                <label htmlFor="rev-comment" className="label">Comment</label>
                <textarea
                  id="rev-comment"
                  rows={3}
                  className="input"
                  placeholder="How was the swap experience?"
                  value={reviewForm.comment}
                  onChange={(e) => setReviewForm((p) => ({ ...p, comment: e.target.value }))}
                />
              </div>
              <div className="flex justify-end gap-2">
                <button type="button" onClick={() => setReviewModalSwap(null)} className="btn-secondary">
                  Cancel
                </button>
                <button type="submit" className="btn-primary">Submit Review</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
