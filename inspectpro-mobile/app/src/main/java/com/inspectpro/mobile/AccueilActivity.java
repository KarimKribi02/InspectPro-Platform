package com.inspectpro.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.inspectpro.mobile.model.Contract;
import com.inspectpro.mobile.network.ApiClient;
import com.inspectpro.mobile.network.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AccueilActivity extends AppCompatActivity {

    private static final String FILTER_ALL = "ALL";
    private static final String FILTER_RESERVED = "RESERVED";
    private static final String FILTER_ACTIVE = "ACTIVE";

    private SessionManager session;
    private ContractAdapter adapter;
    private ProgressBar progress;
    private View emptyView;
    private TextView tvCountCheckIn, tvCountCheckOut;
    private TextView chipAll, chipCheckIn, chipCheckOut;

    private final List<Contract> allContracts = new ArrayList<>();
    private String currentFilter = FILTER_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_accueil);
        session = new SessionManager(this);

        String agentName = session.getAgentName();
        if (agentName == null || agentName.trim().isEmpty()) agentName = "Agent";
        ((TextView) findViewById(R.id.tvAgentGreeting)).setText("Bonjour, " + agentName + " 👋");

        progress = findViewById(R.id.progress);
        emptyView = findViewById(R.id.emptyView);
        tvCountCheckIn = findViewById(R.id.tvCountCheckIn);
        tvCountCheckOut = findViewById(R.id.tvCountCheckOut);

        chipAll = findViewById(R.id.chipAll);
        chipCheckIn = findViewById(R.id.chipCheckIn);
        chipCheckOut = findViewById(R.id.chipCheckOut);

        chipAll.setOnClickListener(v -> setFilter(FILTER_ALL));
        chipCheckIn.setOnClickListener(v -> setFilter(FILTER_RESERVED));
        chipCheckOut.setOnClickListener(v -> setFilter(FILTER_ACTIVE));

        findViewById(R.id.cardStatCheckIn).setOnClickListener(v -> setFilter(FILTER_RESERVED));
        findViewById(R.id.cardStatCheckOut).setOnClickListener(v -> setFilter(FILTER_ACTIVE));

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

    private void setFilter(String filter) {
        currentFilter = filter;
        styleChip(chipAll, FILTER_ALL.equals(filter));
        styleChip(chipCheckIn, FILTER_RESERVED.equals(filter));
        styleChip(chipCheckOut, FILTER_ACTIVE.equals(filter));
        applyFilter();
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active ? R.drawable.bg_pill_blue : R.drawable.bg_pill_white);
        chip.setTextColor(ContextCompat.getColor(this, active ? R.color.white : R.color.text_body));
    }

    private void applyFilter() {
        List<Contract> filtered = new ArrayList<>();
        for (Contract c : allContracts) {
            if (FILTER_ALL.equals(currentFilter) || currentFilter.equals(c.getStatus())) {
                filtered.add(c);
            }
        }
        adapter.setItems(filtered);
        emptyView.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void updateStats() {
        int checkIn = 0;
        int checkOut = 0;
        for (Contract c : allContracts) {
            if ("RESERVED".equals(c.getStatus())) checkIn++;
            else if ("ACTIVE".equals(c.getStatus())) checkOut++;
        }
        tvCountCheckIn.setText(String.valueOf(checkIn));
        tvCountCheckOut.setText(String.valueOf(checkOut));
    }

    private void loadContracts() {
        progress.setVisibility(View.VISIBLE);
        emptyView.setVisibility(View.GONE);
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
                    allContracts.clear();
                    allContracts.addAll(response.body());
                    updateStats();
                    applyFilter();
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
