package com.example.auth.security;

import com.example.auth.user.AppUser;
import com.example.auth.user.AppUserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Runs immediately after Google OAuth2 login succeeds.
 * <p>
 * It creates or updates the local user, generates the application's own JWT,
 * stores that JWT in a cookie, and redirects the browser to the frontend.
 */
@Component
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final AppUserService appUserService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final CookieUtils cookieUtils;
    private final long accessTokenExpirationSeconds;
    private final long refreshTokenExpirationSeconds;
    private final boolean cookieSecure;
    private final String frontendSuccessUrl;

    public OAuth2LoginSuccessHandler(
            AppUserService appUserService,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            CookieUtils cookieUtils,
            @Value("${app.jwt.expiration-seconds}") long jwtExpirationSeconds,
            @Value("${app.refresh-token.expiration-seconds}") long refreshTokenExpirationSeconds,
            @Value("${app.cookie.secure:false}") boolean cookieSecure,
            @Value("${app.frontend.success-url}") String frontendSuccessUrl
    ) {
        this.appUserService = appUserService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.cookieUtils = cookieUtils;
        this.accessTokenExpirationSeconds = jwtExpirationSeconds;
        this.refreshTokenExpirationSeconds = refreshTokenExpirationSeconds;
        this.cookieSecure = cookieSecure;
        this.frontendSuccessUrl = frontendSuccessUrl;
    }

    /**
     * Converts a successful Google login into the application's own auth model.
     *
     * @param request incoming HTTP request
     * @param response outgoing HTTP response
     * @param authentication Spring Security authentication created by OAuth2 login
     * @throws IOException if the redirect or cookie write fails
     * @throws ServletException if Spring Security processing fails
     */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        AppUser user = appUserService.upsertGoogleUser(oAuth2User);

        // Only app-specific fields are carried forward into the JWT.
        AppUserPrincipal principal = appUserService.toPrincipal(user);
        RefreshTokenService.IssuedRefreshToken issuedRefreshToken = refreshTokenService.issueToken(user, request);

        String accessToken = jwtService.generateToken(principal);
        response.addHeader(HttpHeaders.SET_COOKIE, cookieUtils.buildAuthCookie(accessToken, accessTokenExpirationSeconds, cookieSecure));
        response.addHeader(HttpHeaders.SET_COOKIE, cookieUtils.buildRefreshTokenCookie(
                issuedRefreshToken.rawToken(),
                refreshTokenExpirationSeconds,
                cookieSecure
        ));
        // The browser now has the JWT cookie, so it can be redirected back to the UI.
        getRedirectStrategy().sendRedirect(request, response, frontendSuccessUrl);
    }
}
