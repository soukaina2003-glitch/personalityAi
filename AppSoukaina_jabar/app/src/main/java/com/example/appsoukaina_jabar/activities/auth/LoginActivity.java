package com.example.appsoukaina_jabar.activities.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.activities.admin.AdminDashboardActivity;
import com.example.appsoukaina_jabar.activities.user.HomeActivity;
import com.example.appsoukaina_jabar.database.DatabaseHelper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class LoginActivity extends AppCompatActivity {

    EditText email, password;
    Button loginBtn;
    TextView goToRegister;
    DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email    = findViewById(R.id.email);
        password = findViewById(R.id.password);
        loginBtn = findViewById(R.id.loginBtn);
        goToRegister = findViewById(R.id.goToRegister);

        db = new DatabaseHelper(this);

        loginBtn.setOnClickListener(v -> {
            String emailTxt = email.getText().toString().trim();
            String passTxt  = password.getText().toString().trim();

            if (emailTxt.isEmpty() || passTxt.isEmpty()) {
                Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
                return;
            }

            // Hash du mot de passe saisi pour correspondre au stockage
            String hashedPassword = hashPassword(passTxt);
            if (hashedPassword == null) {
                Toast.makeText(this, "Erreur interne, veuillez réessayer.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Cursor et database fermés garantis par try-finally
            SQLiteDatabase database = db.getReadableDatabase();
            Cursor c = null;
            try {
                c = database.rawQuery(
                        "SELECT id, name, role FROM users WHERE email=? AND password=?",
                        new String[]{emailTxt, hashedPassword}
                );

                if (c.moveToFirst()) {
                    int    id   = c.getInt(c.getColumnIndexOrThrow("id"));
                    String name = c.getString(c.getColumnIndexOrThrow("name"));
                    String role = c.getString(c.getColumnIndexOrThrow("role"));

                    // Sauvegarde session
                    SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
                    prefs.edit()
                            .putInt("userId", id)
                            .putString("userName", name)
                            .putString("userRole", role)
                            .apply();

                    Intent intent = "admin".equals(role)
                            ? new Intent(this, AdminDashboardActivity.class)
                            : new Intent(this, HomeActivity.class);
                    startActivity(intent);
                    finish();

                } else {
                    Toast.makeText(this, "Email ou mot de passe incorrect", Toast.LENGTH_SHORT).show();
                }

            } finally {
                if (c != null) c.close();
                database.close();
            }
        });

        goToRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class))
        );
    }

    /**
     * Même fonction que dans RegisterActivity — à déplacer dans une classe
     * utilitaire partagée (ex: PasswordUtils) pour éviter la duplication.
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
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}