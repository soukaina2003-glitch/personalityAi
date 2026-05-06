package com.example.appsoukaina_jabar.activities.user;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.activities.auth.LoginActivity;

public class ResultActivity extends AppCompatActivity {

    private TextView resultText, scanResultText;
    private Button backToHome, chatWithAIBtn, adminLoginBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        resultText = findViewById(R.id.resultText);
        scanResultText = findViewById(R.id.scanResultText);
        backToHome = findViewById(R.id.backToHome);
        chatWithAIBtn = findViewById(R.id.chatWithAIBtn);
        adminLoginBtn = findViewById(R.id.adminLoginBtn);

        String quizResult = getIntent().getStringExtra("result");
        String scanResult = getIntent().getStringExtra("scan");
        int score = getIntent().getIntExtra("quiz_score", 0);

        if (quizResult != null) {
            resultText.setText("Profil : " + quizResult + " (" + score + "/10)");
        }
        
        if (scanResult != null) {
            scanResultText.setText("Analyse Faciale : " + scanResult);
        }

        // Bouton pour aller à l'IA
        chatWithAIBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatAIActivity.class);
            startActivity(intent);
        });

        // Bouton pour se reconnecter en Admin
        adminLoginBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        backToHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }
}
