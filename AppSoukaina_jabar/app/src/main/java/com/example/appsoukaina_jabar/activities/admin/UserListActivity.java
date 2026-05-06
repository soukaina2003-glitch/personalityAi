package com.example.appsoukaina_jabar.activities.admin;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appsoukaina_jabar.R;
import com.example.appsoukaina_jabar.database.DatabaseHelper;

import java.util.ArrayList;
import java.util.List;

public class UserListActivity extends AppCompatActivity {

    private RecyclerView usersRecyclerView;
    private UserAdapter adapter;
    private List<UserAdapter.UserModel> userList;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_list);

        dbHelper = new DatabaseHelper(this);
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
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, name, email, latitude, longitude FROM users WHERE role='user' ORDER BY id DESC", null);

        if (cursor.moveToFirst()) {
            do {
                userList.add(new UserAdapter.UserModel(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getDouble(3),
                        cursor.getDouble(4)
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
    }
}
