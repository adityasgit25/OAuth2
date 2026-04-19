package com.example.auth.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.stream.Collectors;

/**
 * Reads the JWT from the auth cookie on every request and, if valid, converts
 * it into a Spring Security Authentication object.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CookieUtils cookieUtils;

    public JwtAuthenticationFilter(JwtService jwtService, CookieUtils cookieUtils) {
        this.jwtService = jwtService;
        this.cookieUtils = cookieUtils;
    }

    /**
     * Attempts to authenticate the request from the JWT cookie before the rest
     * of the filter chain runs.
     *
     * @param request incoming HTTP request
     * @param response outgoing HTTP response
     * @param filterChain remaining Spring filter chain
     * @throws ServletException if downstream filters fail
     * @throws IOException if response writing fails
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            // If the cookie is present and valid, attach the authenticated user
            // to the SecurityContext so controllers can access it.
            cookieUtils.readCookie(request, CookieUtils.AUTH_COOKIE_NAME)
                    .map(jwtService::toPrincipal)
                    .ifPresent(principal -> {
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        principal,
                                        null,
                                        principal.roles().stream()
                                                .map(SimpleGrantedAuthority::new)
                                                .collect(Collectors.toSet())
                                );
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    });
        } catch (JwtException ignored) {
            // Invalid or expired tokens are treated as anonymous requests.
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
