package com.example.appsoukaina_jabar.activities.admin;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.activities.auth.LoginActivity;
import com.example.appsoukaina_jabar.database.DatabaseHelper;

public class AdminDashboardActivity extends AppCompatActivity {

    private TextView totalUsersCount, totalScansCount;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        dbHelper = new DatabaseHelper(this);
        totalUsersCount = findViewById(R.id.totalUsersCount);
        totalScansCount = findViewById(R.id.totalScansCount);
        
        CardView analyticsCard = findViewById(R.id.analyticsBtnCard);
        CardView usersBtnCard = findViewById(R.id.usersBtnCard);
        Button logoutBtn = findViewById(R.id.logoutBtn);

        loadStats();

        // Voir la liste des utilisateurs et leur localisation
        usersBtnCard.setOnClickListener(v -> {
            startActivity(new Intent(this, UserListActivity.class));
        });

        // Afficher un résumé des personnalités détectées
        analyticsCard.setOnClickListener(v -> {
            loadDetailedStats();
        });

        logoutBtn.setOnClickListener(v -> {
            getSharedPreferences("UserPrefs", MODE_PRIVATE).edit().clear().apply();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void loadStats() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Nombre d'utilisateurs (hors admin)
        Cursor userCursor = db.rawQuery("SELECT COUNT(*) FROM users WHERE role='user'", null);
        if (userCursor.moveToFirst()) {
            totalUsersCount.setText(String.valueOf(userCursor.getInt(0)));
        }
        userCursor.close();

        // Nombre total de tests (Quiz + Scan) effectués
        Cursor resultCursor = db.rawQuery("SELECT COUNT(*) FROM results", null);
        if (resultCursor.moveToFirst()) {
            totalScansCount.setText(String.valueOf(resultCursor.getInt(0)));
        }
        resultCursor.close();
    }

    private void loadDetailedStats() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT personality_type, COUNT(*) FROM results GROUP BY personality_type", null);
        
        StringBuilder report = new StringBuilder("Répartition des profils :\n");
        if (cursor.getCount() == 0) {
            report.append("Aucune donnée disponible.");
        } else {
            while (cursor.moveToNext()) {
                report.append("- ").append(cursor.getString(0)).append(" : ").append(cursor.getInt(1)).append("\n");
            }
        }
        cursor.close();
        
        Toast.makeText(this, report.toString(), Toast.LENGTH_LONG).show();
    }
}
