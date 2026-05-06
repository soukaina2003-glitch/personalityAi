package com.example.appsoukaina_jabar.activities.user;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.DatabaseHelper;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FaceScanActivity extends AppCompatActivity {

    private PreviewView viewFinder;
    private TextView statusText;
    private ProgressBar progressBar;
    private ExecutorService cameraExecutor;
    private FaceDetector detector;
    private DatabaseHelper dbHelper;
    private boolean isAnalysisDone = false;
    private boolean isAnalyzing = false; // Verrou pour éviter les déclenchements multiples
    
    private int quizScore;
    private String quizResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face);

        viewFinder = findViewById(R.id.viewFinder);
        statusText = findViewById(R.id.statusText);
        progressBar = findViewById(R.id.progressBar);
        
        dbHelper = new DatabaseHelper(this);
        quizScore = getIntent().getIntExtra("quiz_score", 0);
        quizResult = getIntent().getStringExtra("quiz_result");

        cameraExecutor = Executors.newSingleThreadExecutor();

        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build();
        detector = FaceDetection.getClient(options);

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 10);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, this::processImage);

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview, imageAnalysis);
            } catch (Exception e) {
                Log.e("FaceScan", "Erreur caméra", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void processImage(ImageProxy imageProxy) {
        if (isAnalysisDone || isAnalyzing) {
            imageProxy.close();
            return;
        }

        @SuppressWarnings("UnsafeOptInUsageError")
        android.media.Image mediaImage = imageProxy.getImage();
        if (mediaImage != null) {
            InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());
            detector.process(image)
                    .addOnSuccessListener(faces -> {
                        if (!faces.isEmpty()) {
                            analyzeFace(faces.get(0));
                        } else {
                            runOnUiThread(() -> {
                                statusText.setText("Placez votre visage dans le cadre...");
                                progressBar.setVisibility(View.INVISIBLE);
                            });
                        }
                    })
                    .addOnCompleteListener(task -> imageProxy.close());
        }
    }

    private void analyzeFace(Face face) {
        if (isAnalysisDone || isAnalyzing) return;
        isAnalyzing = true; // On bloque les futures analyses le temps de celle-ci
        
        float smileProb = face.getSmilingProbability() != null ? face.getSmilingProbability() : 0f;
        
        runOnUiThread(() -> {
            statusText.setText("Visage détecté ! Analyse en cours...");
            progressBar.setVisibility(View.VISIBLE);
            
            // Simulation de l'analyse pendant 2 secondes
            new Handler().postDelayed(() -> {
                String scanRes = (smileProb > 0.4f) ? "Souriant & Ouvert" : "Calme & Réfléchi";
                completeAnalysis(scanRes);
            }, 2000);
        });
    }

    private void completeAnalysis(String scanRes) {
        isAnalysisDone = true;
        runOnUiThread(() -> {
            statusText.setText("Analyse terminée !");
            new Handler().postDelayed(() -> saveAndFinish(scanRes), 1000);
        });
    }

    private void saveAndFinish(String scanResult) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int userId = prefs.getInt("userId", -1);

        if (userId != -1) {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("user_id", userId);
            cv.put("quiz_score", quizScore);
            cv.put("personality_type", quizResult);
            cv.put("scan_result", scanResult);
            cv.put("final_summary", "Profil " + quizResult + " (" + scanResult + ")");
            db.insert("results", null, cv);
        }

        Intent i = new Intent(this, ResultActivity.class);
        i.putExtra("result", quizResult);
        i.putExtra("scan", scanResult);
        i.putExtra("quiz_score", quizScore);
        startActivity(i);
        finish();
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        detector.close();
    }
}
