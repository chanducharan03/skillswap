import React, { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

export default function AuthPage() {
  const { token, login, register } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ name: '', email: '', password: '', bio: '' });
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  if (token) {
    return <Navigate to="/matches" replace />;
  }

  const updateField = (key) => (e) => {
    setForm((prev) => ({ ...prev, [key]: e.target.value }));
    setFieldErrors((prev) => ({ ...prev, [key]: undefined }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    setSubmitting(true);

    try {
      if (mode === 'login') {
        await login({ email: form.email, password: form.password });
      } else {
        await register({
          name: form.name,
          email: form.email,
          password: form.password,
          bio: form.bio,
        });
      }
      navigate('/matches');
    } catch (err) {
      setError(err.message || 'Authentication failed.');
      if (err.validationErrors) {
        setFieldErrors(err.validationErrors);
      }
    } finally {
      setSubmitting(false);
    }
  };

  const switchMode = (nextMode) => {
    setMode(nextMode);
    setError('');
    setFieldErrors({});
  };

  return (
    <div className="flex min-h-screen flex-col lg:flex-row">
      {/* Left branding panel */}
      <div className="flex flex-col justify-between bg-slate-900 px-8 py-12 text-white lg:w-1/2 lg:px-16">
        <div className="flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-500 text-lg font-bold">
            S
          </span>
          <span className="text-xl font-bold tracking-tight">SkillSwap</span>
        </div>

        <div className="my-12 max-w-md space-y-6">
          <h1 className="text-4xl font-bold leading-tight tracking-tight">
            Trade skills, not money.
          </h1>
          <p className="text-base leading-relaxed text-slate-300">
            Offer Java and learn Graphic Design from someone who wants the exact reverse.
            Our mutual matching engine pairs complementary partners ranked by match, rating, and proficiency.
          </p>

          <div className="grid grid-cols-1 gap-3 pt-2 text-sm text-slate-200 sm:grid-cols-3">
            <div className="rounded-lg border border-slate-700/80 bg-slate-800/60 p-3">
              <p className="font-semibold text-white">1. List Skills</p>
              <p className="mt-1 text-xs text-slate-400">Add offered &amp; requested skills</p>
            </div>
            <div className="rounded-lg border border-slate-700/80 bg-slate-800/60 p-3">
              <p className="font-semibold text-white">2. Match</p>
              <p className="mt-1 text-xs text-slate-400">Ranked mutual partners</p>
            </div>
            <div className="rounded-lg border border-slate-700/80 bg-slate-800/60 p-3">
              <p className="font-semibold text-white">3. Swap &amp; Rate</p>
              <p className="mt-1 text-xs text-slate-400">Schedule sessions &amp; review</p>
            </div>
          </div>
        </div>

        <p className="text-xs text-slate-500">
          Secured with BCrypt &amp; stateless JWT authentication.
        </p>
      </div>

      {/* Right form panel */}
      <div className="flex flex-1 items-center justify-center bg-slate-50 px-6 py-12">
        <div className="card w-full max-w-md p-8">
          <div className="mb-6 flex rounded-lg bg-slate-100 p-1">
            <button
              type="button"
              onClick={() => switchMode('login')}
              className={`flex-1 rounded-md py-2 text-sm font-medium transition ${
                mode === 'login' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Sign in
            </button>
            <button
              type="button"
              onClick={() => switchMode('register')}
              className={`flex-1 rounded-md py-2 text-sm font-medium transition ${
                mode === 'register' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Create account
            </button>
          </div>

          <h2 className="text-xl font-semibold text-slate-900">
            {mode === 'login' ? 'Welcome back' : 'Join SkillSwap'}
          </h2>
          <p className="mt-1 text-sm text-slate-500">
            {mode === 'login'
              ? 'Sign in to view your matches and active swaps.'
              : 'Create your free account to start exchanging skills.'}
          </p>

          {error && (
            <div className="mt-4 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            {mode === 'register' && (
              <div>
                <label htmlFor="name" className="label">Full Name</label>
                <input
                  id="name"
                  type="text"
                  required
                  className="input"
                  placeholder="Alice Johnson"
                  value={form.name}
                  onChange={updateField('name')}
                />
                {fieldErrors.name && <p className="mt-1 text-xs text-rose-600">{fieldErrors.name}</p>}
              </div>
            )}

            <div>
              <label htmlFor="email" className="label">Email</label>
              <input
                id="email"
                type="email"
                required
                className="input"
                placeholder="alice@example.com"
                value={form.email}
                onChange={updateField('email')}
              />
              {fieldErrors.email && <p className="mt-1 text-xs text-rose-600">{fieldErrors.email}</p>}
            </div>

            <div>
              <label htmlFor="password" className="label">Password</label>
              <input
                id="password"
                type="password"
                required
                minLength={mode === 'register' ? 8 : undefined}
                className="input"
                placeholder={mode === 'register' ? 'At least 8 characters' : '••••••••'}
                value={form.password}
                onChange={updateField('password')}
              />
              {fieldErrors.password && <p className="mt-1 text-xs text-rose-600">{fieldErrors.password}</p>}
            </div>

            {mode === 'register' && (
              <div>
                <label htmlFor="bio" className="label">Short Bio (optional)</label>
                <textarea
                  id="bio"
                  rows={2}
                  className="input"
                  placeholder="What do you love teaching or learning?"
                  value={form.bio}
                  onChange={updateField('bio')}
                />
                {fieldErrors.bio && <p className="mt-1 text-xs text-rose-600">{fieldErrors.bio}</p>}
              </div>
            )}

            <button type="submit" disabled={submitting} className="btn-primary w-full py-2.5">
              {submitting ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
