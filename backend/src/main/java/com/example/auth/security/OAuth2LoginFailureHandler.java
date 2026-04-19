package com.example.auth.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * Handles OAuth login failures with a predictable redirect and cookie cleanup.
 */
@Component
public class OAuth2LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private final CookieUtils cookieUtils;
    private final boolean cookieSecure;
    private final String frontendFailureUrl;

    public OAuth2LoginFailureHandler(
            CookieUtils cookieUtils,
            @Value("${app.cookie.secure:false}") boolean cookieSecure,
            @Value("${app.frontend.failure-url:http://localhost:8080/auth/error}") String frontendFailureUrl
    ) {
        this.cookieUtils = cookieUtils;
        this.cookieSecure = cookieSecure;
        this.frontendFailureUrl = frontendFailureUrl;
    }

    /**
     * Clears auth cookies and redirects the browser to a frontend-visible error page.
     *
     * @param request incoming HTTP request
     * @param response outgoing HTTP response
     * @param exception OAuth login failure details
     * @throws IOException if redirect handling fails
     * @throws ServletException if the parent contract requires it
     */
    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {
        response.addHeader(HttpHeaders.SET_COOKIE, cookieUtils.buildAccessTokenRemovalCookie(cookieSecure));
        response.addHeader(HttpHeaders.SET_COOKIE, cookieUtils.buildRefreshTokenRemovalCookie(cookieSecure));

        String redirectUrl = UriComponentsBuilder.fromUriString(frontendFailureUrl)
                .queryParam("error", "oauth_login_failed")
                .build()
                .toUriString();

        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }
}
