package com.example.appsoukaina_jabar.activities.user;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.PostgresHelper;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class QuizActivity extends AppCompatActivity {

    private TextView question, questionCounter;
    private RadioGroup radioGroup;
    private RadioButton option1, option2;
    private Button nextBtn;
    private ImageView questionImage;

    private int index = 0;
    private int score = 0;
    private List<Question> questionList = new ArrayList<>();
    
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static class Question {
        String text;
        boolean isExtravert;

        Question(String text, boolean isExtravert) {
            this.text = text;
            this.isExtravert = isExtravert;
        }
    }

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

        // Désactiver le bouton pendant le chargement
        nextBtn.setEnabled(false);
        question.setText("Chargement des questions...");

        loadQuestionsFromDb();

        nextBtn.setOnClickListener(v -> {
            int selectedId = radioGroup.getCheckedRadioButtonId();

            if (selectedId == -1) {
                Toast.makeText(this, "Veuillez choisir une réponse", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean isYes = (selectedId == R.id.option1);
            Question currentQ = questionList.get(index);
            
            if (currentQ.isExtravert) {
                if (isYes) score++;
            } else {
                if (!isYes) score++;
            }

            index++;
            if (index < questionList.size()) {
                loadQuestion();
                radioGroup.clearCheck();
            } else {
                showScoreScreen();
            }
        });
    }

    private void loadQuestionsFromDb() {
        executorService.execute(() -> {
            List<Question> newList = new ArrayList<>();
            Connection conn = PostgresHelper.getConnection();
            if (conn != null) {
                try (Statement st = conn.createStatement()) {
                    ResultSet rs = st.executeQuery("SELECT text, is_extravert FROM questions ORDER BY id ASC");
                    while (rs.next()) {
                        newList.add(new Question(
                                rs.getString("text"),
                                rs.getInt("is_extravert") == 1
                        ));
                    }
                } catch (Exception e) {
                    Log.e("QuizActivity", "Error loading questions", e);
                }
            }

            mainHandler.post(() -> {
                if (newList.isEmpty()) {
                    Toast.makeText(this, "Aucune question trouvée dans la base de données", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    questionList.clear();
                    questionList.addAll(newList);
                    nextBtn.setEnabled(true);
                    loadQuestion();
                }
            });
        });
    }

    private void loadQuestion() {
        if (index < questionList.size()) {
            questionCounter.setText("Question " + (index + 1) + " / " + questionList.size());
            question.setText(questionList.get(index).text);
            questionImage.setImageResource(R.drawable.ic_personality);
            option1.setText("Oui, absolument");
            option2.setText("Non, pas vraiment");
        }
    }

    private void showScoreScreen() {
        questionCounter.setText("Quiz Terminé !");
        questionImage.setImageResource(R.drawable.ic_quiz_party);

        String personalityType;
        float ratio = (float) score / questionList.size();
        
        if (ratio >= 0.75f) personalityType = "Extraverti";
        else if (ratio <= 0.35f) personalityType = "Introverti";
        else personalityType = "Ambiverti";

        question.setText("Votre score d'extraversion : " + score + "/" + questionList.size() + "\nType : " + personalityType);
        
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
