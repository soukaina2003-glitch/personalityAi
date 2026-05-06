package com.example.appsoukaina_jabar.services;

public class QuizEngine {

    public static String calculateResult(int score) {

        if (score < 5)
            return "Introvert";
        else
            return "Extrovert";
    }
}