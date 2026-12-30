import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client.js';
import { ProficiencyBadge, StarRating } from '../components/Badges.jsx';

export default function MatchExplorerPage() {
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [selectedMatch, setSelectedMatch] = useState(null);
  const [proposalMessage, setProposalMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const loadMatches = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await api.getMatches();
      setMatches(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMatches();
  }, []);

  const openProposal = (match) => {
    setSelectedMatch(match);
    setProposalMessage(
      `Hi ${match.candidateName}! I'd love to swap my ${match.theyRequestSkillName} for your ${match.theyOfferSkillName}.`
    );
    setFeedback('');
  };

  const handleSendProposal = async (e) => {
    e.preventDefault();
    if (!selectedMatch) return;
    setSubmitting(true);
    setError('');
    try {
      // From my perspective: I OFFER what they REQUEST, and I REQUEST what they OFFER.
      await api.createSwap({
        receiverId: selectedMatch.candidateId,
        offeredSkillId: selectedMatch.theyRequestSkillId,
        requestedSkillId: selectedMatch.theyOfferSkillId,
        message: proposalMessage,
      });
      setFeedback(`Swap proposal sent to ${selectedMatch.candidateName}!`);
      setSelectedMatch(null);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Match Explorer</h1>
          <p className="mt-1 text-sm text-slate-500">
            Mutual partners ranked by <span className="font-mono text-xs text-slate-700">50 + (rating × 10) + proficiency</span>.
          </p>
        </div>
        <button type="button" onClick={loadMatches} className="btn-secondary">
          Refresh matches
        </button>
      </div>

      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>
      )}
      {feedback && (
        <div className="flex items-center justify-between rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
          <span>{feedback}</span>
          <Link to="/swaps" className="font-semibold underline">View My Swaps</Link>
        </div>
      )}

      {loading ? (
        <p className="text-sm text-slate-500">Finding mutual matches…</p>
      ) : matches.length === 0 ? (
        <div className="card p-10 text-center">
          <h2 className="text-lg font-semibold text-slate-900">No mutual matches yet</h2>
          <p className="mx-auto mt-2 max-w-md text-sm text-slate-500">
            Add at least one skill you <strong>OFFER</strong> and one you <strong>REQUEST</strong> on your profile
            so we can find partners with the exact reverse match.
          </p>
          <Link to="/profile" className="btn-primary mt-5">
            Update Profile &amp; Skills
          </Link>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          {matches.map((m) => (
            <article key={m.candidateId} className="card flex flex-col justify-between p-6">
              <div>
                <div className="flex items-start justify-between gap-4">
                  <div>
                    <h2 className="text-lg font-semibold text-slate-900">{m.candidateName}</h2>
                    <div className="mt-1">
                      <StarRating value={m.avgRating} count={m.reviewCount} />
                    </div>
                  </div>
                  <div className="rounded-xl bg-brand-50 px-3 py-1.5 text-right ring-1 ring-inset ring-brand-100">
                    <p className="text-[10px] font-semibold uppercase tracking-wide text-brand-600">Match Score</p>
                    <p className="text-lg font-bold leading-none text-brand-700 tabular-nums">{m.score}</p>
                  </div>
                </div>

                {m.candidateBio && (
                  <p className="mt-3 text-sm leading-relaxed text-slate-600">{m.candidateBio}</p>
                )}

                <div className="mt-4 rounded-lg border border-slate-200 bg-slate-50 p-3.5 text-sm">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-slate-500">They offer</span>
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-slate-900">{m.theyOfferSkillName}</span>
                      <ProficiencyBadge level={m.theirProficiency} />
                    </div>
                  </div>
                  <div className="my-2 border-t border-slate-200" />
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-slate-500">You offer</span>
                    <span className="font-semibold text-slate-900">{m.theyRequestSkillName}</span>
                  </div>
                </div>

                {/* Transparent score breakdown */}
                <div className="mt-3 flex flex-wrap gap-1.5 text-[11px] font-medium text-slate-600">
                  <span className="rounded-full bg-slate-100 px-2.5 py-0.5">
                    Mutual +{m.scoreBreakdown.baseMatch}
                  </span>
                  <span className="rounded-full bg-amber-50 px-2.5 py-0.5 text-amber-800">
                    Rating +{m.scoreBreakdown.ratingBonus}
                  </span>
                  <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-indigo-700">
                    Proficiency +{m.scoreBreakdown.proficiencyBonus}
                  </span>
                </div>

                {m.matchedPairs && m.matchedPairs.length > 1 && (
                  <p className="mt-2 text-xs text-slate-500">
                    +{m.matchedPairs.length - 1} more mutual skill pair(s) with {m.candidateName}
                  </p>
                )}
              </div>

              <button
                type="button"
                onClick={() => openProposal(m)}
                className="btn-primary mt-5 w-full"
              >
                Propose Swap
              </button>
            </article>
          ))}
        </div>
      )}

      {/* Proposal modal */}
      {selectedMatch && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4 backdrop-blur-sm">
          <div className="card w-full max-w-md p-6">
            <h3 className="text-lg font-semibold text-slate-900">
              Propose Swap with {selectedMatch.candidateName}
            </h3>
            <p className="mt-1 text-sm text-slate-600">
              You offer <strong>{selectedMatch.theyRequestSkillName}</strong> ↔ They offer{' '}
              <strong>{selectedMatch.theyOfferSkillName}</strong>
            </p>

            <form onSubmit={handleSendProposal} className="mt-4 space-y-4">
              <div>
                <label htmlFor="proposal-msg" className="label">Message</label>
                <textarea
                  id="proposal-msg"
                  rows={3}
                  className="input"
                  value={proposalMessage}
                  onChange={(e) => setProposalMessage(e.target.value)}
                />
              </div>
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setSelectedMatch(null)}
                  className="btn-secondary"
                >
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn-primary">
                  {submitting ? 'Sending…' : 'Send proposal'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
