package com.example.appsoukaina_jabar.activities.admin;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.PostgresHelper;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {

    TextView nameDetail, emailDetail, locationDetail, scoreDetail;
    Button backBtn;

    GoogleMap gMap;
    double lat = 0.0, lon = 0.0;
    String userName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        nameDetail     = findViewById(R.id.userNameDetail);
        emailDetail    = findViewById(R.id.userEmailDetail);
        locationDetail = findViewById(R.id.userLocationDetail);
        scoreDetail    = findViewById(R.id.userScoreDetail);
        backBtn        = findViewById(R.id.backBtn);

        // Init map fragment
        SupportMapFragment mapFragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        int userId = getIntent().getIntExtra("userId", -1);
        if (userId != -1) {
            loadUserDetails(userId);
        } else {
            Toast.makeText(this, "Utilisateur non trouvé", Toast.LENGTH_SHORT).show();
            finish();
        }

        backBtn.setOnClickListener(v -> finish());
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        gMap = googleMap;
        gMap.getUiSettings().setZoomControlsEnabled(true);
        gMap.getUiSettings().setCompassEnabled(true);

        placeMarkerIfReady();
    }

    private void placeMarkerIfReady() {
        if (gMap == null) return;

        if (lat == 0.0 && lon == 0.0) {
            LatLng defaultLocation = new LatLng(33.5731, -7.5898); // Casablanca
            gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLocation, 10));
            return;
        }

        LatLng userLocation = new LatLng(lat, lon);
        gMap.addMarker(new MarkerOptions()
                .position(userLocation)
                .title(userName)
                .snippet("Appuyez pour plus d'infos")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));

        gMap.animateCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 15));
    }

    private void loadUserDetails(int userId) {
        Connection conn = PostgresHelper.getConnection();
        if (conn == null) return;

        try {
            String userSql = "SELECT name, email, latitude, longitude FROM users WHERE id=?";
            PreparedStatement pstmt = conn.prepareStatement(userSql);
            pstmt.setInt(1, userId);
            ResultSet userRs = pstmt.executeQuery();

            if (userRs.next()) {
                userName = userRs.getString("name");
                String email = userRs.getString("email");
                lat = userRs.getDouble("latitude");
                lon = userRs.getDouble("longitude");

                nameDetail.setText("👤 " + userName);
                emailDetail.setText("✉️ " + email);

                if (lat == 0.0 && lon == 0.0) {
                    locationDetail.setText("📍 Localisation non disponible");
                } else {
                    locationDetail.setText("📍 " + lat + ", " + lon);
                }

                placeMarkerIfReady();
            }
            userRs.close();
            pstmt.close();

            String resSql = "SELECT quiz_score, personality_type, scan_result FROM results WHERE user_id=? ORDER BY id DESC LIMIT 1";
            pstmt = conn.prepareStatement(resSql);
            pstmt.setInt(1, userId);
            ResultSet resRs = pstmt.executeQuery();

            if (resRs.next()) {
                int score = resRs.getInt("quiz_score");
                String pType = resRs.getString("personality_type");
                String sRes = resRs.getString("scan_result");
                scoreDetail.setText(
                        "🧠 Personnalité: " + pType +
                                "\n📊 Score: " + score + "/10" +
                                "\n🔍 Scan: " + sRes
                );
            } else {
                scoreDetail.setText("Aucun résultat de test trouvé.");
            }
            resRs.close();
            pstmt.close();

        } catch (Exception e) {
            Log.e("MapActivity", "Error loading details", e);
        }
    }
}
