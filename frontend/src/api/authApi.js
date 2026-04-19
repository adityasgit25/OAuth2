// Small API helper layer for authentication-related backend calls.
// Keeping fetch logic here prevents page components from repeating request details.
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
const CSRF_HEADER_NAME = 'X-XSRF-TOKEN'

let csrfTokenCache = null

/**
 * Error used when the backend can no longer restore the login session.
 * In practice this means the user must log in again.
 */
export class AuthSessionExpiredError extends Error {
  constructor(message = 'Your session has expired. Please sign in again.') {
    super(message)
    this.name = 'AuthSessionExpiredError'
  }
}

/**
 * Reads the CSRF token from the backend and caches it for later unsafe requests.
 * The token is also mirrored by Spring into a readable cookie, but fetching it
 * here keeps the SPA logic explicit and easier to understand.
 */
export async function getCsrfToken() {
  const response = await fetch(`${API_BASE_URL}/api/auth/csrf`, {
    credentials: 'include'
  })

  if (!response.ok) {
    throw new Error('Failed to fetch CSRF token')
  }

  const data = await response.json()
  csrfTokenCache = data.token
  return data
}

async function ensureCsrfToken() {
  if (csrfTokenCache) {
    return csrfTokenCache
  }

  const data = await getCsrfToken()
  return data.token
}

async function refreshSession() {
  const csrfToken = await ensureCsrfToken()
  const response = await fetch(`${API_BASE_URL}/api/auth/refresh`, {
    method: 'POST',
    credentials: 'include',
    headers: {
      [CSRF_HEADER_NAME]: csrfToken
    }
  })

  if (!response.ok) {
    csrfTokenCache = null
    throw new AuthSessionExpiredError()
  }

  return response.json()
}

async function fetchWithAuth(path, options = {}, retryOnUnauthorized = true) {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    credentials: 'include',
    ...options
  })

  if (response.status === 401 && retryOnUnauthorized) {
    try {
      await refreshSession()
    } catch (error) {
      if (error instanceof AuthSessionExpiredError) {
        throw error
      }

      throw new AuthSessionExpiredError()
    }

    return fetch(`${API_BASE_URL}${path}`, {
      credentials: 'include',
      ...options
    })
  }

  return response
}

export async function getMe() {
  const response = await fetchWithAuth('/api/auth/me')

  if (!response.ok) {
    throw new AuthSessionExpiredError()
  }

  return response.json()
}

export async function getHello() {
  const response = await fetchWithAuth('/api/hello')

  if (!response.ok) {
    throw new Error('Failed to fetch protected API')
  }

  return response.json()
}

export async function logout() {
  const csrfToken = await ensureCsrfToken()
  const response = await fetch(`${API_BASE_URL}/api/auth/logout`, {
    // Logout changes server state, so POST is used instead of GET.
    method: 'POST',
    credentials: 'include',
    headers: {
      [CSRF_HEADER_NAME]: csrfToken
    }
  })

  if (!response.ok) {
    throw new Error('Logout failed')
  }

  csrfTokenCache = null
  return response.json()
}

export function startGoogleLogin() {
  // A full page redirect is required because OAuth happens outside the SPA.
  window.location.href = `${API_BASE_URL}/oauth2/authorization/google`
}
