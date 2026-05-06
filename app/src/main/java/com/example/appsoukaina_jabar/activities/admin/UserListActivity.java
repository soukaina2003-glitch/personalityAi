package com.example.appsoukaina_jabar.activities.admin;

import android.os.Bundle;
import android.util.Log;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.PostgresHelper;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserListActivity extends AppCompatActivity {

    private RecyclerView usersRecyclerView;
    private UserAdapter adapter;
    private List<UserAdapter.UserModel> userList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_list);

        usersRecyclerView = findViewById(R.id.usersRecyclerView);
        usersRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        ImageButton backBtn = findViewById(R.id.backBtn);
        backBtn.setOnClickListener(v -> finish());

        userList = new ArrayList<>();
        loadUsersFromDb();

        adapter = new UserAdapter(userList, this);
        usersRecyclerView.setAdapter(adapter);
    }

    private void loadUsersFromDb() {
        Connection conn = PostgresHelper.getConnection();
        if (conn == null) return;

        try (Statement st = conn.createStatement()) {
            ResultSet rs = st.executeQuery("SELECT id, name, email, latitude, longitude FROM users WHERE role='user' ORDER BY id DESC");

            while (rs.next()) {
                userList.add(new UserAdapter.UserModel(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getDouble("latitude"),
                        rs.getDouble("longitude")
                ));
            }
            rs.close();
        } catch (Exception e) {
            Log.e("UserListActivity", "Error loading users", e);
        }
    }
}
