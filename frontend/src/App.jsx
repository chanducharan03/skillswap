import React from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import Navbar from './components/Navbar.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import AuthPage from './pages/AuthPage.jsx';
import MatchExplorerPage from './pages/MatchExplorerPage.jsx';
import MySwapsSessionsPage from './pages/MySwapsSessionsPage.jsx';
import ProfileSkillsPage from './pages/ProfileSkillsPage.jsx';

function AppShell({ children }) {
  return (
    <div className="min-h-screen bg-slate-50">
      <Navbar />
      <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6">{children}</main>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/auth" element={<AuthPage />} />
      <Route
        path="/matches"
        element={
          <ProtectedRoute>
            <AppShell>
              <MatchExplorerPage />
            </AppShell>
          </ProtectedRoute>
        }
      />
      <Route
        path="/profile"
        element={
          <ProtectedRoute>
            <AppShell>
              <ProfileSkillsPage />
            </AppShell>
          </ProtectedRoute>
        }
      />
      <Route
        path="/swaps"
        element={
          <ProtectedRoute>
            <AppShell>
              <MySwapsSessionsPage />
            </AppShell>
          </ProtectedRoute>
        }
      />
      <Route path="*" element={<Navigate to="/matches" replace />} />
    </Routes>
  );
}
