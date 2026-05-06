package com.example.appsoukaina_jabar.activities.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.activities.admin.AdminDashboardActivity;
import com.example.appsoukaina_jabar.activities.user.HomeActivity;
import com.example.appsoukaina_jabar.database.PostgresHelper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    private EditText email, password;
    private Button loginBtn;
    private TextView goToRegister;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        loginBtn = findViewById(R.id.loginBtn);
        goToRegister = findViewById(R.id.goToRegister);

        // Initialiser la base PostgreSQL en arrière-plan avec un petit délai
        mainHandler.postDelayed(() -> executorService.execute(() -> {
            try {
                PostgresHelper.setupDatabase();
            } catch (Exception e) {
                Log.e("LoginActivity", "Erreur init DB", e);
            }
        }), 500);

        loginBtn.setOnClickListener(v -> performLogin());

        goToRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class))
        );
    }

    private void performLogin() {
        String emailTxt = email.getText().toString().trim();
        String passTxt = password.getText().toString().trim();

        if (emailTxt.isEmpty() || passTxt.isEmpty()) {
            Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
            return;
        }

        loginBtn.setEnabled(false);
        loginBtn.setText("Connexion...");

        executorService.execute(() -> {
            try {
                String hashedPassword = hashPassword(passTxt);
                Connection conn = PostgresHelper.getConnection();

                if (conn == null) {
                    mainHandler.post(() -> {
                        Toast.makeText(this, "Impossible de se connecter au serveur", Toast.LENGTH_LONG).show();
                        resetLoginButton();
                    });
                    return;
                }

                String sql = "SELECT id, name, role FROM users WHERE email=? AND password=?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, emailTxt);
                    pstmt.setString(2, hashedPassword);

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            int id = rs.getInt("id");
                            String name = rs.getString("name");
                            String role = rs.getString("role");

                            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
                            prefs.edit()
                                    .putInt("userId", id)
                                    .putString("userName", name)
                                    .putString("userRole", role)
                                    .apply();

                            mainHandler.post(() -> {
                                Intent intent = "admin".equals(role)
                                        ? new Intent(this, AdminDashboardActivity.class)
                                        : new Intent(this, HomeActivity.class);
                                startActivity(intent);
                                finish();
                            });
                        } else {
                            mainHandler.post(() -> {
                                Toast.makeText(this, "Email ou mot de passe incorrect", Toast.LENGTH_SHORT).show();
                                resetLoginButton();
                            });
                        }
                    }
                }
            } catch (Exception e) {
                Log.e("LoginActivity", "Erreur SQL", e);
                mainHandler.post(() -> {
                    Toast.makeText(this, "Erreur : " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    resetLoginButton();
                });
            }
        });
    }

    private void resetLoginButton() {
        loginBtn.setEnabled(true);
        loginBtn.setText("Se connecter");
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
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
