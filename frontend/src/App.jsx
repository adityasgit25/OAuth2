// Central routing table for the frontend.
// Each URL path renders a page component.
import { Navigate, Route, Routes } from 'react-router-dom'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import PostLoginPage from './pages/PostLoginPage'

export default function App() {
  return (
    <Routes>
      {/* Login screen shown before the user starts Google OAuth. */}
      <Route path="/" element={<LoginPage />} />
      {/* Temporary transition page used after OAuth redirects back to the frontend. */}
      <Route path="/post-login" element={<PostLoginPage />} />
      {/* Protected screen that expects the backend-issued JWT cookie to already exist. */}
      <Route path="/dashboard" element={<DashboardPage />} />
      {/* Fallback route so unknown URLs are redirected to the app entry point. */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
