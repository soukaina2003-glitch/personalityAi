package com.example.appsoukaina_jabar.activities.user;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appsoukaina_jabar.R;

public class QuizActivity extends AppCompatActivity {

    TextView question, questionCounter;
    RadioGroup radioGroup;
    RadioButton option1, option2;
    Button nextBtn;
    ImageView questionImage;

    int index = 0;
    int score = 0;

    String[] questions = {
            "Préférez-vous réfléchir seul avant de prendre une décision ?",
            "Vous sentez-vous plein d'énergie après avoir socialisé ?",
            "Aimez-vous être au centre de l'attention ?",
            "Préférez-vous les conversations profondes en tête-à-tête ?",
            "Engagez-vous facilement la conversation avec des inconnus ?",
            "Avez-vous besoin de calme pour vous ressourcer ?",
            "Prenez-vous souvent l'initiative dans un groupe ?",
            "Préférez-vous observer avant de participer ?",
            "Vous considérez-vous comme une personne très enthousiaste ?",
            "Le silence vous semble-t-il confortable ?"
    };

    int[] images = {
            R.drawable.ic_quiz_q1, R.drawable.ic_quiz_party, R.drawable.ic_quiz_social,
            R.drawable.ic_quiz_q1, R.drawable.ic_quiz_party, R.drawable.ic_quiz_social,
            R.drawable.ic_quiz_q1, R.drawable.ic_quiz_party, R.drawable.ic_quiz_social,
            R.drawable.ic_quiz_q1
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        question = findViewById(R.id.question);
        questionCounter = findViewById(R.id.quizTitle);
        radioGroup = findViewById(R.id.radioGroup);
        option1 = findViewById(R.id.option1);
        option2 = findViewById(R.id.option2);
        nextBtn = findViewById(R.id.nextBtn);
        questionImage = findViewById(R.id.questionImage);

        loadQuestion();

        nextBtn.setOnClickListener(v -> {
            int selectedId = radioGroup.getCheckedRadioButtonId();

            if (selectedId == -1) {
                Toast.makeText(this, "Veuillez choisir une réponse", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean isYes = (selectedId == R.id.option1);
            if (index == 1 || index == 2 || index == 4 || index == 6 || index == 8) {
                if (isYes) score++;
            } else {
                if (!isYes) score++;
            }

            index++;
            if (index < questions.length) {
                loadQuestion();
                radioGroup.clearCheck();
            } else {
                showScoreScreen();
            }
        });
    }

    private void loadQuestion() {
        questionCounter.setText("Question " + (index + 1) + " / " + questions.length);
        question.setText(questions[index]);
        
        try {
            questionImage.setImageResource(images[index]);
        } catch (Exception e) {
            questionImage.setImageResource(R.drawable.ic_personality);
        }
        
        option1.setText("Oui, absolument");
        option2.setText("Non, pas vraiment");
    }

    private void showScoreScreen() {
        questionCounter.setText("Quiz Terminé !");
        try {
            questionImage.setImageResource(R.drawable.ic_quiz_party);
        } catch (Exception e) {
            questionImage.setImageResource(R.drawable.ic_personality);
        }

        String personalityType;
        if (score >= 7) personalityType = "Extraverti";
        else if (score >= 4) personalityType = "Ambiverti";
        else personalityType = "Introverti";

        question.setText("Votre score : " + score + "/10\nType : " + personalityType);
        
        radioGroup.setVisibility(View.GONE);
        nextBtn.setText("DÉCOUVRIR MON ANALYSE FACIALE");
        
        nextBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, FaceScanActivity.class);
            intent.putExtra("quiz_score", score);
            intent.putExtra("quiz_result", personalityType);
            startActivity(intent);
            finish();
        });
    }
}
