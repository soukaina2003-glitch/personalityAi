package com.example.appsoukaina_jabar.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.appsoukaina_jabar.utils.PasswordUtils;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "personality_v3.db";
    private static final int DB_VERSION = 5;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT," +
                "email TEXT UNIQUE," +
                "password TEXT," +
                "role TEXT," +
                "latitude REAL," +
                "longitude REAL," +
                "registration_date DATETIME DEFAULT CURRENT_TIMESTAMP)");

        db.execSQL("CREATE TABLE results (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER," +
                "quiz_score INTEGER," +
                "personality_type TEXT," +
                "scan_result TEXT," +
                "final_summary TEXT," +
                "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(user_id) REFERENCES users(id))");

        db.execSQL("CREATE TABLE vector_store (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER," +
                "content TEXT," +
                "category TEXT," +
                "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP)");

        insertDefaultAdmin(db);
    }

    /**
     * Migration propre : on ne détruit pas les données existantes.
     * On ajoute uniquement ce qui manque selon la version.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE users ADD COLUMN latitude REAL DEFAULT 0");
            db.execSQL("ALTER TABLE users ADD COLUMN longitude REAL DEFAULT 0");
        }
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE IF NOT EXISTS vector_store (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER," +
                    "content TEXT," +
                    "category TEXT," +
                    "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP)");
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE users ADD COLUMN registration_date DATETIME DEFAULT CURRENT_TIMESTAMP");
        }

        insertDefaultAdmin(db); // ← add this
    }

    /**
     * Insère l'admin par défaut avec le mot de passe hashé.
     * Utilise INSERT OR IGNORE pour ne pas dupliquer si déjà présent.
     */
    private void insertDefaultAdmin(SQLiteDatabase db) {
        String hashedPassword = PasswordUtils.hash("admin123");
        if (hashedPassword == null) return;

        ContentValues admin = new ContentValues();
        admin.put("name", "Admin");
        admin.put("email", "admin@gmail.com");
        admin.put("password", hashedPassword);
        admin.put("role", "admin");
        admin.put("latitude", 0.0);
        admin.put("longitude", 0.0);

        // INSERT OR IGNORE évite l'erreur si l'admin existe déjà (email UNIQUE)
        db.insertWithOnConflict("users", null, admin, SQLiteDatabase.CONFLICT_IGNORE);
    }
}