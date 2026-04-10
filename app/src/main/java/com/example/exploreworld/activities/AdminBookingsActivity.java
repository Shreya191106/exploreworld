package com.example.exploreworld.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.exploreworld.adapters.AdminBookingAdapter;
import com.example.exploreworld.databinding.ActivityAdminBookingsBinding;
import com.example.exploreworld.domain.BookingModel;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;

public class AdminBookingsActivity extends AppCompatActivity {
    private ActivityAdminBookingsBinding binding;
    private DatabaseReference databaseReference;
    private AdminBookingAdapter adapter;

    private ArrayList<BookingModel> allList = new ArrayList<>();
    private ArrayList<BookingModel> displayList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminBookingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        databaseReference = FirebaseDatabase.getInstance().getReference("Bookings");

        binding.backBtn.setOnClickListener(v -> finish());

        setupRecyclerView();
        setupSearchLogic();
        loadBookings();
    }

    private void setupRecyclerView() {
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminBookingAdapter(displayList, this::showBookingActionDialog);
        binding.recyclerView.setAdapter(adapter);
    }

    private void showBookingActionDialog(BookingModel booking) {
        String[] actions = {"✅ Confirm Trip", "📞 Call Customer", "💬 WhatsApp Message", "🚫 Cancel Trip"};

        new AlertDialog.Builder(this)
                .setTitle("Manage Booking: " + booking.getTitle())
                .setItems(actions, (dialog, which) -> {
                    switch (which) {
                        case 0: updateStatus(booking.getId(), "Confirmed"); break;
                        case 1:
                            Intent callIntent = new Intent(Intent.ACTION_DIAL);
                            callIntent.setData(Uri.parse("tel:" + booking.getUserPhone()));
                            startActivity(callIntent);
                            break;
                        case 2: sendWhatsAppMessage(booking); break;
                        case 3: confirmCancellation(booking); break;
                    }
                }).show();
    }

    private void sendWhatsAppMessage(BookingModel booking) {
        String message = "Hello " + booking.getUserName() + ", this is regarding your trip to " +
                booking.getTitle() + ". Your booking is " + booking.getStatus() + "! ✈️";
        try {
            String url = "https://api.whatsapp.com/send?phone=" + booking.getUserPhone() + "&text=" + Uri.encode(message);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "WhatsApp not installed", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmCancellation(BookingModel booking) {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Cancellation?")
                .setMessage("This will cancel the trip and make seats available for others.")
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                    databaseReference.child(booking.getId()).child("status").setValue("Cancelled");
                    if (booking.getTravelMode() != null && booking.getTravelMode().equalsIgnoreCase("Bus")) {
                        releaseSeats(booking);
                    }
                    Toast.makeText(this, "Trip Cancelled!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void releaseSeats(BookingModel booking) {
        String seatsRaw = booking.getSelectedSeats().replace("[", "").replace("]", "");
        String[] seats = seatsRaw.split(",");
        DatabaseReference seatRef = FirebaseDatabase.getInstance().getReference("Seats").child(booking.getPackageKey());

        for (String s : seats) {
            if (!s.trim().isEmpty()) {
                seatRef.child(s.trim()).child("status").setValue(0);
            }
        }
    }

    private void updateStatus(String id, String status) {
        databaseReference.child(id).child("status").setValue(status)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Status updated to " + status, Toast.LENGTH_SHORT).show());
    }

    private void setupSearchLogic() {
        binding.searchEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }


    private void filter(String text) {
        String query = text.toLowerCase().trim();
        ArrayList<BookingModel> tempFilteredList = new ArrayList<>();

        for (BookingModel booking : allList) {

            String packageTitle = (booking.getTitle() != null) ? booking.getTitle().toLowerCase() : "";
            String customerName = (booking.getUserName() != null) ? booking.getUserName().toLowerCase() : "";
            String bookingId = (booking.getId() != null) ? booking.getId().toLowerCase() : "";


            if (packageTitle.contains(query) || customerName.contains(query) || bookingId.contains(query)) {
                tempFilteredList.add(booking);
            }
        }

        displayList.clear();
        displayList.addAll(tempFilteredList);

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }


        binding.noDataTxt.setVisibility(displayList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void loadBookings() {
        binding.progressBar.setVisibility(View.VISIBLE);
        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    BookingModel booking = ds.getValue(BookingModel.class);
                    if (booking != null) {
                        if (booking.getId() == null) booking.setId(ds.getKey());
                        allList.add(booking);
                    }
                }
                Collections.reverse(allList);


                filter(binding.searchEditText.getText().toString());

                binding.progressBar.setVisibility(View.GONE);
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
            }
        });
    }
}