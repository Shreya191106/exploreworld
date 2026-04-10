package com.example.exploreworld.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.exploreworld.adapters.AdminPaymentAdapter;
import com.example.exploreworld.databinding.ActivityAdminPaymentBinding;
import com.example.exploreworld.domain.BookingModel;
import com.google.firebase.database.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class AdminPaymentActivity extends AppCompatActivity {
    private ActivityAdminPaymentBinding binding;
    private DatabaseReference dbRef;
    private AdminPaymentAdapter adapter;
    private ArrayList<BookingModel> fullList = new ArrayList<>();
    private ArrayList<BookingModel> filteredList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminPaymentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbRef = FirebaseDatabase.getInstance().getReference("Bookings");
        binding.backBtn.setOnClickListener(v -> finish());

        setupRecyclerView();
        loadFinanceData();

        // ✅ १. 'All Transactions' - Shows every single booking record
        binding.chipAll.setOnClickListener(v -> {
            filterList("All");
            binding.chipAll.setChipBackgroundColorResource(android.R.color.holo_blue_dark);
            binding.chipRefunds.setChipBackgroundColorResource(android.R.color.darker_gray);
        });

        // ✅ २. 'Refunds' Filter - Shows both Cancelled (To be paid) and Refunded (Paid)
        binding.chipRefunds.setOnClickListener(v -> {
            filterList("Refund_Filter");
            binding.chipRefunds.setChipBackgroundColorResource(android.R.color.holo_blue_dark);
            binding.chipAll.setChipBackgroundColorResource(android.R.color.darker_gray);
        });

        // ✅ ३. Bulk Refund Action - Long press to process all pending refunds at once
        binding.chipRefunds.setOnLongClickListener(v -> {
            showBulkRefundDialog();
            return true;
        });

        binding.chipRefunds.setText("Process All Refunds 💰");
    }

    private void setupRecyclerView() {
        binding.paymentRecycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminPaymentAdapter(filteredList, booking -> showStatusDialog(booking));
        binding.paymentRecycler.setAdapter(adapter);
    }

    private void loadFinanceData() {
        binding.progressBar.setVisibility(View.VISIBLE);
        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (binding == null) return;
                fullList.clear();

                double totalSuccessfulPayments = 0;
                double totalRefunds = 0;
                double pendingToRefund = 0;

                for (DataSnapshot ds : snapshot.getChildren()) {
                    BookingModel model = ds.getValue(BookingModel.class);
                    if (model != null) {
                        fullList.add(model);
                        String status = (model.getStatus() != null) ? model.getStatus() : "Pending";
                        double amount = model.getTotalAmount();


                        if ("Confirmed".equalsIgnoreCase(status) ||
                                "Completed".equalsIgnoreCase(status) ||
                                "Refunded".equalsIgnoreCase(status)) {
                            totalSuccessfulPayments += amount;
                        }


                        if ("Refunded".equalsIgnoreCase(status)) {
                            totalRefunds += amount;
                        }

                        // ३. कॅन्सल झालेली रक्कम (जी अजून रिफंड देणे बाकी आहे)
                        if ("Cancelled".equalsIgnoreCase(status)) {
                            pendingToRefund += amount;
                        }
                    }
                }

                // ४. मुख्य सूत्र: Net Revenue = एकूण आलेले पैसे - परत दिलेले पैसे
                double netRevenue = totalSuccessfulPayments - totalRefunds;

                // UI अपडेट - येथे "₹" चिन्ह आणि अचूक फॉरमॅट लावला आहे
                binding.totalRevenueTxt.setText(String.format(Locale.getDefault(), "₹%,.0f", netRevenue));
                binding.pendingTxt.setText(String.format(Locale.getDefault(), "Pending Refund: ₹%,.0f", pendingToRefund));
                binding.refundsTxt.setText(String.format(Locale.getDefault(), "Refunded: ₹%,.0f", totalRefunds));

                Collections.reverse(fullList);
                filterList("All");
                binding.progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (binding != null) binding.progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void filterList(String status) {
        if (filteredList == null) filteredList = new ArrayList<>();
        filteredList.clear();

        if (status.equalsIgnoreCase("All")) {

            filteredList.addAll(fullList);
        }
        else if (status.equalsIgnoreCase("Refund_Filter")) {
            // ✅ रिफंड विभागात 'Cancelled' आणि 'Refunded' दोन्ही दाखवा
            for (BookingModel b : fullList) {
                if ("Cancelled".equalsIgnoreCase(b.getStatus()) || "Refunded".equalsIgnoreCase(b.getStatus())) {
                    filteredList.add(b);
                }
            }
        }
        else {
            for (BookingModel b : fullList) {
                if (status.equalsIgnoreCase(b.getStatus())) {
                    filteredList.add(b);
                }
            }
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        if (filteredList.isEmpty() && !status.equalsIgnoreCase("All")) {
            Toast.makeText(this, "No data for: " + status, Toast.LENGTH_SHORT).show();
        }
    }

    // ✅ प्रोसेस ऑल रिफंड बटण फंक्शन
    private void refundAllCancelled() {
        binding.progressBar.setVisibility(View.VISIBLE);
        dbRef.orderByChild("status").equalTo("Cancelled")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!snapshot.exists()) {
                            Toast.makeText(AdminPaymentActivity.this, "No pending cancellations to refund!", Toast.LENGTH_SHORT).show();
                            binding.progressBar.setVisibility(View.GONE);
                            return;
                        }

                        int count = 0;
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            BookingModel booking = ds.getValue(BookingModel.class);
                            if (booking != null && booking.getUserId() != null) {
                                processWalletRefund(booking.getUserId(), booking.getTotalAmount());
                                ds.getRef().child("status").setValue("Refunded");
                                count++;
                            }
                        }
                        Toast.makeText(AdminPaymentActivity.this, "Successfully processed refunds for " + count + " users! ✅", Toast.LENGTH_LONG).show();
                        binding.progressBar.setVisibility(View.GONE);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        binding.progressBar.setVisibility(View.GONE);
                    }
                });
    }

    private void showStatusDialog(BookingModel booking) {
        String[] options = {"✅ Confirm Trip", "💰 Refund to Wallet", "❌ Mark Cancelled"};
        new AlertDialog.Builder(this)
                .setTitle("Update Finance Status")
                .setItems(options, (dialog, which) -> {
                    String newStatus = (which == 0) ? "Confirmed" : (which == 1) ? "Refunded" : "Cancelled";
                    updateStatus(booking.getId(), newStatus);
                }).show();
    }

    private void updateStatus(String bookingId, String status) {
        dbRef.child(bookingId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    BookingModel booking = snapshot.getValue(BookingModel.class);
                    if (booking == null) return;

                    if ("Refunded".equalsIgnoreCase(status)) {
                        String currentStatus = snapshot.child("status").getValue(String.class);
                        if ("Refunded".equalsIgnoreCase(currentStatus)) {
                            Toast.makeText(AdminPaymentActivity.this, "Already Refunded!", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        processWalletRefund(booking.getUserId(), booking.getTotalAmount());
                    }

                    dbRef.child(bookingId).child("status").setValue(status)
                            .addOnSuccessListener(aVoid -> Toast.makeText(AdminPaymentActivity.this, "Update Success!", Toast.LENGTH_SHORT).show());
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showBulkRefundDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Bulk Refund Action 💳")
                .setMessage("Are you sure you want to refund ALL 'Cancelled' trips to user wallets?")
                .setPositiveButton("Process All", (dialog, which) -> refundAllCancelled())
                .setNegativeButton("Wait", null)
                .show();
    }

    private void processWalletRefund(String userId, double amount) {
        DatabaseReference userWalletRef = FirebaseDatabase.getInstance().getReference("Users").child(userId);
        userWalletRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                Object balanceObj = currentData.child("walletBalance").getValue();
                long currentBalance = 0L;
                if (balanceObj != null) {
                    if (balanceObj instanceof Long) currentBalance = (Long) balanceObj;
                    else if (balanceObj instanceof Integer) currentBalance = ((Integer) balanceObj).longValue();
                    else if (balanceObj instanceof String) {
                        try { currentBalance = Long.parseLong((String) balanceObj); } catch (Exception e) {}
                    }
                }
                currentData.child("walletBalance").setValue(currentBalance + (long) amount);
                return Transaction.success(currentData);
            }

            @Override
            public void onComplete(DatabaseError error, boolean committed, DataSnapshot snapshot) {
                if (committed) Log.d("FINANCE", "Refund Success: " + userId);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}