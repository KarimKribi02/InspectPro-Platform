package com.inspectpro.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.inspectpro.mobile.model.LoginRequest;
import com.inspectpro.mobile.model.LoginResponse;
import com.inspectpro.mobile.network.ApiClient;
import com.inspectpro.mobile.network.ApiService;
import com.inspectpro.mobile.network.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin;
    private ProgressBar progress;
    private TextView tvCurrentServer;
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

        TextView tvBrandTitle = findViewById(R.id.tvBrandTitle);
        SpannableString brand = new SpannableString("InspectPro");
        brand.setSpan(
                new ForegroundColorSpan(ContextCompat.getColor(this, R.color.blue_bright)),
                7, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvBrandTitle.setText(brand);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);
        tvCurrentServer = findViewById(R.id.tvCurrentServer);

        refreshServerLabel();
        btnLogin.setOnClickListener(v -> doLogin());
        findViewById(R.id.btnServerConfig).setOnClickListener(v -> showServerUrlDialog());
    }

    private void refreshServerLabel() {
        tvCurrentServer.setText("Serveur : " + session.getBaseUrl());
    }

    private void showServerUrlDialog() {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint(ApiService.BASE_URL);
        input.setText(session.getBaseUrl());
        input.setSelection(input.getText().length());
        container.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("Configurer l'URL du serveur")
                .setMessage("Adresse de l'API Spring Boot (ex. http://10.0.2.2:8081/api/)")
                .setView(container)
                .setNeutralButton("Par défaut", (dialog, which) -> {
                    session.setBaseUrl(ApiService.BASE_URL);
                    ApiClient.reset();
                    refreshServerLabel();
                    Toast.makeText(this, "URL réinitialisée", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Enregistrer", (dialog, which) -> {
                    String url = input.getText().toString().trim();
                    if (url.isEmpty()) {
                        Toast.makeText(this, "URL invalide", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    session.setBaseUrl(url);
                    ApiClient.reset();
                    refreshServerLabel();
                    Toast.makeText(this, "Serveur mis à jour : " + session.getBaseUrl(), Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void doLogin() {
        String email = String.valueOf(etEmail.getText()).trim();
        String password = String.valueOf(etPassword.getText());
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Email et mot de passe requis", Toast.LENGTH_SHORT).show();
            return;
        }
        setLoading(true);
        try {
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
        } catch (IllegalArgumentException e) {
            setLoading(false);
            Toast.makeText(this, "URL serveur invalide : " + session.getBaseUrl(), Toast.LENGTH_LONG).show();
        }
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
