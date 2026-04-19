# Spring Boot + React Google OAuth2 with JWT Cookie Auth

## Quick Start

1. Create Google OAuth credentials with redirect URI `http://localhost:8080/login/oauth2/code/google`.
2. Set backend env vars:

```powershell
$env:GOOGLE_CLIENT_ID="your_google_client_id"
$env:GOOGLE_CLIENT_SECRET="your_google_client_secret"
$env:APP_JWT_SECRET="your_generated_base64_secret"
```

3. Start backend:

```powershell
cd backend
mvn spring-boot:run
```

4. Start frontend in another terminal:

```powershell
cd frontend
$env:VITE_API_BASE_URL="http://localhost:8080"
npm install
npm run dev
```

5. Open `http://localhost:5173` and click `Continue with Google`.

This project is a full-stack example of Google OAuth2 login with:

- React + Vite frontend
- Spring Boot backend
- app-owned JWT access token in an `HttpOnly` cookie
- rotating refresh token in a second `HttpOnly` cookie
- CSRF protection for unsafe cookie-authenticated routes

Google is used only to authenticate the user. The backend then creates and manages the authentication that the app itself trusts.

## Project Structure

```text
oauth2-google-jwt-cookie-project/
  backend/
  frontend/
```

## Tech Stack

### Backend

- Spring Boot 3.3
- Spring Security
- Spring Security OAuth2 Client
- Spring Data JPA
- H2 database
- JJWT

### Frontend

- React 18
- Vite
- React Router

## What The App Does

1. User opens the React app.
2. User clicks `Continue with Google`.
3. Browser is redirected to `http://localhost:8080/oauth2/authorization/google`.
4. Spring Security redirects to Google.
5. Google authenticates the user and redirects back to Spring Boot.
6. Backend creates or updates the local app user.
7. Backend issues:
   - a short-lived JWT access token
   - a long-lived rotating refresh token
8. Backend stores both in browser cookies.
9. Frontend calls protected backend APIs with `credentials: 'include'`.
10. When the access token expires, frontend tries `/api/auth/refresh`.

## Auth Model Used Here

### Access token

- JWT
- short-lived
- stored in `app_access_token`
- used for protected API requests

### Refresh token

- opaque random token
- long-lived
- stored in `app_refresh_token`
- rotated on each refresh
- tracked server-side in the database

### CSRF token

- separate from auth cookies
- stored as `XSRF-TOKEN`
- frontend sends it back in `X-XSRF-TOKEN` on unsafe requests

## Why This Design Is Useful

- auth tokens are not stored in `localStorage`
- access and refresh cookies are `HttpOnly`
- backend stays in control of long-lived session state
- refresh token replay can be detected and revoked
- unsafe cookie-authenticated routes are protected against CSRF

## Prerequisites

Install these first:

- Java 21
- Maven 3.9+ or IntelliJ Maven support
- Node.js 18+ and npm
- a Google Cloud OAuth client

## Google OAuth Setup

In Google Cloud Console:

1. Create a Google Cloud project.
2. Configure the OAuth consent screen.
3. Create an OAuth Client ID of type `Web application`.
4. Add this authorized redirect URI:
   - `http://localhost:8080/login/oauth2/code/google`
5. Add these origins if needed:
   - `http://localhost:5173`
   - `http://localhost:8080`

Copy the client ID and client secret.

## Backend Environment Variables

The backend expects these environment variables:

- `GOOGLE_CLIENT_ID`
- `GOOGLE_CLIENT_SECRET`
- `APP_JWT_SECRET`

Generate a Base64 JWT secret, for example:

### PowerShell

```powershell
[Convert]::ToBase64String((1..64 | ForEach-Object { Get-Random -Maximum 256 }))
```

### OpenSSL

```bash
openssl rand -base64 64
```

## Frontend Environment Variables

Frontend uses:

- `VITE_API_BASE_URL`

Recommended local value:

```env
VITE_API_BASE_URL=http://localhost:8080
```

## Running The Whole Project Locally

## 1. Start the backend

Open a terminal in `backend`.

### PowerShell

```powershell
$env:GOOGLE_CLIENT_ID="your_google_client_id"
$env:GOOGLE_CLIENT_SECRET="your_google_client_secret"
$env:APP_JWT_SECRET="your_generated_base64_secret"
mvn spring-boot:run
```

If you use IntelliJ instead:

1. Open `Run > Edit Configurations`
2. Choose the Spring Boot run config
3. Add these environment variables there
4. Make sure the project SDK is Java 21

Backend default URL:

- `http://localhost:8080`

## 2. Start the frontend

Open another terminal in `frontend`.

Create `.env` if needed:

```env
VITE_API_BASE_URL=http://localhost:8080
```

Then run:

```bash
npm install
npm run dev
```

Frontend default URL:

- `http://localhost:5173`

## 3. Use the app

1. Open `http://localhost:5173`
2. Click `Continue with Google`
3. Complete the Google login flow
4. You should land in the dashboard after the backend sets the cookies

## Local Development URLs

- Frontend: `http://localhost:5173`
- Backend: `http://localhost:8080`
- H2 Console: `http://localhost:8080/h2-console`

## Important Backend Endpoints

### OAuth start

- `GET /oauth2/authorization/google`

### Auth endpoints

- `GET /api/auth/me`
- `GET /api/auth/csrf`
- `POST /api/auth/refresh`
- `POST /api/auth/logout`

### Demo protected endpoint

- `GET /api/hello`

### Error pages

- `GET /auth/error`
- `GET /auth/app-error`

## Cookie Settings In Local Development

Current local behavior:

- `HttpOnly=true` for access token cookie
- `HttpOnly=true` for refresh token cookie
- `Secure=false` locally
- `SameSite=Lax`

Why `Secure=false` locally:

- local dev runs on plain `http://localhost`
- if `Secure=true`, browser will not send the auth cookies over HTTP

In production behind HTTPS:

- set `app.cookie.secure=true`

## CSRF Flow In This Project

Because auth is stored in cookies, unsafe routes need CSRF protection.

Flow:

1. Frontend calls `GET /api/auth/csrf`
2. Backend returns a CSRF token and browser stores `XSRF-TOKEN`
3. Frontend sends `X-XSRF-TOKEN` header on unsafe requests like:
   - `POST /api/auth/refresh`
   - `POST /api/auth/logout`
4. Spring Security validates it automatically

If the token is missing or wrong, backend returns `403`.

## Refresh Flow In This Project

When the access token expires:

1. Protected request gets `401`
2. Frontend tries `POST /api/auth/refresh`
3. Backend validates refresh token
4. Backend rotates refresh token
5. Backend sends new access + refresh cookies
6. Frontend retries the original protected request once

If refresh fails:

- frontend treats session as expired
- user is redirected back to login

## Logout Flow

When user logs out:

1. Frontend calls `POST /api/auth/logout`
2. Backend revokes the current refresh token
3. Backend clears:
   - access token cookie
   - refresh token cookie
4. Frontend returns to login page

The `XSRF-TOKEN` cookie may still remain, which is normal because it is not an auth cookie.

## Common Problems

### Backend fails to start with Java compiler errors

Check:

- Java 21 is being used
- IntelliJ project SDK is Java 21
- Maven importer JDK is Java 21

### Login succeeds but protected API still fails

Check:

- frontend is calling backend with `credentials: 'include'`
- frontend `VITE_API_BASE_URL` points to `http://localhost:8080`
- backend `app.frontend.origin` matches frontend origin
- `app.cookie.secure` is `false` locally

### Refresh or logout returns 403

Check:

- frontend fetched CSRF token first
- frontend sends `X-XSRF-TOKEN`
- browser includes cookies

## Recommended Reading In This Repo

Project notes created during implementation:

- `backend/docs/FRONTEND_NOTES.md`
- `backend/docs/BACKEND_NOTES.md`
- `backend/docs/CSRF_AND_COOKIE_AUTH.md`
- `backend/docs/ACCESS_REFRESH_OAUTH2_GUIDE.md`

## Production Notes

This project is much closer to a production shape than a simple starter, but it is still a learning/demo repo.

For real production use, consider adding:

- PostgreSQL or another persistent DB
- database migrations
- refresh token cleanup job
- audit logs
- rate limiting
- stronger monitoring/alerting
- reverse proxy / HTTPS termination
- deployment-specific cookie domain and same-site rules
- role/permission management beyond `ROLE_USER`

## Conceptual Summary

Google proves identity.

Your backend creates the authentication your app trusts:

- access JWT for normal API access
- rotating refresh token for session continuity
- CSRF token for protecting unsafe cookie-authenticated requests

That is the core design of this project.
