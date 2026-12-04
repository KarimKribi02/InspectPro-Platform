package com.inspectpro.mobile.network;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREFS = "inspectpro_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_AGENT_ID = "agentId";
    private static final String KEY_AGENT_NAME = "agentName";
    private static final String KEY_BASE_URL = "baseUrl";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void saveSession(String token, long agentId, String agentName) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putLong(KEY_AGENT_ID, agentId)
                .putString(KEY_AGENT_NAME, agentName)
                .apply();
    }

    public String getToken() { return prefs.getString(KEY_TOKEN, null); }
    public long getAgentId() { return prefs.getLong(KEY_AGENT_ID, -1L); }
    public String getAgentName() { return prefs.getString(KEY_AGENT_NAME, ""); }
    public boolean isLoggedIn() { return getToken() != null; }

    public String getBaseUrl() {
        return prefs.getString(KEY_BASE_URL, ApiService.BASE_URL);
    }

    public void setBaseUrl(String url) {
        if (url == null) return;
        String clean = url.trim();
        if (clean.isEmpty()) {
            clean = ApiService.BASE_URL;
        } else {
            if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
                clean = "http://" + clean;
            }
            if (!clean.endsWith("/")) {
                clean = clean + "/";
            }
        }
        prefs.edit().putString(KEY_BASE_URL, clean).apply();
    }

    /** Déconnecte l'agent sans effacer l'URL du serveur configurée. */
    public void clear() {
        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_AGENT_ID)
                .remove(KEY_AGENT_NAME)
                .apply();
    }
}
