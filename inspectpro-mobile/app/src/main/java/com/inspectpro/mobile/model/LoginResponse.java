package com.inspectpro.mobile.model;

/**
 * Réponse tolérante de auth/login : accepte soit les champs à plat
 * (token, id, fullName, ...) soit un objet imbriqué "user".
 */
public class LoginResponse {
    private String token;
    private Long id;
    private String fullName;
    private String email;
    private String role;
    private User user;

    public String getToken() { return token; }

    public Long getAgentId() {
        if (user != null && user.getId() != null) return user.getId();
        return id;
    }

    public String getAgentName() {
        if (user != null && user.getFullName() != null) return user.getFullName();
        return fullName;
    }
}

