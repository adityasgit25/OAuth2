package com.example.auth.user;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

/**
 * JPA entity representing a user stored in the application's database.
 * <p>
 * Google is the external identity provider, but this table stores the local
 * copy of the user plus application-specific data such as roles.
 */
@Entity
@Table(name = "app_user")
public class AppUser {

    /**
     * Database-generated primary key.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * User email from Google. It is unique in this application.
     */
    @Column(nullable = false, unique = true)
    private String email;

    /**
     * Display name shown in the UI.
     */
    @Column(nullable = false)
    private String name;

    /**
     * Optional Google profile picture URL.
     */
    private String pictureUrl;

    /**
     * Identity provider name, for example "google".
     */
    @Column(nullable = false)
    private String provider;

    /**
     * Provider-specific unique user id, such as Google's "sub" claim.
     */
    @Column(nullable = false, unique = true)
    private String providerUserId;

    /**
     * Application roles granted to the user.
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "app_user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role")
    private Set<String> roles = new HashSet<>();

    /**
     * @return database primary key
     */
    public Long getId() {
        return id;
    }

    /**
     * @param id database primary key
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * @return unique user email
     */
    public String getEmail() {
        return email;
    }

    /**
     * @param email unique user email
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * @return user display name
     */
    public String getName() {
        return name;
    }

    /**
     * @param name user display name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * @return profile picture URL
     */
    public String getPictureUrl() {
        return pictureUrl;
    }

    /**
     * @param pictureUrl profile picture URL
     */
    public void setPictureUrl(String pictureUrl) {
        this.pictureUrl = pictureUrl;
    }

    /**
     * @return provider name such as google
     */
    public String getProvider() {
        return provider;
    }

    /**
     * @param provider provider name such as google
     */
    public void setProvider(String provider) {
        this.provider = provider;
    }

    /**
     * @return external provider user id
     */
    public String getProviderUserId() {
        return providerUserId;
    }

    /**
     * @param providerUserId external provider user id
     */
    public void setProviderUserId(String providerUserId) {
        this.providerUserId = providerUserId;
    }

    /**
     * @return application roles for this user
     */
    public Set<String> getRoles() {
        return roles;
    }

    /**
     * @param roles application roles for this user
     */
    public void setRoles(Set<String> roles) {
        this.roles = roles;
    }
}
