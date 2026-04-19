package com.example.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Optional;

/**
 * Utility methods for reading and creating authentication cookies.
 */
@Component
public class CookieUtils {

    /**
     * Name of the cookie that stores the short-lived access JWT.
     */
    public static final String AUTH_COOKIE_NAME = "app_access_token";

    /**
     * Name of the cookie that stores the long-lived refresh token.
     */
    public static final String REFRESH_COOKIE_NAME = "app_refresh_token";

    /**
     * Reads a named cookie from the incoming request.
     *
     * @param request current HTTP request
     * @param cookieName cookie name to search for
     * @return cookie value if present
     */
    public Optional<String> readCookie(HttpServletRequest request, String cookieName) {
        if (request.getCookies() == null) {
            return Optional.empty();
        }

        return Arrays.stream(request.getCookies())
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(jakarta.servlet.http.Cookie::getValue)
                .findFirst();
    }

    /**
     * Builds the authentication cookie that the browser stores after login.
     *
     * @param token signed JWT value
     * @param maxAgeSeconds cookie lifetime in seconds
     * @param secure whether the cookie should only be sent over HTTPS
     * @return cookie header value ready to be placed in Set-Cookie
     */
    public String buildAuthCookie(String token, long maxAgeSeconds, boolean secure) {
        return ResponseCookie.from(AUTH_COOKIE_NAME, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build()
                .toString();
    }

    /**
     * Builds the refresh-token cookie.
     *
     * @param token opaque refresh token value
     * @param maxAgeSeconds cookie lifetime in seconds
     * @param secure whether the replacement cookie should use the Secure flag
     * @return cookie header value ready to be placed in Set-Cookie
     */
    public String buildRefreshTokenCookie(String token, long maxAgeSeconds, boolean secure) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build()
                .toString();
    }

    /**
     * Builds an expired access-token cookie so the browser deletes it.
     *
     * @param secure whether the replacement cookie should use the Secure flag
     * @return cookie header value that removes the stored access token
     */
    public String buildAccessTokenRemovalCookie(boolean secure) {
        return ResponseCookie.from(AUTH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build()
                .toString();
    }

    /**
     * Builds an expired refresh-token cookie so the browser deletes it.
     *
     * @param secure whether the replacement cookie should use the Secure flag
     * @return cookie header value that removes the stored refresh token
     */
    public String buildRefreshTokenRemovalCookie(boolean secure) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build()
                .toString();
    }

    /**
     * Wraps a cookie string into standard HTTP headers.
     *
     * @param cookieValue raw cookie header value
     * @return headers containing Set-Cookie
     */
    public HttpHeaders addSetCookieHeader(String cookieValue) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.SET_COOKIE, cookieValue);
        return headers;
    }
}
