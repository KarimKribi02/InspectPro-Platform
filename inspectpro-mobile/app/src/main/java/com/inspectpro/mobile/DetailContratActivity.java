package com.inspectpro.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.gson.Gson;
import com.inspectpro.mobile.model.Contract;
import com.inspectpro.mobile.model.Vehicle;

public class DetailContratActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_contrat);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        String json = getIntent().getStringExtra(Extras.CONTRACT_JSON);
        Contract c = new Gson().fromJson(json, Contract.class);

        ((TextView) findViewById(R.id.tvContractInfo)).setText(
                "Contrat n° " + c.getId()
                        + "\nStatut : " + ContractAdapter.statusLabel(c.getStatus())
                        + "\nClient : " + c.getClientName()
                        + "\nCIN : " + nz(c.getClientCin())
                        + "\nTéléphone : " + nz(c.getClientPhone())
                        + "\nDébut : " + nz(c.getStartDate())
                        + "\nFin : " + nz(c.getEndDate())
                        + "\nTarif / jour : " + (c.getDailyRate() == null ? "-" : c.getDailyRate() + " MAD")
                        + "\nCaution : " + (c.getDeposit() == null ? "-" : c.getDeposit() + " MAD"));

        Vehicle v = c.getVehicle();
        if (v != null) {
            ((TextView) findViewById(R.id.tvVehicleInfo)).setText(
                    v.getBrand() + " " + v.getModel()
                            + "\nImmatriculation : " + nz(v.getLicensePlate())
                            + "\nKilométrage : " + (v.getMileage() == null ? "-" : v.getMileage() + " km")
                            + "\nCarburant : " + (v.getFuelLevel() == null ? "-" : v.getFuelLevel() + " %")
                            + "\nStatut : " + nz(v.getStatus()));
        }

        boolean checkOut = "ACTIVE".equals(c.getStatus());
        MaterialButton btn = findViewById(R.id.btnStart);
        btn.setText(checkOut ? "Démarrer Check-out" : "Démarrer Check-in");
        btn.setOnClickListener(x -> {
            Intent i = new Intent(this, InspectionActivity.class);
            i.putExtra(Extras.CONTRACT_JSON, json);
            i.putExtra(Extras.TYPE, checkOut ? "CHECK_OUT" : "CHECK_IN");
            startActivity(i);
        });
    }

    private static String nz(String s) {
        return s == null ? "-" : s;
    }
}
