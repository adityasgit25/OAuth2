// Transitional page shown immediately after OAuth redirects back to the frontend.
// Its job is to verify that the backend has already set the login cookie.
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import Card from '../components/Card'
import { AuthSessionExpiredError, getMe } from '../api/authApi'

export default function PostLoginPage() {
  const navigate = useNavigate()
  const [message, setMessage] = useState('Checking your login...')

  useEffect(() => {
    getMe()
      // If the cookie is valid, move the user straight into the protected dashboard.
      .then(() => navigate('/dashboard', { replace: true }))
      .catch((error) => {
        // If login verification fails, show a brief message before returning home.
        if (error instanceof AuthSessionExpiredError) {
          setMessage(error.message)
        } else {
          setMessage('Login cookie was not found. Please try again.')
        }
        setTimeout(() => navigate('/', { replace: true }), 1500)
      })
  }, [navigate])

  return (
    <div className="page center-page">
      <Card title="Signing you in">
        <p>{message}</p>
      </Card>
    </div>
  )
}
