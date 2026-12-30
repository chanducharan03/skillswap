import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import { StarRating } from './Badges.jsx';

const navClass = ({ isActive }) =>
  `rounded-lg px-3 py-2 text-sm font-medium transition ${
    isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
  }`;

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/auth');
  };

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
        <div className="flex items-center gap-6">
          <NavLink to="/matches" className="flex items-center gap-2 text-lg font-bold tracking-tight text-slate-900">
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-brand-600 text-sm font-bold text-white">
              S
            </span>
            SkillSwap
          </NavLink>
          <nav className="hidden items-center gap-1 sm:flex">
            <NavLink to="/matches" className={navClass}>Match Explorer</NavLink>
            <NavLink to="/profile" className={navClass}>Profile &amp; Skills</NavLink>
            <NavLink to="/swaps" className={navClass}>My Swaps &amp; Sessions</NavLink>
          </nav>
        </div>

        <div className="flex items-center gap-4">
          {user && (
            <div className="hidden items-center gap-3 text-right md:flex">
              <div>
                <p className="text-sm font-semibold leading-none text-slate-900">{user.name}</p>
                <div className="mt-0.5">
                  <StarRating value={user.avgRating} count={user.reviewCount} />
                </div>
              </div>
            </div>
          )}
          <button type="button" onClick={handleLogout} className="btn-secondary py-1.5 text-xs">
            Sign out
          </button>
        </div>
      </div>

      {/* Mobile navigation */}
      <nav className="flex items-center justify-around border-t border-slate-100 px-2 py-1.5 sm:hidden">
        <NavLink to="/matches" className={navClass}>Matches</NavLink>
        <NavLink to="/profile" className={navClass}>Skills</NavLink>
        <NavLink to="/swaps" className={navClass}>Swaps</NavLink>
      </nav>
    </header>
  );
}
