package com.example.appsoukaina_jabar.activities.auth;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.DatabaseHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class RegisterActivity extends AppCompatActivity {

    EditText name, email, password;
    Button registerBtn;
    TextView backToLogin;
    DatabaseHelper db;
    FusedLocationProviderClient fusedLocationClient;
    double latitude = 0.0, longitude = 0.0;
    String nameTxt, emailTxt, passTxt;

    // Flag pour éviter les double-demandes de permission
    private boolean isRequestingPermission = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        name = findViewById(R.id.name);
        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        registerBtn = findViewById(R.id.registerBtn);
        backToLogin = findViewById(R.id.backToLogin);

        db = new DatabaseHelper(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        registerBtn.setOnClickListener(v -> {
            nameTxt = name.getText().toString().trim();
            emailTxt = email.getText().toString().trim();
            passTxt = password.getText().toString().trim();

            if (nameTxt.isEmpty() || emailTxt.isEmpty() || passTxt.isEmpty()) {
                Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
                return;
            }

            // Désactiver le bouton pour éviter les clics multiples / permission spam
            registerBtn.setEnabled(false);
            handleLocationAndRegister();
        });

        backToLogin.setOnClickListener(v -> finish());
    }

    private void handleLocationAndRegister() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            // Éviter de demander la permission plusieurs fois en même temps
            if (!isRequestingPermission) {
                isRequestingPermission = true;
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                        100
                );
            }
        } else {
            fetchLocationAndSave();
        }
    }

    private void fetchLocationAndSave() {
        try {
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    latitude = location.getLatitude();
                    longitude = location.getLongitude();
                }
                saveUser();
            }).addOnFailureListener(this, e -> {
                // En cas d'échec de récupération de position, on enregistre quand même
                saveUser();
            });
        } catch (SecurityException e) {
            saveUser();
        }
    }

    private void saveUser() {
        // Hash du mot de passe avant stockage
        String hashedPassword = hashPassword(passTxt);
        if (hashedPassword == null) {
            Toast.makeText(this, "Erreur interne, veuillez réessayer.", Toast.LENGTH_SHORT).show();
            registerBtn.setEnabled(true);
            return;
        }

        // Utilisation de try-finally pour garantir la fermeture de la DB
        SQLiteDatabase database = db.getWritableDatabase();
        try {
            ContentValues cv = new ContentValues();
            cv.put("name", nameTxt);
            cv.put("email", emailTxt);
            cv.put("password", hashedPassword);
            cv.put("role", "user");
            cv.put("latitude", latitude);
            cv.put("longitude", longitude);

            long result = database.insert("users", null, cv);
            if (result != -1) {
                Toast.makeText(this, "Inscription réussie !", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Erreur d'inscription (Email déjà utilisé ?)", Toast.LENGTH_SHORT).show();
                registerBtn.setEnabled(true);
            }
        } finally {
            database.close();
        }
    }

    /**
     * Hash SHA-256 du mot de passe.
     * Pour la production, préférer bcrypt via une lib externe.
     */
    private String hashPassword(String plainPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(plainPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        isRequestingPermission = false;
        if (requestCode == 100) {
            // On enregistre qu'il accepte ou non la permission
            fetchLocationAndSave();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Fermeture du DatabaseHelper si l'activité est détruite
        if (db != null) {
            db.close();
        }
    }
}