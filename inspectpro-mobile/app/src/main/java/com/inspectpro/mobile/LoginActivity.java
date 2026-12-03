package com.inspectpro.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.inspectpro.mobile.model.LoginRequest;
import com.inspectpro.mobile.model.LoginResponse;
import com.inspectpro.mobile.network.ApiClient;
import com.inspectpro.mobile.network.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private com.google.android.material.textfield.TextInputEditText etEmail, etPassword;
    private Button btnLogin;
    private ProgressBar progress;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
        if (session.isLoggedIn()) {
            goToAccueil();
            return;
        }
        setContentView(R.layout.activity_login);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);
        btnLogin.setOnClickListener(v -> doLogin());
    }

    private void doLogin() {
        String email = String.valueOf(etEmail.getText()).trim();
        String password = String.valueOf(etPassword.getText());
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Email et mot de passe requis", Toast.LENGTH_SHORT).show();
            return;
        }
        setLoading(true);
        ApiClient.get(this).login(new LoginRequest(email, password)).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                setLoading(false);
                LoginResponse body = response.body();
                if (response.isSuccessful() && body != null && body.getToken() != null) {
                    Long id = body.getAgentId();
                    String name = body.getAgentName();
                    session.saveSession(body.getToken(), id != null ? id : -1L, name != null ? name : email);
                    goToAccueil();
                } else {
                    Toast.makeText(LoginActivity.this, "Identifiants invalides (" + response.code() + ")",
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                setLoading(false);
                Toast.makeText(LoginActivity.this, "Erreur réseau : " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
    }

    private void goToAccueil() {
        startActivity(new Intent(this, AccueilActivity.class));
        finish();
    }
}

