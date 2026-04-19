# Access Token, Refresh Token, and OAuth2 Guide

## Three Different Concepts

These are related but not the same:

- OAuth2 login with Google
- access token
- refresh token

## What Google OAuth2 Does Here

Google's job in this project is only to authenticate the user.

After Google confirms who the user is:

- the backend does not keep using Google tokens for app auth
- the backend creates its own auth for this application

That app auth is what the frontend uses for backend APIs.

## OAuth2 Flow In This Project

1. Frontend redirects browser to `/oauth2/authorization/google`
2. Spring Security redirects user to Google
3. User logs in and gives consent
4. Google redirects back to Spring callback
5. Backend receives Google user data
6. Backend creates/updates local `AppUser`
7. Backend issues:
   - access token
   - refresh token
8. Backend stores them in cookies
9. Browser goes back to frontend

## Access Token

The access token is the token used on normal protected API requests.

In this project it is:

- a JWT
- short-lived
- stored in `app_access_token`

It contains app-specific claims such as:

- user id
- email
- name
- picture
- roles

Because it is a JWT:

- server can verify it without database lookup on every request

## Refresh Token

The refresh token exists so the user does not have to log in again every time
the short-lived access token expires.

In this project it is:

- long-lived
- opaque
- stored in `app_refresh_token`
- tracked server-side in the database

Its job is only to obtain a fresh access token.

## What Opaque Token Means

An opaque token is just a random string.

It has no readable payload for the client.

That means:

- client cannot decode useful data from it
- server must look it up

Example mental model:

- JWT = sealed card with structured info inside
- opaque token = random claim ticket that only the server registry understands

In this project:

- access token is JWT
- refresh token is opaque

## Why Refresh Token Is Stored In Database

The backend needs server-side control over long-lived sessions.

That is why the `refresh_token` table exists.

It lets the backend:

- revoke one refresh token
- rotate refresh tokens
- detect replay of old tokens
- revoke the whole session family
- keep metadata such as creation time, expiry, IP, and user-agent

## What `familyId` Means

`familyId` groups all rotated refresh tokens from one login session.

Example:

- user logs in, refresh token `R1` in family `F1`
- refresh happens, backend revokes `R1`, creates `R2` in family `F1`
- refresh happens again, backend revokes `R2`, creates `R3` in family `F1`

All three belong to the same session chain.

## What Refresh Token Rotation Means

Rotation means:

- old refresh token becomes invalid after successful use
- new refresh token replaces it

This is safer than letting one long-lived refresh token remain valid forever.

## What Replay Means

Replay means an old refresh token is used again after it has already been rotated.

Example:

- `R1` used successfully
- backend creates `R2`
- later `R1` shows up again

That should never happen during normal correct behavior.

Possible reasons:

- attacker stole `R1`
- stale token leaked
- client bug reused an old token

So the backend treats it as suspicious and revokes the whole family.

## What Minted Means

Minted simply means:

- created
- generated
- issued

So:

- access token minted = backend created new JWT
- refresh token minted = backend created new opaque refresh token

## What Happens When Access Token Expires

If:

- access token expired
- refresh token still valid

then frontend calls:

```http
POST /api/auth/refresh
```

Backend then:

1. validates refresh token
2. rotates refresh token
3. creates new access token
4. sends back new cookies

User stays logged in without full login flow.

## What Happens When Both Expire

If both:

- access token expired
- refresh token expired

then backend cannot restore the session.

Result:

- refresh fails
- frontend treats session as expired
- user must log in again

## What Happens On Logout

When user logs out:

1. frontend calls `POST /api/auth/logout`
2. backend revokes current refresh token
3. backend clears access token cookie
4. backend clears refresh token cookie

After that:

- current access token is gone from browser
- current refresh token is revoked and cookie removed
- session is effectively ended

## What Happens On Next Login

When the user logs in again:

- new access token is created
- new refresh token is created
- new refresh token family is created

It is a new auth session, not a continuation of the old revoked one.

## Why This Split Is Useful

### Short-lived access token

- lowers exposure window if stolen
- efficient request authentication with JWT

### Long-lived rotating refresh token

- avoids forcing login on every short expiry
- gives backend server-side session control
- supports revocation and replay detection

## Current Project Endpoints In This Flow

- `GET /oauth2/authorization/google`
- `GET /api/auth/me`
- `GET /api/auth/csrf`
- `POST /api/auth/refresh`
- `POST /api/auth/logout`
- `GET /api/hello`

## Summary

Google OAuth2 proves identity.

The backend then creates the app's own authentication:

- JWT access token for short-lived API access
- opaque rotating refresh token for long-lived session continuity

That combination is what gives this project a more production-ready auth design.
