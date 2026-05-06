package com.example.appsoukaina_jabar.activities.admin;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.activities.auth.LoginActivity;
import com.example.appsoukaina_jabar.database.PostgresHelper;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class AdminDashboardActivity extends AppCompatActivity {

    private TextView totalUsersCount, totalScansCount, recentActivityList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        totalUsersCount = findViewById(R.id.totalUsersCount);
        totalScansCount = findViewById(R.id.totalScansCount);
        recentActivityList = findViewById(R.id.recentActivityList);
        
        CardView usersBtnCard = findViewById(R.id.usersBtnCard);
        CardView mapBtnCard = findViewById(R.id.mapBtnCard);
        CardView manageQuestionsCard = findViewById(R.id.manageQuestionsCard);
        ImageButton refreshBtn = findViewById(R.id.refreshBtn);
        Button logoutBtn = findViewById(R.id.logoutBtn);

        loadData();

        refreshBtn.setOnClickListener(v -> {
            loadData();
            Toast.makeText(this, "Données actualisées", Toast.LENGTH_SHORT).show();
        });

        usersBtnCard.setOnClickListener(v -> startActivity(new Intent(this, UserListActivity.class)));
        
        mapBtnCard.setOnClickListener(v -> {
            Intent intent = new Intent(this, MapActivity.class);
            intent.putExtra("userId", -1); 
            startActivity(intent);
        });

        manageQuestionsCard.setOnClickListener(v -> startActivity(new Intent(this, ManageQuestionsActivity.class)));

        logoutBtn.setOnClickListener(v -> {
            getSharedPreferences("UserPrefs", MODE_PRIVATE).edit().clear().apply();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void loadData() {
        new Thread(() -> {
            final String usersCount = getStats("SELECT COUNT(*) FROM users WHERE role='user'");
            final String scansCount = getStats("SELECT COUNT(*) FROM results");
            final String activity = getRecentActivity();

            runOnUiThread(() -> {
                totalUsersCount.setText(usersCount);
                totalScansCount.setText(scansCount);
                recentActivityList.setText(activity);
            });
        }).start();
    }

    private String getStats(String query) {
        Connection conn = PostgresHelper.getConnection();
        if (conn == null) return "0";
        try (Statement st = conn.createStatement()) {
            ResultSet rs = st.executeQuery(query);
            if (rs.next()) return String.valueOf(rs.getInt(1));
        } catch (Exception e) {
            Log.e("AdminDashboard", "Error loading stats", e);
        }
        return "0";
    }

    private String getRecentActivity() {
        Connection conn = PostgresHelper.getConnection();
        if (conn == null) return "Erreur de connexion";

        try (Statement st = conn.createStatement()) {
            String q = "SELECT u.name, r.personality_type FROM results r JOIN users u ON r.user_id = u.id ORDER BY r.id DESC LIMIT 5";
            ResultSet rs = st.executeQuery(q);
            StringBuilder sb = new StringBuilder();
            boolean hasData = false;
            while (rs.next()) {
                hasData = true;
                sb.append("▸ ").append(rs.getString(1)).append(" : ").append(rs.getString(2)).append("\n");
            }
            if (hasData) return sb.toString();
        } catch (Exception e) {
            Log.e("AdminDashboard", "Error loading activity", e);
        }
        return "Aucune analyse récente.";
    }
}
