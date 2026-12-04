package com.inspectpro.mobile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.gson.Gson;
import com.inspectpro.mobile.model.Contract;
import com.inspectpro.mobile.model.Vehicle;

public class DetailContratActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_contrat);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String json = getIntent().getStringExtra(Extras.CONTRACT_JSON);
        Contract c = new Gson().fromJson(json, Contract.class);
        if (c == null) {
            finish();
            return;
        }

        ((TextView) findViewById(R.id.tvToolbarTitle)).setText("Détail Mission #" + (c.getId() != null ? c.getId() : ""));

        // Hero Véhicule
        Vehicle v = c.getVehicle();
        TextView tvVehicleTitle = findViewById(R.id.tvVehicleTitle);
        TextView tvVehiclePlate = findViewById(R.id.tvVehiclePlate);
        TextView tvMileageValue = findViewById(R.id.tvMileageValue);
        TextView tvFuelValue = findViewById(R.id.tvFuelValue);

        if (v != null) {
            String title = ((v.getBrand() != null ? v.getBrand() : "") + " " +
                    (v.getModel() != null ? v.getModel() : "")).trim();
            tvVehicleTitle.setText(title.isEmpty() ? "Véhicule" : title);
            tvVehiclePlate.setText(nz(v.getLicensePlate()));
            tvMileageValue.setText(v.getMileage() == null ? "-" : FormatUtils.formatInt(v.getMileage()) + " km");
            tvFuelValue.setText(v.getFuelLevel() == null ? "-" : v.getFuelLevel() + "%");
        } else {
            tvVehicleTitle.setText("Véhicule inconnu");
            tvVehiclePlate.setText("-");
            tvMileageValue.setText("-");
            tvFuelValue.setText("-");
        }

        // Informations Client
        ((TextView) findViewById(R.id.tvClientName)).setText("Nom : " + nz(c.getClientName()));
        ((TextView) findViewById(R.id.tvClientCin)).setText("CIN : " + nz(c.getClientCin()));
        ((TextView) findViewById(R.id.tvClientPhone)).setText("Téléphone : " + nz(c.getClientPhone()));
        ((TextView) findViewById(R.id.tvStartDate)).setText("Début : " + FormatUtils.formatLongDate(c.getStartDate()));
        ((TextView) findViewById(R.id.tvEndDate)).setText("Fin : " + FormatUtils.formatLongDate(c.getEndDate()));
        ((TextView) findViewById(R.id.tvDailyRate)).setText("Tarif Journalier : " + FormatUtils.formatMoney(c.getDailyRate()));
        ((TextView) findViewById(R.id.tvDeposit)).setText("Caution : " + FormatUtils.formatMoney(c.getDeposit()));

        ImageButton btnCall = findViewById(R.id.btnCallClient);
        String phone = c.getClientPhone();
        if (phone != null && !phone.trim().isEmpty()) {
            btnCall.setOnClickListener(view -> {
                Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.trim()));
                startActivity(dial);
            });
        } else {
            btnCall.setVisibility(View.GONE);
            btnCall.setOnClickListener(view ->
                    Toast.makeText(this, "Numéro de téléphone indisponible", Toast.LENGTH_SHORT).show());
        }

        boolean checkOut = "ACTIVE".equals(c.getStatus());
        MaterialButton btnStart = findViewById(R.id.btnStart);
        btnStart.setText(checkOut
                ? "Démarrer l'État des Lieux (Check-out)"
                : "Démarrer l'État des Lieux (Check-in)");
        btnStart.setOnClickListener(x -> {
            Intent i = new Intent(this, InspectionActivity.class);
            i.putExtra(Extras.CONTRACT_JSON, json);
            i.putExtra(Extras.TYPE, checkOut ? "CHECK_OUT" : "CHECK_IN");
            startActivity(i);
        });
    }

    private static String nz(String s) {
        return (s == null || s.trim().isEmpty()) ? "-" : s;
    }
}
