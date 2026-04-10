package com.example.exploreworld.activities;

import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.exploreworld.adapters.PopularAdapter;
import com.example.exploreworld.databinding.ActivityAdminDashboardBinding;
import com.example.exploreworld.domain.BookingModel;
import com.example.exploreworld.domain.ItemModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AdminDashboardActivity extends AppCompatActivity {
    private ActivityAdminDashboardBinding binding;
    private DatabaseReference dbRoot;
    private ArrayList<ItemModel> topRatedList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbRoot = FirebaseDatabase.getInstance().getReference();

        setupClickListeners();
        loadDashboardStatistics();
        initTopRated();
    }

    private void setupClickListeners() {
        binding.backBtn.setOnClickListener(v -> finish());
        binding.packageCard.setOnClickListener(v -> startActivity(new Intent(this, AdminAddPackageActivity.class)));
        binding.bookingCard.setOnClickListener(v -> startActivity(new Intent(this, AdminBookingsActivity.class)));
        binding.userCard.setOnClickListener(v -> startActivity(new Intent(this, AdminUserActivity.class)));
        binding.paymentCard.setOnClickListener(v -> startActivity(new Intent(this, AdminPaymentActivity.class)));

        if (binding.switchUserModeBtn != null) {
            binding.switchUserModeBtn.setOnClickListener(v -> {
                startActivity(new Intent(this, MainActivity.class));
                finish();
            });
        }

        binding.logoutBtn.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });


        binding.sendNotiBtn.setOnClickListener(v -> {
            String message = binding.notiMsgEdit.getText().toString().trim();
            if (!message.isEmpty()) {

                dbRoot.child("GlobalNotifications").push().setValue(message);


                sendFCMNotification("🚨 ExploreWorld Alert", message);


                sendBulkSMS(message);

                binding.notiMsgEdit.setText("");
                Toast.makeText(this, "Alert Sent via Notification & SMS!", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Enter a message first!", Toast.LENGTH_SHORT).show();
            }
        });
    }


    private void sendFCMNotification(String title, String message) {
        String url = "https://fcm.googleapis.com/fcm/send";
        // 🔴 तुमची Legacy Server Key इथे टाका
        final String serverKey = "AAAAxxxxxxxx:APA91bxxxxxxx_तुमची_Server_Key";

        try {
            JSONObject mainObject = new JSONObject();
            mainObject.put("to", "/topics/all_users");

            JSONObject notificationObject = new JSONObject();
            notificationObject.put("title", title);
            notificationObject.put("body", message);
            notificationObject.put("sound", "default");
            mainObject.put("notification", notificationObject);

            JSONObject dataObject = new JSONObject();
            dataObject.put("title", title);
            dataObject.put("message", message);
            mainObject.put("data", dataObject);

            JsonObjectRequest request = new JsonObjectRequest(Request.Method.POST, url, mainObject,
                    response -> Log.d("FCM", "Notification Sent Successfully"),
                    error -> Log.e("FCM", "FCM Error: " + error.getMessage())) {
                @Override
                public Map<String, String> getHeaders() throws AuthFailureError {
                    Map<String, String> header = new HashMap<>();
                    header.put("Content-Type", "application/json");
                    header.put("Authorization", "key=" + serverKey);
                    return header;
                }
            };
            Volley.newRequestQueue(this).add(request);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendBulkSMS(String message) {
        dbRoot.child("Users").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    SmsManager smsManager = SmsManager.getDefault();
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        String phone = ds.child("phone").getValue(String.class);
                        // जर नंबर १० आकडी असेल तरच SMS पाठवा
                        if (phone != null && phone.length() >= 10) {
                            try {
                                String smsContent = "ExploreWorld Alert: " + message;
                                ArrayList<String> parts = smsManager.divideMessage(smsContent);
                                smsManager.sendMultipartTextMessage(phone, null, parts, null, null);
                                Log.d("SMS_LOG", "SMS Sent to: " + phone);
                            } catch (Exception e) {
                                Log.e("SMS_ERROR", "Failed for: " + phone);
                            }
                        }
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void initTopRated() {
        if (binding.progressBarTopRated != null) binding.progressBarTopRated.setVisibility(View.VISIBLE);
        Query topQuery = dbRoot.child("Popular").orderByChild("score").limitToLast(5);
        topQuery.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (binding == null) return;
                topRatedList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    ItemModel item = ds.getValue(ItemModel.class);
                    if (item != null) topRatedList.add(item);
                }
                Collections.reverse(topRatedList);
                binding.topRatedRecycler.setLayoutManager(new LinearLayoutManager(AdminDashboardActivity.this, LinearLayoutManager.HORIZONTAL, false));
                binding.topRatedRecycler.setAdapter(new PopularAdapter(topRatedList));
                if (binding.progressBarTopRated != null) binding.progressBarTopRated.setVisibility(View.GONE);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadDashboardStatistics() {

        dbRoot.child("Users").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int activeUsers = 0;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String status = ds.child("status").getValue(String.class);
                    if ("active".equalsIgnoreCase(status)) activeUsers++;
                }
                binding.totalUsersTxt.setText(String.valueOf(activeUsers));
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });


        dbRoot.child("Bookings").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int confirmedCount = 0;
                double revenue = 0;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String status = ds.child("status").getValue(String.class);
                    Double amount = ds.child("totalAmount").getValue(Double.class);

                    if ("Confirmed".equalsIgnoreCase(status)) {
                        confirmedCount++;
                        if (amount != null) revenue += amount;
                    }
                }
                binding.totalBookingsTxt.setText(String.valueOf(confirmedCount));
                binding.totalRevenueTxt.setText(String.format(Locale.getDefault(), "₹%,.0f", revenue));
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}