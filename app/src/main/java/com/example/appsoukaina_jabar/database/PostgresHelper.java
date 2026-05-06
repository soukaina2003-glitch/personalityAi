package com.example.appsoukaina_jabar.database;

import android.util.Log;
import com.example.appsoukaina_jabar.utils.PasswordUtils;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class PostgresHelper {
    private static final String HOST = "10.0.2.2";
    private static final String PORT = "5432";
    private static final String DB_NAME = "personality_db";
    private static final String USER = "postgres";
    private static final String PASS = "soukainajabar";
    private static final String URL = "jdbc:postgresql://" + HOST + ":" + PORT + "/" + DB_NAME;

    private static Connection connection = null;

    /**
     * Obtient la connexion à la base de données.
     * NE JAMAIS APPELER SUR LE THREAD PRINCIPAL (UI THREAD).
     */
    public static synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                Class.forName("org.postgresql.Driver");
                // Augmentation du timeout pour laisser le temps à la connexion de s'établir
                DriverManager.setLoginTimeout(10);
                connection = DriverManager.getConnection(URL, USER, PASS);
                Log.d("PostgresHelper", "Connexion PostgreSQL réussie");
            }
        } catch (Exception e) {
            Log.e("PostgresHelper", "Erreur connexion : " + e.getMessage());
            connection = null;
        }
        return connection;
    }

    /**
     * Initialise la structure de la base de données.
     */
    public static void setupDatabase() {
        Connection conn = getConnection();
        if (conn == null) {
            Log.e("PostgresHelper", "Setup annulé : impossible de se connecter au serveur");
            return;
        }

        try (Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id SERIAL PRIMARY KEY," +
                    "name TEXT," +
                    "email TEXT UNIQUE," +
                    "password TEXT," +
                    "role TEXT," +
                    "latitude DOUBLE PRECISION DEFAULT 0," +
                    "longitude DOUBLE PRECISION DEFAULT 0," +
                    "registration_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            st.execute("CREATE TABLE IF NOT EXISTS questions (" +
                    "id SERIAL PRIMARY KEY," +
                    "text TEXT," +
                    "is_extravert INTEGER)");

            st.execute("CREATE TABLE IF NOT EXISTS results (" +
                    "id SERIAL PRIMARY KEY," +
                    "user_id INTEGER REFERENCES users(id)," +
                    "quiz_score INTEGER," +
                    "personality_type TEXT," +
                    "scan_result TEXT," +
                    "final_summary TEXT," +
                    "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            st.execute("CREATE TABLE IF NOT EXISTS vector_store (" +
                    "id SERIAL PRIMARY KEY," +
                    "user_id INTEGER REFERENCES users(id)," +
                    "content TEXT," +
                    "category TEXT," +
                    "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            // Admin par défaut
            try (ResultSet rs = st.executeQuery("SELECT count(*) FROM users WHERE email='admin@gmail.com'")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    insertDefaultAdmin(conn);
                }
            }

            // Questions par défaut
            try (ResultSet rs = st.executeQuery("SELECT count(*) FROM questions")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    insertDefaultQuestions(conn);
                }
            }

            Log.d("PostgresHelper", "Base de données initialisée avec succès");
        } catch (SQLException e) {
            Log.e("PostgresHelper", "Erreur lors du setup de la DB : " + e.getMessage());
        }
    }

    private static void insertDefaultAdmin(Connection conn) throws SQLException {
        String hashedPassword = PasswordUtils.hash("admin123");
        if (hashedPassword == null) return;

        String sql = "INSERT INTO users (name, email, password, role, latitude, longitude) " +
                "VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT (email) DO NOTHING";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "Admin");
            pstmt.setString(2, "admin@gmail.com");
            pstmt.setString(3, hashedPassword);
            pstmt.setString(4, "admin");
            pstmt.setDouble(5, 0.0);
            pstmt.setDouble(6, 0.0);
            pstmt.executeUpdate();
        }
    }

    private static void insertDefaultQuestions(Connection conn) throws SQLException {
        String[] qTexts = {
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
        int[] isExt = {0, 1, 1, 0, 1, 0, 1, 0, 1, 0};
        String sql = "INSERT INTO questions (text, is_extravert) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < qTexts.length; i++) {
                pstmt.setString(1, qTexts[i]);
                pstmt.setInt(2, isExt[i]);
                pstmt.executeUpdate();
            }
        }
    }
}
