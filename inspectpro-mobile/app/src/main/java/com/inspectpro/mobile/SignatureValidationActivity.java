package com.inspectpro.mobile;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.inspectpro.mobile.model.Contract;
import com.inspectpro.mobile.model.Damage;
import com.inspectpro.mobile.model.Inspection;
import com.inspectpro.mobile.model.User;
import com.inspectpro.mobile.network.ApiClient;
import com.inspectpro.mobile.network.SessionManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SignatureValidationActivity extends AppCompatActivity {

    private SignatureView signAgent, signClient;
    private Button btnValidate;
    private ProgressBar progress;
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signature_validation);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        signAgent = findViewById(R.id.signAgent);
        signClient = findViewById(R.id.signClient);
        btnValidate = findViewById(R.id.btnValidate);
        progress = findViewById(R.id.progress);

        findViewById(R.id.btnClearAgent).setOnClickListener(v -> signAgent.clear());
        findViewById(R.id.btnClearClient).setOnClickListener(v -> signClient.clear());
        btnValidate.setOnClickListener(v -> validate());
    }

    private void validate() {
        if (signAgent.isEmpty() || signClient.isEmpty()) {
            Toast.makeText(this, "Les deux signatures sont requises", Toast.LENGTH_SHORT).show();
            return;
        }
        setLoading(true);
        try {
            File agentFile = saveSignature(signAgent.toBitmap(), "sign_agent_");
            File clientFile = saveSignature(signClient.toBitmap(), "sign_client_");

            ApiClient.uploadFile(this, agentFile, "image/png", new ApiClient.UploadCallback() {
                @Override
                public void onSuccess(String agentUrl) {
                    ApiClient.uploadFile(SignatureValidationActivity.this, clientFile, "image/png",
                            new ApiClient.UploadCallback() {
                                @Override
                                public void onSuccess(String clientUrl) {
                                    sendInspection(agentUrl, clientUrl);
                                }

                                @Override
                                public void onError(String message) {
                                    fail(message);
                                }
                            });
                }

                @Override
                public void onError(String message) {
                    fail(message);
                }
            });
        } catch (Exception e) {
            fail("Erreur signature : " + e.getMessage());
        }
    }

    private File saveSignature(Bitmap bmp, String prefix) throws Exception {
        File dir = new File(getCacheDir(), "photos");
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, prefix + System.currentTimeMillis() + ".png");
        try (FileOutputStream out = new FileOutputStream(f)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return f;
    }

    private void sendInspection(String agentUrl, String clientUrl) {
        Intent in = getIntent();
        SessionManager session = new SessionManager(this);

        Inspection ins = new Inspection();
        ins.setType(in.getStringExtra(Extras.TYPE));
        ins.setMileage(in.getIntExtra(Extras.MILEAGE, 0));
        ins.setFuelLevel(in.getIntExtra(Extras.FUEL, 0));
        ins.setGpsCoords(in.getStringExtra(Extras.GPS));
        ins.setNotes(in.getStringExtra(Extras.NOTES));
        ins.setAgentSignaturePath(agentUrl);
        ins.setClientSignaturePath(clientUrl);
        ins.setContract(gson.fromJson(in.getStringExtra(Extras.CONTRACT_JSON), Contract.class));

        User agent = new User();
        agent.setId(session.getAgentId());
        agent.setFullName(session.getAgentName());
        ins.setAgent(agent);

        List<Damage> damages = gson.fromJson(in.getStringExtra(Extras.DAMAGES_JSON),
                new TypeToken<List<Damage>>() {}.getType());
        ins.setDamages(damages != null ? damages : new ArrayList<>());

        ApiClient.get(this).createInspection(ins).enqueue(new Callback<Inspection>() {
            @Override
            public void onResponse(Call<Inspection> call, Response<Inspection> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(SignatureValidationActivity.this,
                            "Inspection scellée avec succès ✔", Toast.LENGTH_LONG).show();
                    Intent home = new Intent(SignatureValidationActivity.this, AccueilActivity.class);
                    home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(home);
                    finish();
                } else {
                    fail("Erreur serveur " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Inspection> call, Throwable t) {
                fail("Erreur réseau : " + t.getMessage());
            }
        });
    }

    private void fail(String message) {
        setLoading(false);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnValidate.setEnabled(!loading);
    }
}

