package com.inspectpro.mobile;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.location.Location;
import android.location.LocationManager;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.inspectpro.mobile.model.Contract;
import com.inspectpro.mobile.model.Damage;
import com.inspectpro.mobile.network.ApiClient;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class InspectionActivity extends AppCompatActivity {

    private static final String[] ZONES = {"AVANT_DROIT", "AVANT_GAUCHE", "ARRIERE", "PARE_CHOC", "INTERIEUR"};
    private static final String SIMULATED_GPS = "31.6295, -7.9811";

    private TextInputEditText etMileage, etNotes, etDamageDesc;
    private TextView tvFuelBadge;
    private TextView btnSevLow, btnSevMedium, btnSevHigh;
    private SeekBar seekFuel;
    private Spinner spZone;
    private ProgressBar progress;
    private DamageAdapter damageAdapter;

    private String contractJson, type;
    private String selectedSeverity = "MEDIUM";
    private String lastGps = SIMULATED_GPS;

    // État de la photo en cours
    private File pendingFile;
    private String pendingZone, pendingSeverity, pendingDesc;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                        == PackageManager.PERMISSION_GRANTED) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Permission caméra refusée", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Uri> takePicture =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && pendingFile != null) {
                    processPhoto(pendingFile, pendingZone, pendingSeverity, pendingDesc);
                } else {
                    Toast.makeText(this, "Photo annulée", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inspection);

        contractJson = getIntent().getStringExtra(Extras.CONTRACT_JSON);
        type = getIntent().getStringExtra(Extras.TYPE);
        Contract contract = new Gson().fromJson(contractJson, Contract.class);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.tvToolbarTitle)).setText(
                "CHECK_OUT".equals(type) ? "Inspection Check-out" : "Inspection Check-in");

        etMileage = findViewById(R.id.etMileage);
        etNotes = findViewById(R.id.etNotes);
        etDamageDesc = findViewById(R.id.etDamageDesc);
        tvFuelBadge = findViewById(R.id.tvFuelBadge);
        seekFuel = findViewById(R.id.seekFuel);
        spZone = findViewById(R.id.spZone);
        btnSevLow = findViewById(R.id.btnSevLow);
        btnSevMedium = findViewById(R.id.btnSevMedium);
        btnSevHigh = findViewById(R.id.btnSevHigh);
        progress = findViewById(R.id.progress);

        if (contract != null && contract.getVehicle() != null) {
            if (contract.getVehicle().getMileage() != null) {
                etMileage.setText(String.valueOf(contract.getVehicle().getMileage()));
            }
            if (contract.getVehicle().getFuelLevel() != null) {
                int fuel = contract.getVehicle().getFuelLevel();
                seekFuel.setProgress(fuel);
                tvFuelBadge.setText(fuel + "%");
            }
        }

        spZone.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, ZONES));

        btnSevLow.setOnClickListener(v -> selectSeverity("LOW"));
        btnSevMedium.setOnClickListener(v -> selectSeverity("MEDIUM"));
        btnSevHigh.setOnClickListener(v -> selectSeverity("HIGH"));
        selectSeverity("MEDIUM");

        seekFuel.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                tvFuelBadge.setText(p + "%");
            }

            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });

        damageAdapter = new DamageAdapter();
        RecyclerView rv = findViewById(R.id.rvDamages);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(damageAdapter);

        findViewById(R.id.btnPhoto).setOnClickListener(v -> requestPermissionsAndShoot());
        findViewById(R.id.btnSignatures).setOnClickListener(v -> goToSignatures());
    }

    private void selectSeverity(String severity) {
        selectedSeverity = severity;
        styleSeverityButton(btnSevLow, "LOW".equals(severity));
        styleSeverityButton(btnSevMedium, "MEDIUM".equals(severity));
        styleSeverityButton(btnSevHigh, "HIGH".equals(severity));
    }

    private void styleSeverityButton(TextView btn, boolean selected) {
        btn.setBackgroundResource(selected ? R.drawable.bg_severity_selected : R.drawable.bg_severity_unselected);
        btn.setTextColor(ContextCompat.getColor(this, selected ? R.color.white : R.color.text_body));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    private void requestPermissionsAndShoot() {
        boolean cam = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
        boolean loc = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (cam && loc) {
            launchCamera();
        } else {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    private void launchCamera() {
        try {
            File dir = new File(getCacheDir(), "photos");
            if (!dir.exists()) dir.mkdirs();
            pendingFile = new File(dir, "damage_" + System.currentTimeMillis() + ".jpg");
            pendingZone = (String) spZone.getSelectedItem();
            pendingSeverity = selectedSeverity;
            pendingDesc = String.valueOf(etDamageDesc.getText()).trim();
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", pendingFile);
            takePicture.launch(uri);
        } catch (Exception e) {
            Toast.makeText(this, "Impossible d'ouvrir la caméra : " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** Retourne "lat, lng" depuis le dernier fix connu, sinon GPS simulé. */
    @SuppressLint("MissingPermission")
    private String currentGps() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) return SIMULATED_GPS;
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            Location best = null;
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getAccuracy() < best.getAccuracy())) best = l;
            }
            if (best != null) {
                return String.format(Locale.US, "%.4f, %.4f", best.getLatitude(), best.getLongitude());
            }
        } catch (Exception ignored) {
        }
        return SIMULATED_GPS;
    }

    private void processPhoto(File file, String zone, String severity, String desc) {
        progress.setVisibility(View.VISIBLE);
        final String gps = currentGps();
        lastGps = gps;
        executor.execute(() -> {
            try {
                Bitmap bmp = decodeScaled(file, 1600);
                Bitmap marked = drawWatermark(bmp, gps);
                try (FileOutputStream out = new FileOutputStream(file)) {
                    marked.compress(Bitmap.CompressFormat.JPEG, 80, out);
                }
                runOnUiThread(() -> uploadPhoto(file, zone, severity, desc));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(this, "Erreur traitement photo : " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void uploadPhoto(File file, String zone, String severity, String desc) {
        ApiClient.uploadFile(this, file, "image/jpeg", new ApiClient.UploadCallback() {
            @Override
            public void onSuccess(String url) {
                progress.setVisibility(View.GONE);
                damageAdapter.add(new Damage(zone, severity, desc, url), file.getAbsolutePath());
                etDamageDesc.setText("");
                Toast.makeText(InspectionActivity.this, "Dégât ajouté", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                progress.setVisibility(View.GONE);
                Toast.makeText(InspectionActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static Bitmap decodeScaled(File file, int maxSide) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), o);
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / sample > maxSide) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath(), o);
        if (bmp == null) throw new Exception("image illisible");

        int orientation = new ExifInterface(file.getAbsolutePath())
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        int deg = orientation == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                : orientation == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                : orientation == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
        if (deg != 0) {
            Matrix m = new Matrix();
            m.postRotate(deg);
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
        }
        return bmp;
    }

    /** Bandeau rouge en bas avec texte blanc : date/heure + GPS. */
    private static Bitmap drawWatermark(Bitmap src, String gps) {
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(out);
        float w = out.getWidth(), h = out.getHeight();

        String date = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.FRANCE).format(new Date());
        String line1 = "InspectPro • " + date;
        String line2 = "GPS : " + gps;

        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setColor(Color.WHITE);
        text.setTextSize(Math.max(18f, w / 28f));
        text.setFakeBoldText(true);

        float pad = text.getTextSize() * 0.5f;
        float lineH = text.getTextSize() * 1.25f;
        float bandH = lineH * 2 + pad;

        Paint band = new Paint();
        band.setColor(Color.argb(220, 220, 38, 38));
        canvas.drawRect(0, h - bandH, w, h, band);

        canvas.drawText(line1, pad, h - bandH + pad / 2 + lineH * 0.9f, text);
        canvas.drawText(line2, pad, h - bandH + pad / 2 + lineH * 1.9f, text);
        return out;
    }

    private void goToSignatures() {
        String m = String.valueOf(etMileage.getText()).trim();
        if (m.isEmpty()) {
            etMileage.setError("Kilométrage requis");
            etMileage.requestFocus();
            return;
        }
        int mileage;
        try {
            mileage = Integer.parseInt(m);
        } catch (NumberFormatException e) {
            etMileage.setError("Valeur invalide");
            return;
        }
        Intent i = new Intent(this, SignatureValidationActivity.class);
        i.putExtra(Extras.CONTRACT_JSON, contractJson);
        i.putExtra(Extras.TYPE, type);
        i.putExtra(Extras.MILEAGE, mileage);
        i.putExtra(Extras.FUEL, seekFuel.getProgress());
        i.putExtra(Extras.NOTES, String.valueOf(etNotes.getText()).trim());
        i.putExtra(Extras.GPS, lastGps.equals(SIMULATED_GPS) ? currentGps() : lastGps);
        i.putExtra(Extras.DAMAGES_JSON, new Gson().toJson(damageAdapter.getDamages()));
        startActivity(i);
    }
}
