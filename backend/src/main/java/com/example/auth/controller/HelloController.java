package com.example.auth.controller;

import com.example.auth.security.AppUserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Simple protected endpoint used to prove that JWT cookie authentication works.
 */
@RestController
@RequestMapping("/api")
public class HelloController {

    /**
     * Returns a small authenticated response containing the user's name.
     *
     * @param authentication authentication object built from the JWT cookie
     * @return demo payload showing that the request is authenticated
     */
    @GetMapping("/hello")
    public Map<String, Object> hello(Authentication authentication) {
        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
        return Map.of(
                "message", "Your Spring Boot API is protected with your own JWT in an HttpOnly cookie.",
                "user", principal.name()
        );
    }
}
