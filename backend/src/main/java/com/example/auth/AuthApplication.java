package com.example.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot entry point.
 * <p>
 * Starting this class boots the entire application context, including web,
 * security, OAuth2, JPA, and all other Spring-managed beans.
 */
@SpringBootApplication
public class AuthApplication {
    /**
     * Delegates startup to Spring Boot.
     *
     * @param args command-line arguments passed at startup
     */
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
