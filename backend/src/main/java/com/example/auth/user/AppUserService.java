package com.example.auth.user;

import com.example.auth.security.AppUserPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;

/**
 * Service responsible for translating Google OAuth2 users into the local
 * {@link AppUser} entity stored in the database.
 */
@Service
public class AppUserService {

    private final AppUserRepository appUserRepository;

    public AppUserService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    /**
     * Creates a new local user or updates the existing one from Google profile data.
     *
     * @param oAuth2User authenticated Google user returned by Spring Security
     * @return persisted local user record
     */
    @Transactional
    public AppUser upsertGoogleUser(OAuth2User oAuth2User) {
        Map<String, Object> attributes = oAuth2User.getAttributes();
        String email = (String) attributes.get("email");
        String name = (String) attributes.getOrDefault("name", email);
        String picture = (String) attributes.get("picture");
        String googleSub = (String) attributes.get("sub");

        // Reuse the existing user if the email has already logged in before.
        AppUser user = appUserRepository.findByEmail(email).orElseGet(AppUser::new);
        user.setEmail(email);
        user.setName(name);
        user.setPictureUrl(picture);
        user.setProvider("google");
        user.setProviderUserId(googleSub);
        if (user.getRoles().isEmpty()) {
            // New users start with the baseline application role.
            user.setRoles(Set.of("ROLE_USER"));
        }

        return appUserRepository.save(user);
    }

    /**
     * Converts the database user into the immutable principal object placed into
     * the JWT and Spring Security context.
     *
     * @param user persistent application user
     * @return immutable principal snapshot
     */
    public AppUserPrincipal toPrincipal(AppUser user) {
        return new AppUserPrincipal(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getPictureUrl(),
                user.getRoles()
        );
    }
}
