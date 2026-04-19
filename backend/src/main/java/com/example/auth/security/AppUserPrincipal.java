package com.example.auth.security;

import java.util.Set;

/**
 * Immutable representation of the authenticated user stored inside the JWT and
 * attached to Spring Security's Authentication object.
 *
 * @param id internal database id
 * @param email user's email address
 * @param name display name
 * @param pictureUrl profile image URL from Google
 * @param roles granted application roles such as ROLE_USER
 */
public record AppUserPrincipal(Long id, String email, String name, String pictureUrl, Set<String> roles) {
}
