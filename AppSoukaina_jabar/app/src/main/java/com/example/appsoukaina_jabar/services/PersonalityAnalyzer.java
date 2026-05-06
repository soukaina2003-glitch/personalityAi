package com.example.appsoukaina_jabar.services;

public class PersonalityAnalyzer {

    public static String analyze(String quizResult, String faceData) {

        String prompt = "Analyse personality based on:\n" +
                "Quiz: " + quizResult + "\n" +
                "Face: " + faceData;

        return OllamaService.generate(prompt);
    }
}