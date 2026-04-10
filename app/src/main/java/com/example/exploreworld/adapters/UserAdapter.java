package com.example.exploreworld.adapters;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.example.exploreworld.R;
import com.example.exploreworld.domain.UserModel;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {
    private ArrayList<UserModel> users;
    private Context context;

    public UserAdapter(ArrayList<UserModel> users) {
        this.users = users;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.viewholder_user_admin, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UserModel user = users.get(position);

        holder.name.setText(user.getName());
        holder.email.setText(user.getEmail());

        if (user.getName() != null && !user.getName().isEmpty()) {
            holder.letter.setText(String.valueOf(user.getName().charAt(0)).toUpperCase());
        }

        FirebaseDatabase.getInstance().getReference("Bookings")
                .orderByChild("userId").equalTo(user.getUid())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        HashSet<String> uniqueConfirmedPackages = new HashSet<>();

                        for (DataSnapshot ds : snapshot.getChildren()) {
                            String status = ds.child("status").getValue(String.class);
                            String pKey = ds.child("packageKey").getValue(String.class);


                            if ("Confirmed".equalsIgnoreCase(status) && pKey != null) {
                                uniqueConfirmedPackages.add(pKey);
                            }
                        }

                        int finalCount = uniqueConfirmedPackages.size();
                        user.setTotalTrips(finalCount);


                        if (finalCount >= 5) {
                            holder.tag.setVisibility(View.VISIBLE);
                            holder.tag.setText("VIP Traveler");
                        } else {
                            holder.tag.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });

        if ("blocked".equalsIgnoreCase(user.getStatus())) {
            holder.name.setTextColor(android.graphics.Color.RED);
        } else {
            holder.name.setTextColor(android.graphics.Color.BLACK);
        }

        holder.itemView.setOnClickListener(v -> showUserDetails(user));

        holder.callBtn.setOnClickListener(v -> {
            String phone = user.getPhone();
            if (phone != null && !phone.isEmpty() && !phone.equals("Not Provided")) {
                Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone));
                context.startActivity(intent);
            } else {
                Toast.makeText(context, "Phone number not available", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showUserDetails(UserModel user) {
        String email = (user.getEmail() != null) ? user.getEmail() : "No Email";
        String phone = (user.getPhone() != null && !user.getPhone().trim().isEmpty())
                ? user.getPhone() : "Not Provided";
        String date = (user.getJoiningDate() != null) ? user.getJoiningDate() : "New Member";
        int trips = user.getTotalTrips();

        boolean isCurrentlyBlocked = "blocked".equalsIgnoreCase(user.getStatus());

        String info = "📧 Email: " + email +
                "\n📞 Phone: " + phone +
                "\n✈️ Confirmed Trips: " + trips +
                "\n📅 Joined: " + date +
                "\n🔴 Status: " + (isCurrentlyBlocked ? "Suspended (Blocked)" : "Active");

        new AlertDialog.Builder(context)
                .setTitle(user.getName())
                .setMessage(info)
                .setNeutralButton(isCurrentlyBlocked ? "Unblock User ✅" : "Block User 🚫", (d, w) -> {
                    String newStatus = isCurrentlyBlocked ? "active" : "blocked";

                    FirebaseDatabase.getInstance().getReference("Users")
                            .child(user.getUid())
                            .child("status")
                            .setValue(newStatus)
                            .addOnSuccessListener(aVoid -> {
                                user.setStatus(newStatus);
                                notifyDataSetChanged();
                                String msg = isCurrentlyBlocked ? "User Unblocked!" : "User Blocked!";
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show();
                            });
                })
                .setPositiveButton("WhatsApp", (d, w) -> {
                    if (user.getPhone() == null || user.getPhone().isEmpty() || user.getPhone().equals("Not Provided")) {
                        Toast.makeText(context, "Phone number missing!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        String url = "https://api.whatsapp.com/send?phone=91" + user.getPhone();
                        context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Exception e) {
                        Toast.makeText(context, "WhatsApp not installed!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    public void updateList(ArrayList<UserModel> newList) {
        this.users = newList;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, email, letter, tag;
        ImageButton callBtn;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.userNameTxt);
            email = itemView.findViewById(R.id.userEmailTxt);
            letter = itemView.findViewById(R.id.nameLetterTxt);
            tag = itemView.findViewById(R.id.topCustomerTag);
            callBtn = itemView.findViewById(R.id.callBtn);
        }
    }
}