package com.skilledger.auth.dto;

import java.util.Set;
import java.util.UUID;

public class AuthResponse {

    private String token;
    private String tokenType = "Bearer";
    private UUID userId;
    private String email;
    private String fullName;
    private String headline;
    private String avatarUrl;
    private Set<String> roles;
    private int availableCredits;

    public AuthResponse() {}

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private AuthResponse response = new AuthResponse();

        public Builder token(String token) { response.token = token; return this; }
        public Builder userId(UUID userId) { response.userId = userId; return this; }
        public Builder email(String email) { response.email = email; return this; }
        public Builder fullName(String fullName) { response.fullName = fullName; return this; }
        public Builder headline(String headline) { response.headline = headline; return this; }
        public Builder avatarUrl(String avatarUrl) { response.avatarUrl = avatarUrl; return this; }
        public Builder roles(Set<String> roles) { response.roles = roles; return this; }
        public Builder availableCredits(int credits) { response.availableCredits = credits; return this; }
        public AuthResponse build() { return response; }
    }

    public String getToken() { return token; }
    public String getTokenType() { return tokenType; }
    public UUID getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getHeadline() { return headline; }
    public String getAvatarUrl() { return avatarUrl; }
    public Set<String> getRoles() { return roles; }
    public int getAvailableCredits() { return availableCredits; }
}
