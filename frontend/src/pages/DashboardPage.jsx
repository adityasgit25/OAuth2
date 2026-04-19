// Protected page that loads user details and a sample secured API response.
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Card from '../components/Card'
import { AuthSessionExpiredError, getHello, getMe, logout } from '../api/authApi'

export default function DashboardPage() {
  const navigate = useNavigate()
  // `user` starts as null so we can show a loading state before data arrives.
  const [user, setUser] = useState(null)
  const [hello, setHello] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    // Fetch both protected resources at the same time to reduce waiting.
    Promise.all([getMe(), getHello()])
      .then(([me, helloData]) => {
        setUser(me)
        setHello(helloData)
      })
      .catch((error) => {
        // If refresh cannot restore the session, return the user to the login page.
        if (error instanceof AuthSessionExpiredError) {
          setError(error.message)
        } else {
          setError('Protected data could not be loaded.')
        }
        navigate('/', { replace: true })
      })
  }, [navigate])

  async function handleLogout() {
    // Ask the backend to clear the session/cookie, then return to the login page.
    await logout()
    navigate('/', { replace: true })
  }

  if (!user) {
    // While data is loading, or just before redirecting after an auth failure, show status text.
    return (
      <div className="page center-page">
        <Card title="Loading">
          <p>{error || 'Loading your account...'}</p>
        </Card>
      </div>
    )
  }

  return (
    <div className="page dashboard-page">
      <Card title="Dashboard">
        <div className="user-row">
          {/* The backend provides Google's profile picture URL after a successful login. */}
          <img className="avatar" src={user.pictureUrl} alt={user.name} />
          <div>
            <div className="label">Logged in as</div>
            <div className="value">{user.name}</div>
            <div className="muted">{user.email}</div>
          </div>
        </div>

        <div className="stack">
          <div>
            <div className="label">Roles</div>
            <div className="value">{user.roles.join(', ')}</div>
          </div>
          <div>
            <div className="label">Protected API response</div>
            {/* Optional chaining avoids a crash before `hello` has been loaded. */}
            <div className="value">{hello?.message}</div>
          </div>
        </div>

        <button className="secondary-btn" onClick={handleLogout}>
          Logout
        </button>
      </Card>
    </div>
  )
}
