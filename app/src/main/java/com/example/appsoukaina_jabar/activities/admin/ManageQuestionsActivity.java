package com.example.appsoukaina_jabar.activities.admin;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.PostgresHelper;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ManageQuestionsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private QuestionAdapter adapter;
    private List<Question> questionList = new ArrayList<>();
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_questions);

        recyclerView = findViewById(R.id.questionsRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Initialiser l'adapter avec une liste vide au départ
        adapter = new QuestionAdapter(questionList);
        recyclerView.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.addQuestionFab);
        fab.setOnClickListener(v -> showQuestionDialog(null));

        loadQuestions();
    }

    private void loadQuestions() {
        executorService.execute(() -> {
            List<Question> newList = new ArrayList<>();
            Connection conn = PostgresHelper.getConnection();
            if (conn != null) {
                try (Statement st = conn.createStatement()) {
                    ResultSet rs = st.executeQuery("SELECT id, text, is_extravert FROM questions ORDER BY id DESC");
                    while (rs.next()) {
                        newList.add(new Question(
                                rs.getInt("id"),
                                rs.getString("text"),
                                rs.getInt("is_extravert") == 1
                        ));
                    }
                } catch (Exception e) {
                    Log.e("ManageQuestions", "Error loading", e);
                }
            }

            mainHandler.post(() -> {
                questionList.clear();
                questionList.addAll(newList);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void addQuestion(String text, boolean isExtra) {
        executorService.execute(() -> {
            Connection conn = PostgresHelper.getConnection();
            if (conn == null) {
                showToast("Erreur de connexion");
                return;
            }

            try (PreparedStatement pstmt = conn.prepareStatement("INSERT INTO questions (text, is_extravert) VALUES (?, ?)")) {
                pstmt.setString(1, text);
                pstmt.setInt(2, isExtra ? 1 : 0);
                pstmt.executeUpdate();
                showToast("Question ajoutée !");
                loadQuestions();
            } catch (Exception e) {
                Log.e("ManageQuestions", "Add error", e);
                showToast("Erreur lors de l'ajout");
            }
        });
    }

    private void updateQuestion(int id, String text, boolean isExtra) {
        executorService.execute(() -> {
            Connection conn = PostgresHelper.getConnection();
            if (conn == null) return;

            try (PreparedStatement pstmt = conn.prepareStatement("UPDATE questions SET text=?, is_extravert=? WHERE id=?")) {
                pstmt.setString(1, text);
                pstmt.setInt(2, isExtra ? 1 : 0);
                pstmt.setInt(3, id);
                pstmt.executeUpdate();
                showToast("Question modifiée");
                loadQuestions();
            } catch (Exception e) {
                Log.e("ManageQuestions", "Update error", e);
            }
        });
    }

    private void deleteQuestion(int id) {
        executorService.execute(() -> {
            Connection conn = PostgresHelper.getConnection();
            if (conn == null) return;
            try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM questions WHERE id=?")) {
                pstmt.setInt(1, id);
                pstmt.executeUpdate();
                showToast("Question supprimée");
                loadQuestions();
            } catch (Exception e) {
                Log.e("ManageQuestions", "Delete error", e);
            }
        });
    }

    private void showToast(String message) {
        mainHandler.post(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }

    private void showQuestionDialog(Question question) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_question, null);
        EditText editText = view.findViewById(R.id.editQuestionText);
        RadioButton rbExtra = view.findViewById(R.id.rbExtravert);
        RadioButton rbIntro = view.findViewById(R.id.rbIntrovert);

        if (question != null) {
            editText.setText(question.text);
            if (question.isExtravert) rbExtra.setChecked(true);
            else rbIntro.setChecked(true);
        }

        new AlertDialog.Builder(this)
                .setTitle(question == null ? "Ajouter une Question" : "Modifier la Question")
                .setView(view)
                .setPositiveButton("Enregistrer", (dialog, which) -> {
                    String text = editText.getText().toString().trim();
                    boolean isExtra = rbExtra.isChecked();
                    if (text.isEmpty()) {
                        Toast.makeText(this, "Le texte ne peut pas être vide", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (question == null) addQuestion(text, isExtra);
                    else updateQuestion(question.id, text, isExtra);
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    // Le reste de l'Adapter reste identique mais assurez-vous de bien référencer les méthodes ci-dessus
    private class QuestionAdapter extends RecyclerView.Adapter<QuestionAdapter.ViewHolder> {
        List<Question> list;
        QuestionAdapter(List<Question> list) { this.list = list; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_question, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Question q = list.get(position);
            holder.text.setText(q.text);
            holder.type.setText("Type: " + (q.isExtravert ? "Extraverti" : "Introverti"));
            holder.edit.setOnClickListener(v -> showQuestionDialog(q));
            holder.delete.setOnClickListener(v -> {
                new AlertDialog.Builder(ManageQuestionsActivity.this)
                        .setTitle("Supprimer")
                        .setMessage("Supprimer cette question ?")
                        .setPositiveButton("Oui", (d, w) -> deleteQuestion(q.id))
                        .setNegativeButton("Non", null)
                        .show();
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView text, type;
            ImageButton edit, delete;
            ViewHolder(View v) {
                super(v);
                text = v.findViewById(R.id.questionText);
                type = v.findViewById(R.id.questionType);
                edit = v.findViewById(R.id.editBtn);
                delete = v.findViewById(R.id.deleteBtn);
            }
        }
    }

    private static class Question {
        int id;
        String text;
        boolean isExtravert;
        Question(int id, String text, boolean isExtravert) {
            this.id = id; this.text = text; this.isExtravert = isExtravert;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}