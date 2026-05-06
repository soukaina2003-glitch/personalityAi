package com.example.appsoukaina_jabar.activities.admin;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentManager;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.DatabaseHelper;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {

    TextView nameDetail, emailDetail, locationDetail, scoreDetail;
    Button backBtn;
    DatabaseHelper dbHelper;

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

        dbHelper = new DatabaseHelper(this);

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

        // Place marker once map is ready (data may already be loaded)
        placeMarkerIfReady();
    }

    private void placeMarkerIfReady() {
        if (gMap == null) return;

        if (lat == 0.0 && lon == 0.0) {
            // Default view — no valid location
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
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor userCursor = null;
        Cursor resultCursor = null;

        try {
            userCursor = db.rawQuery(
                    "SELECT name, email, latitude, longitude FROM users WHERE id=?",
                    new String[]{String.valueOf(userId)}
            );

            if (userCursor.moveToFirst()) {
                userName   = userCursor.getString(userCursor.getColumnIndexOrThrow("name"));
                String email = userCursor.getString(userCursor.getColumnIndexOrThrow("email"));
                lat        = userCursor.getDouble(userCursor.getColumnIndexOrThrow("latitude"));
                lon        = userCursor.getDouble(userCursor.getColumnIndexOrThrow("longitude"));

                nameDetail.setText("👤 " + userName);
                emailDetail.setText("✉️ " + email);

                if (lat == 0.0 && lon == 0.0) {
                    locationDetail.setText("📍 Localisation non disponible");
                } else {
                    locationDetail.setText("📍 " + lat + ", " + lon);
                }

                // Try placing marker now (map may already be ready)
                placeMarkerIfReady();
            }

            resultCursor = db.rawQuery(
                    "SELECT quiz_score, personality_type, scan_result FROM results " +
                            "WHERE user_id=? ORDER BY id DESC LIMIT 1",
                    new String[]{String.valueOf(userId)}
            );

            if (resultCursor.moveToFirst()) {
                int    score = resultCursor.getInt(resultCursor.getColumnIndexOrThrow("quiz_score"));
                String pType = resultCursor.getString(resultCursor.getColumnIndexOrThrow("personality_type"));
                String sRes  = resultCursor.getString(resultCursor.getColumnIndexOrThrow("scan_result"));
                scoreDetail.setText(
                        "🧠 Personnalité: " + pType +
                                "\n📊 Score: " + score + "/10" +
                                "\n🔍 Scan: " + sRes
                );
            } else {
                scoreDetail.setText("Aucun résultat de test trouvé.");
            }

        } finally {
            if (userCursor != null)   userCursor.close();
            if (resultCursor != null) resultCursor.close();
            db.close();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) dbHelper.close();
    }
}