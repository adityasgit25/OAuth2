# Backend Notes

## Purpose

The backend is a Spring Boot application that uses Google OAuth2 only for
identity verification. After Google login succeeds, the backend creates and
manages its own application authentication.

That app auth consists of:

- a short-lived JWT access token in an `HttpOnly` cookie
- a long-lived rotating refresh token in another `HttpOnly` cookie
- CSRF protection for unsafe cookie-authenticated routes

## Main Backend Responsibilities

- start OAuth2 login with Google
- receive Google callback
- create/update local user in database
- create app-specific access token
- create server-tracked refresh token
- protect API endpoints
- refresh session when access token expires
- revoke refresh token on logout

## Main Packages

### `config`

- `SecurityConfig`

This is the core Spring Security wiring.

### `controller`

- `AuthController`
- `HelloController`
- `ErrorPageController`

These expose auth-related and demo endpoints.

### `security`

- `JwtService`
- `JwtAuthenticationFilter`
- `CookieUtils`
- `OAuth2LoginSuccessHandler`
- `OAuth2LoginFailureHandler`
- `RefreshTokenService`
- `RefreshToken`
- `RefreshTokenRepository`
- `CsrfCookieFilter`
- `RestAuthenticationEntryPoint`
- `RestAccessDeniedHandler`

This package contains the actual auth and security logic.

### `user`

- `AppUser`
- `AppUserRepository`
- `AppUserService`

This package manages the application's own user records.

## Local User Model

Google authenticates the user, but the application still stores its own user in
the database.

The local user record stores:

- internal id
- email
- display name
- picture URL
- provider name
- provider-specific user id
- application roles

This lets the app add role-based authorization and internal user data
independent of Google.

## Backend Login Flow

1. Browser hits `/oauth2/authorization/google`
2. Spring Security redirects user to Google
3. Google redirects back to Spring callback
4. `OAuth2LoginSuccessHandler` runs
5. `AppUserService` creates or updates local user
6. `JwtService` creates access JWT
7. `RefreshTokenService` creates refresh token family and first refresh token
8. Backend sets cookies
9. Backend redirects browser to frontend success page

## Access Token

The access token is:

- a JWT
- short-lived
- stored in `app_access_token`
- used on normal protected API requests

It is validated by `JwtAuthenticationFilter` on each request.

If valid:

- Spring Security context gets an authenticated principal

If invalid:

- request is treated as anonymous

## Refresh Token

The refresh token is:

- opaque
- long-lived
- stored in `app_refresh_token`
- tracked in the database
- used only for `POST /api/auth/refresh`

Unlike the access token, it is not self-contained. The backend must look it up
in the `refresh_token` table.

## Refresh Token Rotation

Rotation means:

- each successful refresh invalidates the previous refresh token
- a new refresh token replaces it
- all rotated tokens in the same login chain share one `familyId`

Why:

- limits damage if a refresh token leaks
- allows replay detection
- gives server-side control over long-lived sessions

## Replay Detection

Example:

1. token `R1` exists
2. client refreshes, backend revokes `R1` and creates `R2`
3. later somebody sends `R1` again

That is replay.

This is suspicious because `R1` should never be used after rotation. The backend
responds by revoking the whole family.

## CSRF Strategy

Because auth is stored in cookies, unsafe routes require CSRF protection.

Current implementation:

- Spring CSRF enabled with `CookieCsrfTokenRepository`
- frontend fetches token from `/api/auth/csrf`
- frontend sends token back in `X-XSRF-TOKEN`
- Spring validates automatically

Unsafe routes currently include:

- `POST /api/auth/refresh`
- `POST /api/auth/logout`

## OAuth Failure Handling

`OAuth2LoginFailureHandler`:

- clears auth cookies
- redirects to configured failure URL

`ErrorPageController` provides:

- `/auth/error`
- `/auth/app-error`

for browser-friendly and JSON-friendly responses.

## Important Config Values

From `application.yml`:

- `GOOGLE_CLIENT_ID`
- `GOOGLE_CLIENT_SECRET`
- `APP_JWT_SECRET`
- `app.jwt.expiration-seconds`
- `app.refresh-token.expiration-seconds`
- `app.frontend.origin`
- `app.frontend.success-url`
- `app.frontend.failure-url`
- `app.cookie.secure`

## Why `app.cookie.secure` exists

- `false` for local `http://localhost`
- `true` for production HTTPS

If `secure=true` on plain HTTP localhost, the browser will not send the cookie.

## Why `/error` collision happened

Spring Boot already owns `/error` through `BasicErrorController`.

A custom controller cannot safely map `/error` again without replacing that
default behavior.

That is why the custom controller was moved to `/auth/app-error`.

## Production Notes

For a more production-ready setup, this backend still needs:

- a persistent database such as PostgreSQL
- migrations instead of only `ddl-auto: update`
- refresh token cleanup jobs
- better audit logging
- rate limiting on auth endpoints
- secure production cookie settings
- proper reverse proxy and HTTPS setup
