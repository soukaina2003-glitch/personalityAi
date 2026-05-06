package com.example.appsoukaina_jabar.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class VectorDBHelper extends SQLiteOpenHelper {

    public VectorDBHelper(Context context) {
        super(context, "vector.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE embeddings (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "text TEXT," +
                "vector TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS embeddings");
        onCreate(db);
    }

    public void insertEmbedding(String text, String vector) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("text", text);
        cv.put("vector", vector);
        db.insert("embeddings", null, cv);
    }

    public List<EmbeddingModel> getAllEmbeddings() {
        List<EmbeddingModel> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM embeddings", null);

        if (cursor.moveToFirst()) {
            do {
                list.add(new EmbeddingModel(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2)
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public String findMostSimilar(float[] queryVector) {
        List<EmbeddingModel> all = getAllEmbeddings();
        String bestMatch = "Désolé, je n'ai pas trouvé d'information pertinente.";
        double maxSimilarity = -1.0;

        for (EmbeddingModel model : all) {
            float[] storedVector = stringToVector(model.vector);
            if (storedVector.length != queryVector.length) continue;

            double similarity = cosineSimilarity(queryVector, storedVector);
            if (similarity > maxSimilarity) {
                maxSimilarity = similarity;
                bestMatch = model.text;
            }
        }
        return (maxSimilarity > 0.5) ? bestMatch : "Je ne suis pas sûr de comprendre par rapport à vos données.";
    }

    private double cosineSimilarity(float[] vectorA, float[] vectorB) {
        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < vectorA.length; i++) {
            dotProduct += vectorA[i] * vectorB[i];
            normA += Math.pow(vectorA[i], 2);
            normB += Math.pow(vectorB[i], 2);
        }
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private float[] stringToVector(String vectorStr) {
        String[] parts = vectorStr.split(",");
        float[] vector = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vector[i] = Float.parseFloat(parts[i]);
        }
        return vector;
    }

    public static class EmbeddingModel {
        public int id;
        public String text;
        public String vector;

        public EmbeddingModel(int id, String text, String vector) {
            this.id = id;
            this.text = text;
            this.vector = vector;
        }
    }
}
