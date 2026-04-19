# Frontend Notes

## Purpose

The frontend is a small React + Vite SPA that does not store auth tokens in
`localStorage` or `sessionStorage`.

Instead:

- Google login starts with a browser redirect
- the backend finishes OAuth2 login
- the backend stores auth state in browser cookies
- the frontend only calls backend APIs with `credentials: 'include'`

This keeps the browser JavaScript away from the real auth cookies.

## Frontend Stack

- React 18
- React Router
- Vite

Main files:

- `src/App.jsx`
- `src/api/authApi.js`
- `src/pages/LoginPage.jsx`
- `src/pages/PostLoginPage.jsx`
- `src/pages/DashboardPage.jsx`

## Route Flow

### `/`

Rendered by `LoginPage`.

This page shows the login button and starts Google OAuth:

```js
window.location.href = `${API_BASE_URL}/oauth2/authorization/google`
```

This is a full-page redirect, not an AJAX call, because OAuth login happens
outside the SPA.

### `/post-login`

Rendered by `PostLoginPage`.

This page exists only to verify that the backend has already set the cookies
after OAuth success. It calls `getMe()`.

- if `getMe()` works, user is redirected to `/dashboard`
- if it fails, user is sent back to `/`

### `/dashboard`

Rendered by `DashboardPage`.

This page loads:

- `/api/auth/me`
- `/api/hello`

Both require authentication.

## Auth API Layer

The file `src/api/authApi.js` centralizes auth-related fetch logic so the page
components do not repeat the same request details.

Responsibilities:

- include cookies on requests
- fetch and cache CSRF token
- send CSRF token on unsafe requests
- retry once with `/api/auth/refresh` after a `401`
- throw a dedicated `AuthSessionExpiredError` when the session cannot be restored

## Why `credentials: 'include'` is required

Because the backend stores auth in cookies.

Without:

```js
credentials: 'include'
```

the browser will not send those cookies on cross-origin requests such as:

- frontend: `http://localhost:5173`
- backend: `http://localhost:8080`

## Current Frontend Auth Flow

1. User opens `/`
2. User clicks `Continue with Google`
3. Browser goes to backend OAuth endpoint
4. Google authenticates user
5. Backend success handler sets:
   - access token cookie
   - refresh token cookie
6. Browser is redirected to `/post-login`
7. Frontend calls `getMe()`
8. If valid, frontend goes to `/dashboard`

## Access Token Expiry Handling

Protected frontend requests use `fetchWithAuth(...)`.

Behavior:

1. request is sent normally
2. if response is `401`, frontend tries `POST /api/auth/refresh`
3. if refresh succeeds, original request is retried once
4. if refresh fails, `AuthSessionExpiredError` is thrown
5. page redirects user back to login

This gives a better UX than instantly logging out on the first expired access token.

## CSRF Handling In Frontend

Unsafe requests such as `POST /api/auth/logout` and `POST /api/auth/refresh`
must send the CSRF token header.

Frontend flow:

1. call `GET /api/auth/csrf`
2. cache returned token in memory
3. send header:

```http
X-XSRF-TOKEN: <token>
```

on unsafe requests

This is required because cookie-based auth can be vulnerable to CSRF on
state-changing routes.

## Where the Frontend Stores Things

### Access token

- stored by the browser in an `HttpOnly` cookie
- frontend JavaScript cannot read it

### Refresh token

- stored by the browser in an `HttpOnly` cookie
- frontend JavaScript cannot read it

### CSRF token

- stored by browser as `XSRF-TOKEN` cookie
- also cached in JS memory inside `authApi.js`

The CSRF token is intentionally readable by frontend JavaScript so it can be
copied into the `X-XSRF-TOKEN` header.

## What Happens On Logout

Frontend calls:

```http
POST /api/auth/logout
```

with:

- cookies included
- CSRF header included

Backend then:

- revokes refresh token
- clears access token cookie
- clears refresh token cookie

The `XSRF-TOKEN` cookie may still remain in the browser, which is normal because
it is not an authentication cookie.

## Notes For Future Improvement

- add a visible login error page in the frontend for `/auth/error` redirects
- add route guards instead of page-level redirects
- add a small auth context so pages do not each manage auth status manually
- add loading and expired-session UX states
