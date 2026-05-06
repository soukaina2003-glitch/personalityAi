package com.example.appsoukaina_jabar.activities.user;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.activities.auth.LoginActivity;

public class HomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        LinearLayout startQuiz = findViewById(R.id.startQuiz);
        LinearLayout chatWithAI = findViewById(R.id.chatWithAI);
        Button logoutBtn = findViewById(R.id.logoutBtn);

        if (startQuiz != null) {
            startQuiz.setOnClickListener(v -> {
                startActivity(new Intent(this, QuizActivity.class));
            });
        }

        if (chatWithAI != null) {
            chatWithAI.setOnClickListener(v -> {
                startActivity(new Intent(this, ChatAIActivity.class));
            });
        }

        if (logoutBtn != null) {
            logoutBtn.setOnClickListener(v -> {
                getSharedPreferences("UserPrefs", MODE_PRIVATE).edit().clear().apply();
                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }
    }
}