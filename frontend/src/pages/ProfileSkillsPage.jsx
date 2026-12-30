import React, { useCallback, useEffect, useState } from 'react';
import { api } from '../api/client.js';
import { ProficiencyBadge, StarRating } from '../components/Badges.jsx';
import { useAuth } from '../context/AuthContext.jsx';

const PROFICIENCY_OPTIONS = ['BEGINNER', 'INTERMEDIATE', 'EXPERT'];

export default function ProfileSkillsPage() {
  const { user, refreshUser } = useAuth();

  const [profileForm, setProfileForm] = useState({ name: '', bio: '' });
  const [profileMsg, setProfileMsg] = useState('');
  const [savingProfile, setSavingProfile] = useState(false);

  const [catalog, setCatalog] = useState([]);
  const [mySkills, setMySkills] = useState([]);
  const [reviews, setReviews] = useState([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const [addSkillForm, setAddSkillForm] = useState({
    skillId: '',
    type: 'OFFERED',
    proficiency: 'INTERMEDIATE',
  });
  const [newCatalogForm, setNewCatalogForm] = useState({ name: '', category: '' });
  const [showCatalogForm, setShowCatalogForm] = useState(false);

  const loadData = useCallback(async () => {
    setError('');
    try {
      const [skillsData, mySkillsData] = await Promise.all([api.listSkills(), api.getMySkills()]);
      setCatalog(skillsData);
      setMySkills(mySkillsData);
      if (skillsData.length > 0 && !addSkillForm.skillId) {
        setAddSkillForm((prev) => ({ ...prev, skillId: String(skillsData[0].id) }));
      }
      if (user?.id) {
        const userReviews = await api.getUserReviews(user.id);
        setReviews(userReviews);
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [user?.id]);

  useEffect(() => {
    if (user) {
      setProfileForm({ name: user.name || '', bio: user.bio || '' });
    }
  }, [user]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setSavingProfile(true);
    setProfileMsg('');
    setError('');
    try {
      await api.updateMe(profileForm);
      await refreshUser();
      setProfileMsg('Profile saved.');
    } catch (err) {
      setError(err.message);
    } finally {
      setSavingProfile(false);
    }
  };

  const handleCreateCatalogSkill = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const created = await api.createSkill(newCatalogForm);
      setCatalog((prev) => [...prev, created].sort((a, b) => a.name.localeCompare(b.name)));
      setAddSkillForm((prev) => ({ ...prev, skillId: String(created.id) }));
      setNewCatalogForm({ name: '', category: '' });
      setShowCatalogForm(false);
    } catch (err) {
      setError(err.message);
    }
  };

  const handleAddUserSkill = async (e) => {
    e.preventDefault();
    if (!addSkillForm.skillId) return;
    setError('');
    try {
      const created = await api.addUserSkill({
        skillId: Number(addSkillForm.skillId),
        type: addSkillForm.type,
        proficiency: addSkillForm.proficiency,
      });
      setMySkills((prev) => [...prev, created]);
    } catch (err) {
      setError(err.message);
    }
  };

  const handleUpdateProficiency = async (id, proficiency) => {
    setError('');
    try {
      const updated = await api.updateUserSkill(id, { proficiency });
      setMySkills((prev) => prev.map((s) => (s.id === id ? updated : s)));
    } catch (err) {
      setError(err.message);
    }
  };

  const handleDeleteSkill = async (id) => {
    setError('');
    try {
      await api.deleteUserSkill(id);
      setMySkills((prev) => prev.filter((s) => s.id !== id));
    } catch (err) {
      setError(err.message);
    }
  };

  const offered = mySkills.filter((s) => s.type === 'OFFERED');
  const requested = mySkills.filter((s) => s.type === 'REQUESTED');

  if (loading) {
    return <p className="text-sm text-slate-500">Loading profile &amp; skills…</p>;
  }

  return (
    <div className="space-y-8">
      <div className="flex flex-col justify-between gap-2 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Profile &amp; Skills</h1>
          <p className="mt-1 text-sm text-slate-500">
            Keep your bio and skills up to date to unlock better mutual matches.
          </p>
        </div>
        {user && (
          <div className="card inline-flex items-center gap-2 px-4 py-2">
            <span className="text-xs font-medium uppercase tracking-wide text-slate-500">Reputation</span>
            <StarRating value={user.avgRating} count={user.reviewCount} />
          </div>
        )}
      </div>

      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Profile card */}
        <section className="card p-6">
          <h2 className="text-base font-semibold text-slate-900">Your Profile</h2>
          <p className="mt-0.5 text-xs text-slate-500">{user?.email}</p>

          <form onSubmit={handleSaveProfile} className="mt-5 space-y-4">
            <div>
              <label htmlFor="profile-name" className="label">Name</label>
              <input
                id="profile-name"
                type="text"
                required
                className="input"
                value={profileForm.name}
                onChange={(e) => setProfileForm((p) => ({ ...p, name: e.target.value }))}
              />
            </div>

            <div>
              <label htmlFor="profile-bio" className="label">Bio</label>
              <textarea
                id="profile-bio"
                rows={4}
                className="input"
                placeholder="Tell future swap partners about your background…"
                value={profileForm.bio}
                onChange={(e) => setProfileForm((p) => ({ ...p, bio: e.target.value }))}
              />
            </div>

            <div className="flex items-center gap-3">
              <button type="submit" disabled={savingProfile} className="btn-primary">
                {savingProfile ? 'Saving…' : 'Save changes'}
              </button>
              {profileMsg && <span className="text-xs font-medium text-emerald-700">{profileMsg}</span>}
            </div>
          </form>
        </section>

        {/* Add Skill card */}
        <section className="card p-6 lg:col-span-2">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Add a Skill</h2>
              <p className="mt-0.5 text-xs text-slate-500">
                Choose from the canonical catalog or create a new skill entry.
              </p>
            </div>
            <button
              type="button"
              onClick={() => setShowCatalogForm((v) => !v)}
              className="btn-secondary py-1.5 text-xs"
            >
              {showCatalogForm ? 'Close' : '+ New catalog skill'}
            </button>
          </div>

          {showCatalogForm && (
            <form
              onSubmit={handleCreateCatalogSkill}
              className="mt-4 grid grid-cols-1 gap-3 rounded-lg border border-slate-200 bg-slate-50 p-4 sm:grid-cols-3"
            >
              <input
                type="text"
                required
                className="input"
                placeholder="Skill name (e.g. Java)"
                value={newCatalogForm.name}
                onChange={(e) => setNewCatalogForm((p) => ({ ...p, name: e.target.value }))}
              />
              <input
                type="text"
                required
                className="input"
                placeholder="Category (e.g. Programming)"
                value={newCatalogForm.category}
                onChange={(e) => setNewCatalogForm((p) => ({ ...p, category: e.target.value }))}
              />
              <button type="submit" className="btn-primary">Create skill</button>
            </form>
          )}

          <form onSubmit={handleAddUserSkill} className="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-4">
            <div className="sm:col-span-2">
              <label htmlFor="skill-select" className="label">Skill</label>
              <select
                id="skill-select"
                className="input"
                value={addSkillForm.skillId}
                onChange={(e) => setAddSkillForm((p) => ({ ...p, skillId: e.target.value }))}
              >
                {catalog.length === 0 && <option value="">No catalog skills yet</option>}
                {catalog.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name} ({s.category})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label htmlFor="skill-type" className="label">Type</label>
              <select
                id="skill-type"
                className="input"
                value={addSkillForm.type}
                onChange={(e) => setAddSkillForm((p) => ({ ...p, type: e.target.value }))}
              >
                <option value="OFFERED">OFFERED</option>
                <option value="REQUESTED">REQUESTED</option>
              </select>
            </div>

            <div>
              <label htmlFor="skill-prof" className="label">Proficiency</label>
              <select
                id="skill-prof"
                className="input"
                value={addSkillForm.proficiency}
                onChange={(e) => setAddSkillForm((p) => ({ ...p, proficiency: e.target.value }))}
              >
                {PROFICIENCY_OPTIONS.map((lvl) => (
                  <option key={lvl} value={lvl}>{lvl}</option>
                ))}
              </select>
            </div>

            <div className="sm:col-span-4">
              <button type="submit" disabled={catalog.length === 0} className="btn-primary">
                Add to my profile
              </button>
            </div>
          </form>
        </section>
      </div>

      {/* Offered & Requested side-by-side */}
      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <SkillListCard
          title="Skills I Offer"
          subtitle="What you can teach or help partners with"
          skills={offered}
          emptyText="No offered skills yet. Add one above to appear in mutual matches."
          onUpdateProficiency={handleUpdateProficiency}
          onDelete={handleDeleteSkill}
        />
        <SkillListCard
          title="Skills I Request"
          subtitle="What you want to learn in exchange"
          skills={requested}
          emptyText="No requested skills yet. Add what you want to learn to discover partners."
          onUpdateProficiency={handleUpdateProficiency}
          onDelete={handleDeleteSkill}
        />
      </div>

      {/* Received reviews */}
      <section className="card p-6">
        <h2 className="text-base font-semibold text-slate-900">Reviews Received ({reviews.length})</h2>
        {reviews.length === 0 ? (
          <p className="mt-3 text-sm text-slate-500">No reviews yet. Complete a swap to earn your first rating!</p>
        ) : (
          <ul className="mt-4 divide-y divide-slate-100">
            {reviews.map((r) => (
              <li key={r.id} className="py-3 first:pt-0 last:pb-0">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-semibold text-slate-900">{r.reviewerName}</span>
                  <StarRating value={r.rating} />
                </div>
                {r.comment && <p className="mt-1 text-sm text-slate-600">{r.comment}</p>}
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}

function SkillListCard({ title, subtitle, skills, emptyText, onUpdateProficiency, onDelete }) {
  return (
    <section className="card p-6">
      <div className="mb-4">
        <h2 className="text-base font-semibold text-slate-900">
          {title} <span className="ml-1 text-sm font-normal text-slate-400">({skills.length})</span>
        </h2>
        <p className="text-xs text-slate-500">{subtitle}</p>
      </div>

      {skills.length === 0 ? (
        <p className="rounded-lg border border-dashed border-slate-200 bg-slate-50 p-4 text-sm text-slate-500">
          {emptyText}
        </p>
      ) : (
        <ul className="space-y-2.5">
          {skills.map((s) => (
            <li
              key={s.id}
              className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-slate-200 bg-slate-50/60 px-3 py-2.5"
            >
              <div>
                <p className="text-sm font-semibold text-slate-900">{s.skillName}</p>
                <p className="text-xs text-slate-500">{s.skillCategory}</p>
              </div>
              <div className="flex items-center gap-2">
                <ProficiencyBadge level={s.proficiency} />
                <select
                  aria-label={`Change proficiency for ${s.skillName}`}
                  className="rounded-md border border-slate-300 bg-white px-2 py-1 text-xs"
                  value={s.proficiency}
                  onChange={(e) => onUpdateProficiency(s.id, e.target.value)}
                >
                  {PROFICIENCY_OPTIONS.map((lvl) => (
                    <option key={lvl} value={lvl}>{lvl}</option>
                  ))}
                </select>
                <button type="button" onClick={() => onDelete(s.id)} className="btn-danger">
                  Remove
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
