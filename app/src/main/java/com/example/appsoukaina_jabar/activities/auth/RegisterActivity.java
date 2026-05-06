package com.example.appsoukaina_jabar.activities.auth;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.PostgresHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;

public class RegisterActivity extends AppCompatActivity {

    EditText name, email, password;
    Button registerBtn;
    TextView backToLogin;
    FusedLocationProviderClient fusedLocationClient;
    double latitude = 0.0, longitude = 0.0;
    String nameTxt, emailTxt, passTxt;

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

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        registerBtn.setOnClickListener(v -> {
            nameTxt = name.getText().toString().trim();
            emailTxt = email.getText().toString().trim();
            passTxt = password.getText().toString().trim();

            if (nameTxt.isEmpty() || emailTxt.isEmpty() || passTxt.isEmpty()) {
                Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
                return;
            }

            registerBtn.setEnabled(false);
            handleLocationAndRegister();
        });

        backToLogin.setOnClickListener(v -> finish());
    }

    private void handleLocationAndRegister() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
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
                saveUser();
            });
        } catch (SecurityException e) {
            saveUser();
        }
    }

    // Dans C:/Users/hp/Desktop/AppSoukaina_jabbar/AppSoukaina_jabar/app/src/main/java/com/example/appsoukaina_jabar/activities/auth/RegisterActivity.java

    private void saveUser() {
        String hashedPassword = hashPassword(passTxt);
        if (hashedPassword == null) {
            Toast.makeText(this, "Erreur interne", Toast.LENGTH_SHORT).show();
            registerBtn.setEnabled(true);
            return;
        }

        // Exécuter l'inscription dans un thread séparé
        new Thread(() -> {
            Connection conn = PostgresHelper.getConnection();
            if (conn == null) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Erreur de connexion serveur", Toast.LENGTH_SHORT).show();
                    registerBtn.setEnabled(true);
                });
                return;
            }

            try {
                String sql = "INSERT INTO users (name, email, password, role, latitude, longitude) VALUES (?, ?, ?, ?, ?, ?)";
                PreparedStatement pstmt = conn.prepareStatement(sql);
                pstmt.setString(1, nameTxt);
                pstmt.setString(2, emailTxt);
                pstmt.setString(3, hashedPassword);
                pstmt.setString(4, "user");
                pstmt.setDouble(5, latitude);
                pstmt.setDouble(6, longitude);

                int affectedRows = pstmt.executeUpdate();
                runOnUiThread(() -> {
                    if (affectedRows > 0) {
                        Toast.makeText(this, "Inscription réussie !", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(this, LoginActivity.class));
                        finish();
                    } else {
                        Toast.makeText(this, "Erreur d'inscription", Toast.LENGTH_SHORT).show();
                        registerBtn.setEnabled(true);
                    }
                });
                pstmt.close();
            } catch (Exception e) {
                Log.e("RegisterActivity", "SQL Error", e);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Erreur d'inscription (Email déjà utilisé ?)", Toast.LENGTH_SHORT).show();
                    registerBtn.setEnabled(true);
                });
            }
        }).start();
    }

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
            return null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        isRequestingPermission = false;
        if (requestCode == 100) {
            fetchLocationAndSave();
        }
    }
}
