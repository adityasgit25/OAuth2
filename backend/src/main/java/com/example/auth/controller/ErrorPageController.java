package com.example.auth.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

/**
 * Small HTML and JSON error endpoints used by the authentication flow.
 * <p>
 * Spring Boot already owns the special {@code /error} path, so this controller
 * intentionally stays on application-specific routes such as {@code /auth/error}
 * and {@code /auth/app-error}.
 */
@Controller
public class ErrorPageController {

    /**
     * Returns either an HTML page or JSON payload for OAuth login failures,
     * depending on what the client requested in the Accept header.
     *
     * @param request current HTTP request
     * @param code application-level error code
     * @return HTML for browsers or JSON for API clients
     */
    @GetMapping("/auth/error")
    @ResponseBody
    public Object authError(HttpServletRequest request,
                            @RequestParam(defaultValue = "oauth_login_failed") String code) {
        if (wantsHtml(request)) {
            return """
                    <!doctype html>
                    <html lang="en">
                    <head>
                        <meta charset="utf-8">
                        <title>Authentication Error</title>
                    </head>
                    <body>
                        <h1>Authentication Error</h1>
                        <p>The OAuth login flow did not complete successfully.</p>
                        <p>Error code: %s</p>
                    </body>
                    </html>
                    """.formatted(code);
        }

        return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).body(Map.of(
                "message", "OAuth login failed.",
                "error", code
        ));
    }

    /**
     * Returns either an HTML page or JSON payload for application-specific
     * backend errors, depending on what the client requested in the Accept header.
     *
     * @param request current HTTP request
     * @return HTML for browsers or JSON for API clients
     */
    @RequestMapping("/auth/app-error")
    @ResponseBody
    public Object appError(HttpServletRequest request) {
        int status = readStatus(request);
        if (wantsHtml(request)) {
            return """
                    <!doctype html>
                    <html lang="en">
                    <head>
                        <meta charset="utf-8">
                        <title>Application Error</title>
                    </head>
                    <body>
                        <h1>Something went wrong</h1>
                        <p>Status: %s</p>
                        <p>Message: %s</p>
                    </body>
                    </html>
                    """.formatted(status, readMessage(request));
        }

        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(Map.of(
                "message", readMessage(request),
                "status", status
        ));
    }

    private boolean wantsHtml(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        return accept != null && accept.contains(MediaType.TEXT_HTML_VALUE);
    }

    private int readStatus(HttpServletRequest request) {
        Object statusCode = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (statusCode instanceof Integer code) {
            return code;
        }
        return 500;
    }

    private String readMessage(HttpServletRequest request) {
        Object message = request.getAttribute(RequestDispatcher.ERROR_MESSAGE);
        if (message instanceof String value && !value.isBlank()) {
            return value;
        }
        return "Unexpected server error.";
    }
}
