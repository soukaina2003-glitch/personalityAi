package com.example.appsoukaina_jabar.activities.user;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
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
import com.example.appsoukaina_jabar.database.PostgresHelper;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FaceScanActivity extends AppCompatActivity {

    private PreviewView viewFinder;
    private TextView statusText;
    private ProgressBar progressBar;
    private View scanLine;
    private ExecutorService cameraExecutor;
    private ExecutorService dbExecutor; // Pour les opérations DB
    private FaceDetector detector;
    private boolean isAnalysisDone = false;
    private boolean isAnalyzing = false;

    private int quizScore;
    private String quizResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face);

        viewFinder = findViewById(R.id.viewFinder);
        statusText = findViewById(R.id.statusText);
        progressBar = findViewById(R.id.progressBar);
        scanLine = findViewById(R.id.scanLine);

        quizScore = getIntent().getIntExtra("quiz_score", 0);
        quizResult = getIntent().getStringExtra("quiz_result");

        cameraExecutor = Executors.newSingleThreadExecutor();
        dbExecutor = Executors.newSingleThreadExecutor();

        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST) // Plus rapide pour l'aperçu
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build();
        detector = FaceDetection.getClient(options);

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 10);
        }

        startScanAnimation();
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
                Log.e("FaceScan", "Erreur initialisation caméra", e);
                Toast.makeText(this, "Erreur caméra", Toast.LENGTH_SHORT).show();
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
                                if (!isAnalyzing) {
                                    statusText.setText("Positionnez votre visage...");
                                    progressBar.setVisibility(View.INVISIBLE);
                                }
                            });
                        }
                    })
                    .addOnCompleteListener(task -> imageProxy.close());
        } else {
            imageProxy.close();
        }
    }

    private void analyzeFace(Face face) {
        if (isAnalysisDone || isAnalyzing) return;
        isAnalyzing = true;

        float smileProb = face.getSmilingProbability() != null ? face.getSmilingProbability() : 0f;

        runOnUiThread(() -> {
            statusText.setText("Visage détecté ! Analyse...");
            progressBar.setVisibility(View.VISIBLE);

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                String scanRes = (smileProb > 0.4f) ? "Souriant & Ouvert" : "Calme & Réfléchi";
                completeAnalysis(scanRes);
            }, 2500);
        });
    }

    private void completeAnalysis(String scanRes) {
        isAnalysisDone = true;
        runOnUiThread(() -> {
            statusText.setText("Analyse terminée !");
            new Handler(Looper.getMainLooper()).postDelayed(() -> saveAndFinish(scanRes), 1000);
        });
    }

    private void saveAndFinish(String scanResult) {
        dbExecutor.execute(() -> {
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            int userId = prefs.getInt("userId", -1);

            if (userId != -1) {
                Connection conn = PostgresHelper.getConnection();
                if (conn != null) {
                    try (PreparedStatement pstmt = conn.prepareStatement(
                            "INSERT INTO results (user_id, quiz_score, personality_type, scan_result, final_summary) VALUES (?, ?, ?, ?, ?)")) {
                        pstmt.setInt(1, userId);
                        pstmt.setInt(2, quizScore);
                        pstmt.setString(3, quizResult);
                        pstmt.setString(4, scanResult);
                        pstmt.setString(5, "Profil " + quizResult + " (" + scanResult + ")");
                        pstmt.executeUpdate();
                    } catch (Exception e) {
                        Log.e("FaceScan", "SQL Error", e);
                    }
                }
            }

            runOnUiThread(() -> {
                Intent i = new Intent(FaceScanActivity.this, ResultActivity.class);
                i.putExtra("result", quizResult);
                i.putExtra("scan", scanResult);
                i.putExtra("quiz_score", quizScore);
                startActivity(i);
                finish();
            });
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 10 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            Toast.makeText(this, "Permission caméra requise", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void startScanAnimation() {
        float distance = 300 * getResources().getDisplayMetrics().density;
        ObjectAnimator animator = ObjectAnimator.ofFloat(scanLine, "translationY", 0f, distance);
        animator.setDuration(2000);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.start();
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        dbExecutor.shutdown();
        detector.close();
    }
}