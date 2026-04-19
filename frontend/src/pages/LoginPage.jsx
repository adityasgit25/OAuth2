// Public landing page where the user starts the Google sign-in flow.
import Card from '../components/Card'
import { startGoogleLogin } from '../api/authApi'

export default function LoginPage() {
  return (
    <div className="page center-page">
      <Card title="Spring Boot + React OAuth2 Demo">
        <p>
          Login happens with Google, but your own backend issues the real app JWT into an HttpOnly cookie.
        </p>
        {/* Clicking this button redirects the browser to the backend OAuth endpoint. */}
        <button className="primary-btn" onClick={startGoogleLogin}>
          Continue with Google
        </button>
      </Card>
    </div>
  )
}
