package com.example.exploreworld.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;
import java.util.Collections;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.exploreworld.adapters.BookingAdapter;
import com.example.exploreworld.databinding.ActivityMyBookingsBinding;
import com.example.exploreworld.domain.BookingModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Locale;

public class MyBookingsActivity extends AppCompatActivity {
    private ActivityMyBookingsBinding binding;
    private BookingAdapter adapter;
    private ArrayList<BookingModel> confirmedList = new ArrayList<>();
    private ArrayList<BookingModel> cancelledList = new ArrayList<>();
    private String currentFilter = "Confirmed";
    private boolean isAdmin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMyBookingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        isAdmin = getIntent().getBooleanExtra("isAdmin", false);

        setupUI();

        binding.backBtn.setOnClickListener(v -> finish());
        binding.recyclerViewBookings.setLayoutManager(new LinearLayoutManager(this));

        binding.btnConfirmed.setOnClickListener(v -> {
            currentFilter = "Confirmed";
            binding.searchEditText.setText("");
            updateTabUI();
            showList(confirmedList);
        });

        binding.btnCancelled.setOnClickListener(v -> {
            currentFilter = "Cancelled";
            binding.searchEditText.setText("");
            updateTabUI();
            showList(cancelledList);
        });

        setupSearch();
        loadBookings();
    }

    // ✅ नवीन जोडलेले: बुकिंग कॅन्सल करण्याचे लॉजिक (अडॅप्टरमधून कॉल होईल)
    public void cancelBooking(BookingModel model) {
        if (isAdmin) {
            Toast.makeText(this, "Admins cannot cancel user trips from here", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Cancel Booking")
                .setMessage("Are you sure you want to cancel this trip? Status will be updated to Cancelled.")
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                    DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Bookings").child(model.getId());

                    // स्टेटस बदलून 'Cancelled' करणे
                    ref.child("status").setValue("Cancelled").addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Booking Cancelled Successfully", Toast.LENGTH_SHORT).show();
                        // टीप: ValueEventListener मुळे लिस्ट आपोआप अपडेट होईल
                    }).addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to cancel: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                })
                .setNegativeButton("No", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void setupUI() {
        if (isAdmin) {
            binding.textView2.setText("All User Bookings (Admin)");
            binding.searchEditText.setHint("Search by Package or Booking ID...");
            if (binding.statsLayout != null) binding.statsLayout.setVisibility(View.VISIBLE);
        } else {
            binding.textView2.setText("My Bookings");
            if (binding.statsLayout != null) binding.statsLayout.setVisibility(View.GONE);
        }
        updateTabUI();
    }

    private void setupSearch() {
        binding.searchEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterList(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void filterList(String query) {
        ArrayList<BookingModel> filteredList = new ArrayList<>();
        ArrayList<BookingModel> sourceList = currentFilter.equals("Confirmed") ? confirmedList : cancelledList;

        for (BookingModel item : sourceList) {
            if (item.getTitle().toLowerCase().contains(query.toLowerCase()) ||
                    (item.getId() != null && item.getId().toLowerCase().contains(query.toLowerCase()))) {
                filteredList.add(item);
            }
        }

        if (adapter != null) {
            adapter.updateList(filteredList);
            binding.emptyLayout.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
            if (filteredList.isEmpty()) binding.emptyTxt.setText("No results for '" + query + "'");
        }
    }

    private void loadBookings() {
        binding.progressBar.setVisibility(View.VISIBLE);
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Bookings");
        Query query;

        if (isAdmin) {
            query = ref;
        } else {
            String userId = FirebaseAuth.getInstance().getUid();
            if (userId == null) {
                binding.progressBar.setVisibility(View.GONE);
                return;
            }
            query = ref.orderByChild("userId").equalTo(userId);
        }

        query.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                confirmedList.clear();
                cancelledList.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    BookingModel model = child.getValue(BookingModel.class);
                    if (model != null && model.getTitle() != null) {
                        if ("Cancelled".equalsIgnoreCase(model.getStatus())) {
                            cancelledList.add(model);
                        } else {
                            confirmedList.add(model);
                        }
                    }
                }

                // ✅ १. लिस्ट रिव्हर्स करा (Reverse the Lists)
                // यामुळे नवीन बुकिंग्स (जी Firebase मध्ये शेवटी ॲड होतात) ती सर्वात वर दिसतील.
                Collections.reverse(confirmedList);
                Collections.reverse(cancelledList);

                if (isAdmin) updateStatistics();
                binding.progressBar.setVisibility(View.GONE);

                // २. सध्या निवडलेल्या टॅबनुसार लिस्ट दाखवा
                if (currentFilter.equals("Confirmed")) showList(confirmedList);
                else showList(cancelledList);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(MyBookingsActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void showList(ArrayList<BookingModel> list) {
        if (adapter == null) {
            // Context पाठवणे जेणेकरून अडॅप्टर cancelBooking कॉल करू शकेल
            adapter = new BookingAdapter(list, isAdmin);
            binding.recyclerViewBookings.setAdapter(adapter);
        } else {
            adapter.updateList(list);
        }

        if (list.isEmpty()) {
            binding.emptyLayout.setVisibility(View.VISIBLE);
            binding.recyclerViewBookings.setVisibility(View.GONE);
            binding.emptyTxt.setText("No " + currentFilter + " bookings found");
        } else {
            binding.emptyLayout.setVisibility(View.GONE);
            binding.recyclerViewBookings.setVisibility(View.VISIBLE);
        }
    }

    private void updateStatistics() {
        if (!isAdmin) return;
        double totalRevenue = 0;
        for (BookingModel model : confirmedList) {
            totalRevenue += model.getTotalAmount();
        }

        if (binding.totalRevenueTxt != null) {
            binding.totalRevenueTxt.setText(String.format(Locale.getDefault(), "₹%,.0f", totalRevenue));
        }
        if (binding.totalBookingsCountTxt != null) {
            binding.totalBookingsCountTxt.setText(String.valueOf(confirmedList.size()));
        }
    }

    private void updateTabUI() {
        if (currentFilter.equals("Confirmed")) {
            binding.btnConfirmed.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#2E7D32")));
            binding.btnConfirmed.setTextColor(android.graphics.Color.WHITE);
            binding.btnCancelled.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.TRANSPARENT));
            binding.btnCancelled.setTextColor(android.graphics.Color.parseColor("#C62828"));
        } else {
            binding.btnCancelled.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#C62828")));
            binding.btnCancelled.setTextColor(android.graphics.Color.WHITE);
            binding.btnConfirmed.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.TRANSPARENT));
            binding.btnConfirmed.setTextColor(android.graphics.Color.parseColor("#2E7D32"));
        }
    }
}