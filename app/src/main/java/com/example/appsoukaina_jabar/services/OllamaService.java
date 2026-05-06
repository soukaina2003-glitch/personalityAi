package com.example.appsoukaina_jabar.services;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class OllamaService {

    public static String generate(String prompt) {
        try {
            // Utilisation de 10.0.2.2 pour l'émulateur Android (pointe vers le localhost du PC)
            URL url = new URL("http://10.0.2.2:11434/api/generate");

            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");

            // Utilisation du modèle disponible sur votre PC : tinyllama:1.1b
            String jsonInput = "{ \"model\": \"tinyllama:1.1b\", \"prompt\": \"" + prompt + "\", \"stream\": false }";

            OutputStream os = conn.getOutputStream();
            os.write(jsonInput.getBytes());
            os.flush();

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream())
            );

            String output;
            StringBuilder response = new StringBuilder();

            while ((output = br.readLine()) != null) {
                response.append(output);
            }

            conn.disconnect();
            return response.toString();

        } catch (Exception e) {
            e.printStackTrace();
            return "Erreur Ollama : " + e.getMessage();
        }
    }
}
