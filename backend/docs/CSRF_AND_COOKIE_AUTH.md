# CSRF and Cookie-Based Authentication

## What CSRF Means

CSRF stands for Cross-Site Request Forgery.

It is a browser-specific attack against cookie-based authentication.

The root problem is:

- browser automatically sends cookies
- attacker can try to make the browser send a request to your backend
- backend might wrongly accept that request because the auth cookie is present

## Why CSRF Exists In Cookie Auth

Suppose the user is logged into your app and then opens a malicious website.

That malicious site may try to trigger a request such as:

```http
POST /api/auth/logout
```

If your backend trusts only the auth cookie, the browser may attach the cookie
automatically and the request may succeed.

That is why cookie-authenticated unsafe routes need CSRF protection.

## Why This Problem Is Different With `localStorage`

If auth token is stored in `localStorage`, the browser does not automatically
attach it to requests.

Frontend JavaScript must manually add:

```http
Authorization: Bearer <token>
```

So a random third-party site usually cannot force the browser to send that
header automatically.

That is why CSRF is much more associated with cookies than with `localStorage`.

## But `localStorage` Has A Different Big Risk

`localStorage` is much more exposed to XSS.

If attacker-managed JavaScript runs in your app:

- it can read tokens from `localStorage`
- it can exfiltrate them elsewhere

That is why many apps prefer `HttpOnly` cookies for the real auth token.

## Cookie Auth vs `localStorage`

### Cookie-based auth strengths

- auth token can be `HttpOnly`
- frontend JS cannot read the real auth token
- better protection against token theft through XSS

### Cookie-based auth weaknesses

- browser sends cookies automatically
- requires CSRF protection on unsafe routes
- cross-origin cookie behavior can be tricky

### `localStorage` auth strengths

- simpler for APIs using `Authorization` header
- no automatic browser sending of token
- usually no classic CSRF problem

### `localStorage` auth weaknesses

- token readable by any JS running in the page
- larger XSS blast radius
- logout/revocation/session management often weaker unless backend adds more controls

## Current Project Strategy

This project uses:

- `HttpOnly` cookie for access token
- `HttpOnly` cookie for refresh token
- readable CSRF token for unsafe routes

This tries to get the best of both:

- real auth tokens stay away from JavaScript
- CSRF is handled explicitly

## How CSRF Is Implemented In This Project

## 1. Spring Security enables CSRF

In `SecurityConfig`:

- CSRF is turned on
- token repository is `CookieCsrfTokenRepository.withHttpOnlyFalse()`

This means Spring stores the CSRF token in a browser cookie that frontend JS can read.

## 2. Backend makes sure token cookie exists

`CsrfCookieFilter` forces token creation so the browser actually receives the
CSRF cookie.

Without this, Spring might keep the token only internally for the request.

## 3. Backend exposes `/api/auth/csrf`

`AuthController` has:

- `GET /api/auth/csrf`

This gives frontend:

- token value
- expected header name
- expected parameter name

## 4. Frontend fetches the token

`authApi.js` calls:

```http
GET /api/auth/csrf
```

and stores the token in memory.

## 5. Frontend sends token on unsafe requests

Examples:

- `POST /api/auth/refresh`
- `POST /api/auth/logout`

The frontend adds:

```http
X-XSRF-TOKEN: <token>
```

## 6. Spring validates automatically

You do not manually compare the token in controller code.

Spring Security checks:

- token expected for this client
- token sent in request header
- whether both match

If not:

- request gets `403`

## Where The CSRF Token Is Stored

In this project, the CSRF token ends up in two places on the client side:

- browser cookie: `XSRF-TOKEN`
- frontend JS memory cache: `csrfTokenCache`

This is normal.

The CSRF token is not treated like the real auth cookies.

## Why The CSRF Cookie May Still Exist After Logout

Logout clears:

- access token cookie
- refresh token cookie

It does not currently clear:

- `XSRF-TOKEN`

That is usually acceptable because the CSRF token does not authenticate the user.
It only helps protect unsafe requests.

## Why CSRF Token Is Readable But Auth Cookies Are Not

### Auth cookies

- must be protected from JS
- therefore `HttpOnly=true`

### CSRF cookie

- frontend must read it and copy it into a header
- therefore it must be readable

That is why the CSRF cookie is intentionally handled differently.

## Summary

Cookies create CSRF risk because browsers send them automatically.

`localStorage` avoids that automatic-cookie problem, but creates more XSS risk
because JavaScript can read the token directly.

This project chooses:

- `HttpOnly` cookie-based auth
- explicit CSRF protection on unsafe routes

That is a common and defensible production direction when implemented carefully.
