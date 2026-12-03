package com.inspectpro.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.inspectpro.mobile.model.Contract;
import com.inspectpro.mobile.network.ApiClient;
import com.inspectpro.mobile.network.SessionManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AccueilActivity extends AppCompatActivity {

    private SessionManager session;
    private ContractAdapter adapter;
    private ProgressBar progress;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_accueil);
        session = new SessionManager(this);

        ((TextView) findViewById(R.id.tvAgentName)).setText(session.getAgentName());
        progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);

        adapter = new ContractAdapter(contract -> {
            Intent i = new Intent(this, DetailContratActivity.class);
            i.putExtra(Extras.CONTRACT_JSON, new Gson().toJson(contract));
            startActivity(i);
        });
        RecyclerView rv = findViewById(R.id.rvContracts);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadContracts();
    }

    private void loadContracts() {
        progress.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        ApiClient.get(this).getPendingContracts().enqueue(new Callback<List<Contract>>() {
            @Override
            public void onResponse(Call<List<Contract>> call, Response<List<Contract>> response) {
                progress.setVisibility(View.GONE);
                if (response.code() == 401 || response.code() == 403) {
                    Toast.makeText(AccueilActivity.this, "Session expirée", Toast.LENGTH_SHORT).show();
                    logout();
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setItems(response.body());
                    tvEmpty.setVisibility(response.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(AccueilActivity.this, "Erreur " + response.code(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<List<Contract>> call, Throwable t) {
                progress.setVisibility(View.GONE);
                Toast.makeText(AccueilActivity.this, "Erreur réseau : " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void logout() {
        session.clear();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }
}

