package com.example.appsoukaina_jabar.activities.admin;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appsoukaina_jabar.R;

import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private List<UserModel> userList;
    private Context context;

    public UserAdapter(List<UserModel> userList, Context context) {
        this.userList = userList;
        this.context = context;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        UserModel user = userList.get(position);
        holder.userName.setText(user.name);
        holder.userEmail.setText(user.email);
        holder.userLocation.setText("Lat: " + user.latitude + ", Lon: " + user.longitude);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, MapActivity.class);
            intent.putExtra("userId", user.id);
            context.startActivity(intent);
        });

        holder.mapBtn.setOnClickListener(v -> {
            Intent intent = new Intent(context, MapActivity.class);
            intent.putExtra("userId", user.id);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    public static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView userName, userEmail, userLocation;
        ImageButton mapBtn;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            userName = itemView.findViewById(R.id.userName);
            userEmail = itemView.findViewById(R.id.userEmail);
            userLocation = itemView.findViewById(R.id.userLocation);
            mapBtn = itemView.findViewById(R.id.mapBtn);
        }
    }

    public static class UserModel {
        public int id;
        public String name, email;
        public double latitude, longitude;

        public UserModel(int id, String name, String email, double latitude, double longitude) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }
}
