package com.inspectpro.desktop.service;

public final class SessionManager {
    private static String token;
    private static String email;

    private SessionManager() {}

    public static String getToken() { return token; }
    public static void setToken(String t) { token = t; }
    public static String getEmail() { return email; }
    public static void setEmail(String e) { email = e; }
    public static boolean isLoggedIn() { return token != null && !token.isBlank(); }
    public static void clear() { token = null; email = null; }
}

