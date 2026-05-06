package com.example.appsoukaina_jabar.activities.user;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.DatabaseHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ChatAIActivity extends AppCompatActivity {

    private TextView chatHistory;
    private EditText messageInput;
    private Button backHomeBtn;
    private ImageButton sendBtn, backBtn;
    private OkHttpClient client = new OkHttpClient();
    private DatabaseHelper dbHelper;

    private static final String OLLAMA_URL = "http://10.0.2.2:11434/api/chat";
    private static final String MODEL_NAME = "tinyllama:1.1b";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_ai);

        chatHistory = findViewById(R.id.chatHistory);
        messageInput = findViewById(R.id.messageInput);
        sendBtn = findViewById(R.id.sendBtn);
        backBtn = findViewById(R.id.backBtn);
        backHomeBtn = findViewById(R.id.backHomeBtn);
        dbHelper = new DatabaseHelper(this);

        sendBtn.setOnClickListener(v -> {
            String message = messageInput.getText().toString().trim();
            if (!message.isEmpty()) {
                appendChat("Vous: " + message);
                messageInput.setText("");
                sendMessageToOllama(message);
            }
        });

        // Bouton pour revenir à l'étape précédente (Résultats)
        backBtn.setOnClickListener(v -> finish());

        backHomeBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void appendChat(String text) {
        runOnUiThread(() -> chatHistory.append(text + "\n\n"));
    }

    private String getUserContext() {
        StringBuilder context = new StringBuilder();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT content FROM vector_store ORDER BY id DESC LIMIT 5", null);
        if (cursor.moveToFirst()) {
            do {
                context.append(cursor.getString(0)).append(". ");
            } while (cursor.moveToNext());
        }
        cursor.close();
        return context.toString();
    }

    private void sendMessageToOllama(String userMessage) {
        try {
            String context = getUserContext();
            JSONObject jsonRequest = new JSONObject();
            jsonRequest.put("model", MODEL_NAME);
            JSONArray messages = new JSONArray();
            
            JSONObject systemMsg = new JSONObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", "Tu es un expert en psychologie. Voici le contexte de l'utilisateur basé sur ses tests : " + context);
            messages.put(systemMsg);

            JSONObject msg = new JSONObject();
            msg.put("role", "user");
            msg.put("content", userMessage);
            messages.put(msg);
            
            jsonRequest.put("messages", messages);
            jsonRequest.put("stream", false);

            RequestBody body = RequestBody.create(jsonRequest.toString(), MediaType.get("application/json; charset=utf-8"));
            Request request = new Request.Builder().url(OLLAMA_URL).post(body).build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> Toast.makeText(ChatAIActivity.this, "Ollama non détecté localement", Toast.LENGTH_SHORT).show());
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        try {
                            String responseBody = response.body().string();
                            JSONObject jsonResponse = new JSONObject(responseBody);
                            String aiResponse = jsonResponse.getJSONObject("message").getString("content");
                            appendChat("Ollama: " + aiResponse);
                        } catch (Exception e) { e.printStackTrace(); }
                    }
                }
            });
        } catch (Exception e) { e.printStackTrace(); }
    }
}
