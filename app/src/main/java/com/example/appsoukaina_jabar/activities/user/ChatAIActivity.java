package com.example.appsoukaina_jabar.activities.user;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appsoukaina_jabar.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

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
    private ProgressBar loadingBar;
    private ScrollView chatScrollView;
    
    private OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(120, TimeUnit.SECONDS) // 2 minutes suffisent si tout est bien réglé
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build();
            
    private static final String OLLAMA_URL = "http://10.0.2.2:11434/api/chat";
    private static final String MODEL_NAME = "tinyllama:1.1b";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_ai);

        chatHistory = findViewById(R.id.chatHistory);
        messageInput = findViewById(R.id.messageInput);
        loadingBar = findViewById(R.id.loadingBar);
        chatScrollView = findViewById(R.id.chatScrollView);
        
        ImageButton sendBtn = findViewById(R.id.sendBtn);
        ImageButton backBtn = findViewById(R.id.backBtn);
        Button backHomeBtn = findViewById(R.id.backHomeBtn);

        sendBtn.setOnClickListener(v -> {
            String message = messageInput.getText().toString().trim();
            if (!message.isEmpty()) {
                appendChat("Vous: " + message);
                messageInput.setText("");
                sendMessageToOllama(message);
            }
        });

        backBtn.setOnClickListener(v -> finish());
        backHomeBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });
    }

    private void appendChat(String text) {
        runOnUiThread(() -> {
            chatHistory.append(text + "\n\n");
            chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
        });
    }

    private void sendMessageToOllama(String userMessage) {
        runOnUiThread(() -> loadingBar.setVisibility(View.VISIBLE));
        try {
            JSONObject jsonRequest = new JSONObject();
            jsonRequest.put("model", MODEL_NAME);
            jsonRequest.put("stream", false);

            JSONObject options = new JSONObject();
            options.put("num_predict", 200);
            options.put("temperature", 0.7);
            jsonRequest.put("options", options);

            JSONArray messages = new JSONArray();
            // Suppression de toute restriction de contexte : l'IA répond à TOUT.
            messages.put(new JSONObject().put("role", "user").put("content", userMessage));
            jsonRequest.put("messages", messages);

            RequestBody body = RequestBody.create(jsonRequest.toString(), MediaType.get("application/json; charset=utf-8"));
            Request request = new Request.Builder().url(OLLAMA_URL).post(body).build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() -> {
                        loadingBar.setVisibility(View.GONE);
                        appendChat("Système: Erreur de connexion (" + e.getMessage() + "). Vérifiez qu'Ollama est lancé en mode 0.0.0.0 sur votre PC.");
                    });
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    runOnUiThread(() -> loadingBar.setVisibility(View.GONE));
                    if (response.isSuccessful()) {
                        try {
                            String responseBody = response.body().string();
                            JSONObject jsonResponse = new JSONObject(responseBody);
                            String aiResponse = jsonResponse.getJSONObject("message").getString("content");
                            appendChat("Ollama: " + aiResponse.trim());
                        } catch (Exception e) { 
                            appendChat("Erreur: Impossible de lire la réponse.");
                        }
                    } else {
                        appendChat("Erreur Ollama (Code " + response.code() + "). Le modèle est peut-être en train de charger.");
                    }
                }
            });
        } catch (Exception e) { 
            runOnUiThread(() -> loadingBar.setVisibility(View.GONE));
        }
    }
}
