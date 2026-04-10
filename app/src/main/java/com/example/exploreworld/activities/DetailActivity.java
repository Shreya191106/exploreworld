package com.example.exploreworld.activities;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;
import com.example.exploreworld.R;
import com.example.exploreworld.adapters.PicListAdapter;
import com.example.exploreworld.adapters.ReviewAdapter;
import com.example.exploreworld.adapters.SeatAdapter;
import com.example.exploreworld.databinding.ActivityDetailBinding;
import com.example.exploreworld.databinding.BookingSummaryBottomsheetBinding;
import com.example.exploreworld.domain.BookingModel;
import com.example.exploreworld.domain.ItemModel;
import com.example.exploreworld.domain.ReviewModel;
import com.example.exploreworld.domain.SeatModel;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.razorpay.Checkout;
import com.razorpay.PaymentResultListener;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class DetailActivity extends AppCompatActivity implements PaymentResultListener {
    private ActivityDetailBinding binding;
    private ItemModel object;
    private ArrayList<ItemModel> wishlist = new ArrayList<>();
    private SharedPreferences sharedPreferences;
    private DatabaseReference databaseReference;
    private BottomSheetDialog bookingSheet;
    private double totalPrice = 0;
    private int personCount = 1;
    private String selectedDate = "";
    private String selectedUserPhone = "";

    private FusedLocationProviderClient fusedLocationClient;
    private ArrayList<String> selectedSeatsNames = new ArrayList<>();
    private double transportExtra = 0;
    private double seatExtra = 0;
    private String selectedPickupPoint = "Not Selected";
    private String travelMode = "Self-Arrive";


    private ArrayList<ReviewModel> reviewList = new ArrayList<>();
    private ReviewAdapter reviewAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);
        EdgeToEdge.enable(this);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sharedPreferences = getSharedPreferences("WishlistPrefs", MODE_PRIVATE);
        databaseReference = FirebaseDatabase.getInstance().getReference();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        object = (ItemModel) getIntent().getSerializableExtra("object");

        if (object != null) {
            binding.reserveTxt.setVisibility(View.VISIBLE);
            binding.aiPlannerBtn.setVisibility(View.VISIBLE);

            loadWishlist();
            checkIsFavorite();
            setVariable();
            initList();
            setupBooking();
            fetchLiveWeather();
            setupRatingSystem();
            setupSOS();
            loadPublicReviews();
        }
        Checkout.preload(getApplicationContext());
    }



    private void loadPublicReviews() {
        if (binding.reviewRecyclerView == null) return;

        binding.reviewRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        reviewAdapter = new ReviewAdapter(reviewList);
        binding.reviewRecyclerView.setAdapter(reviewAdapter);

        DatabaseReference ref = databaseReference.child("Reviews").child(object.getKey());

        ref.limitToLast(10).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                reviewList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    ReviewModel model = ds.getValue(ReviewModel.class);
                    if (model != null) reviewList.add(model);
                }
                Collections.reverse(reviewList);
                reviewAdapter.notifyDataSetChanged();

                if (reviewList.isEmpty()) {
                    binding.reviewRecyclerView.setVisibility(View.GONE);
                } else {
                    binding.reviewRecyclerView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("DetailActivity", "Review Load Error: " + error.getMessage());
            }
        });
    }

    private void setupRatingSystem() {
        binding.ratingBar.setOnRatingBarChangeListener((ratingBar, rating, fromUser) -> {
            if (fromUser) {
                if (object.getKey() == null) {
                    Toast.makeText(this, "Error: Package key missing!", Toast.LENGTH_SHORT).show();
                    return;
                }
                showReviewDialog(rating);
            }
        });
    }

    private void showReviewDialog(float rating) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Share your experience ⭐");

        final EditText input = new EditText(this);
        input.setHint("Write something about this trip...");

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(50, 20, 50, 0);
        input.setLayoutParams(lp);
        container.addView(input);

        builder.setView(container);

        builder.setPositiveButton("Submit", (dialog, which) -> {
            String comment = input.getText().toString().trim();
            saveRatingAndReview(rating, comment);
        });

        builder.setNegativeButton("Skip", (dialog, which) -> {
            saveRatingAndReview(rating, "");
        });

        builder.show();
    }

    private void saveRatingAndReview(float rating, String comment) {
        Toast.makeText(DetailActivity.this, "Submitting your review...", Toast.LENGTH_SHORT).show();
        DatabaseReference popularRef = databaseReference.child("Popular").child(object.getKey());

        popularRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                ItemModel item = currentData.getValue(ItemModel.class);
                if (item == null) return Transaction.success(currentData);

                double currentSum = currentData.child("sumStars").getValue(Double.class) != null ?
                        currentData.child("sumStars").getValue(Double.class) : (item.getSumStars() > 0 ? item.getSumStars() : item.getScore());

                int currentTotal = currentData.child("totalRatings").getValue(Integer.class) != null ?
                        currentData.child("totalRatings").getValue(Integer.class) : (item.getTotalRatings() > 0 ? item.getTotalRatings() : 1);

                double newSum = currentSum + rating;
                int newTotal = currentTotal + 1;
                double newAverage = newSum / newTotal;

                currentData.child("sumStars").setValue(newSum);
                currentData.child("totalRatings").setValue(newTotal);
                currentData.child("score").setValue(newAverage);

                return Transaction.success(currentData);
            }

            @Override
            public void onComplete(DatabaseError error, boolean committed, DataSnapshot snapshot) {
                if (committed) {
                    Double newAverage = snapshot.child("score").getValue(Double.class);
                    Integer totalCount = snapshot.child("totalRatings").getValue(Integer.class);
                    if (newAverage != null) {
                        binding.ratingBar.setRating(newAverage.floatValue());
                        binding.ratingTxt.setText(String.format(Locale.getDefault(), "%.1f (%d Reviews)", newAverage, totalCount));
                    }
                    saveReviewDetails(rating, comment);
                    Toast.makeText(DetailActivity.this, "Thank you for the review! ❤️", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void saveReviewDetails(float rating, String comment) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String name = (user != null && user.getDisplayName() != null) ? user.getDisplayName() : "ExploreWorld User";
        String uid = (user != null) ? user.getUid() : "guest";

        ReviewModel review = new ReviewModel(name, uid, comment, rating, System.currentTimeMillis());
        databaseReference.child("Reviews").child(object.getKey()).push().setValue(review);
    }

    private void setVariable() {

        binding.ratingBar.setRating((float) object.getScore());
        binding.ratingTxt.setText(String.format(Locale.getDefault(), "%.1f (%d Reviews)", object.getScore(), object.getTotalRatings()));

        binding.titleTxt.setText(object.getTitle());
        binding.priceTxt.setText("₹" + String.format("%,d", (int) object.getPrice()));


        if (object.getFromDate() != null && object.getToDate() != null) {
            binding.durationTxt.setText("📅 Validity: " + object.getFromDate() + " to " + object.getToDate());
        }

        String bulletPointDesc = "• " + object.getDescription().replace(". ", ".\n• ");
        binding.descriptionTxt.setText(bulletPointDesc);

        if (object.isGuide()) {
            binding.guideTxt.setText("Certified Guide Included (Call)");
            binding.guideTxt.setTextColor(Color.parseColor("#2E7D32")); // प्रोफेशनल हिरवा रंग


            binding.guideTxt.setOnClickListener(v -> {
                String guideNumber = "8766013097";
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + guideNumber));
                startActivity(intent);
                Toast.makeText(this, "Connecting to Guide...", Toast.LENGTH_SHORT).show();
            });
        } else {
            binding.guideTxt.setText("No Guide Included");
            binding.guideTxt.setOnClickListener(null);
        }


        binding.addressBtn.setOnClickListener(v -> {
            String address = object.getAddress();
            Uri gmmIntentUri = Uri.parse("geo:0,0?q=" + Uri.encode(address));
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            mapIntent.setPackage("com.google.android.apps.maps");
            try {
                startActivity(mapIntent);
            } catch (Exception e) {
                Uri webIntentUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(address));
                startActivity(new Intent(Intent.ACTION_VIEW, webIntentUri));
            }
        });

        binding.shareBtn.setOnClickListener(v -> {
            String shareMessage = "Hey! Check out this amazing trip to " + object.getTitle() +
                    " on ExploreWorld app.\n\n📍 Location: " + object.getAddress() +
                    "\n💰 Price: ₹" + object.getPrice() + "\n\nLet's go together!";

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "ExploreWorld Trip Selection");
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
            startActivity(Intent.createChooser(shareIntent, "Share Trip via"));
        });


        if (object.getHotelName() != null && !object.getHotelName().isEmpty()) {
            binding.hotelNameTxt.setText(object.getHotelName());
            binding.hotelDescTxt.setText(object.getHotelDesc());
            binding.hotelStarTxt.setText("⭐ " + object.getHotelStar() + " Rating");

            if (object.getHotelPic() != null && !object.getHotelPic().isEmpty()) {
                Glide.with(this)
                        .load(object.getHotelPic())
                        .placeholder(R.drawable.grey_background)
                        .error(R.drawable.grey_background)
                        .into(binding.hotelPic);
            } else {
                binding.hotelPic.setImageResource(R.drawable.grey_background);
            }

            binding.wifiIcon.setVisibility(object.isHasWifi() ? View.VISIBLE : View.GONE);
            binding.poolIcon.setVisibility(object.isHasPool() ? View.VISIBLE : View.GONE);
            binding.foodIcon.setVisibility(object.isHasBreakfast() ? View.VISIBLE : View.GONE);
        }

        binding.favBtn.setOnClickListener(v -> toggleWishlist());
        binding.backBtn.setOnClickListener(v -> finish());
    }

    private void setupSOS() {
        if (binding.sosBtn != null) {
            binding.sosBtn.setOnClickListener(v -> {
                String savedContact = sharedPreferences.getString("emergency_contact", "");
                if (savedContact.isEmpty()) {
                    Toast.makeText(this, "Please setup emergency contact first!", Toast.LENGTH_LONG).show();
                    showEmergencyContactDialog();
                } else {
                    new AlertDialog.Builder(this)
                            .setTitle("🚨 Confirm SOS")
                            .setMessage("Send alert with live location to " + savedContact + "?")
                            .setPositiveButton("YES, SEND", (dialog, which) -> triggerSOS())
                            .setNegativeButton("Cancel", null)
                            .setIcon(android.R.drawable.ic_dialog_alert)
                            .show();
                }
            });

            binding.sosBtn.setOnLongClickListener(v -> {
                showEmergencyContactDialog();
                return true;
            });
        }
    }

    private void showEmergencyContactDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("📞 Setup Emergency Contact");
        builder.setMessage("Enter 10-digit Mobile number:");
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_PHONE);
        input.setHint("e.g. 9876543210");
        String savedNumber = sharedPreferences.getString("emergency_contact", "");
        input.setText(savedNumber);
        builder.setView(input);
        builder.setPositiveButton("Save", (dialog, which) -> {
            String number = input.getText().toString().trim();
            if (number.length() == 10) {
                sharedPreferences.edit().putString("emergency_contact", number).apply();
                Toast.makeText(this, "Emergency Contact Saved!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Enter a valid 10-digit number", Toast.LENGTH_SHORT).show();
                showEmergencyContactDialog();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void triggerSOS() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.SEND_SMS
            }, 100);
            return;
        }
        String emergencyNumber = sharedPreferences.getString("emergency_contact", "");
        if (emergencyNumber.isEmpty()) {
            showEmergencyContactDialog();
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                String mapsUrl = "https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude();
                String message = "🚨 SOS! Help me! I am at " + object.getTitle() + ". Location: " + mapsUrl;
                try {
                    SmsManager smsManager;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        smsManager = this.getSystemService(SmsManager.class);
                    } else {
                        smsManager = SmsManager.getDefault();
                    }
                    ArrayList<String> parts = smsManager.divideMessage(message);
                    smsManager.sendMultipartTextMessage(emergencyNumber, null, parts, null, null);
                    Toast.makeText(this, "SOS Alert Sent!", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "SMS failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void fetchLiveWeather() {
        String city = object.getTitle();
        String apiKey = "fbff2900dee74435a65144700260303";
        String cleanCity = city.trim().replace(" ", "%20");
        String url = "https://api.weatherapi.com/v1/current.json?key=" + apiKey + "&q=" + cleanCity + "&aqi=no";
        Volley.newRequestQueue(this).add(new StringRequest(Request.Method.GET, url, response -> {
            try {
                JSONObject json = new JSONObject(response);
                JSONObject current = json.getJSONObject("current");
                double temp = current.getDouble("temp_c");
                JSONObject condition = current.getJSONObject("condition");
                String status = condition.getString("text");
                String iconUrl = "https:" + condition.getString("icon");
                binding.weatherInfoTxt.setText(Math.round(temp) + "°C | " + status);
                Glide.with(this).load(iconUrl).into(binding.weatherImg);
                binding.weatherLayout.setVisibility(View.VISIBLE);
            } catch (Exception e) {
                binding.weatherLayout.setVisibility(View.GONE);
            }
        }, error -> binding.weatherLayout.setVisibility(View.GONE)));
    }

    private void setupBooking() {

        binding.reserveTxt.setOnClickListener(v -> {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

            if (user != null && "exploreworld708@gmail.com".equalsIgnoreCase(user.getEmail())) {
                new AlertDialog.Builder(this)
                        .setTitle("Admin Restriction 🚫")
                        .setMessage("As an Admin, you cannot book travel packages. Please log in with a 'User' account to test the booking flow.")
                        .setPositiveButton("Understood", null)
                        .show();
                return;
            }


            showBookingBottomSheet();
        });

        // २. AI Planner / Budget Estimator बटन
        binding.aiPlannerBtn.setOnClickListener(v -> showTripBudgetEstimator());
    }
    private void showTripBudgetEstimator() {
        if (object == null) return;

        double packagePrice = object.getPrice();
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_budget_estimator, null);
        builder.setView(view);

        EditText userBudgetInput = view.findViewById(R.id.userBudgetInput);
        TextView suggestionTxt = view.findViewById(R.id.suggestionTxt);
        TextView analysisTxt = view.findViewById(R.id.analysisTxt);
        TextView totalTxt = view.findViewById(R.id.totalBudgetTxt);
        ProgressBar budgetBar = view.findViewById(R.id.budgetStrengthBar);
        LinearLayout resultLayout = view.findViewById(R.id.resultLayout);

        double recommendedExtra = (packagePrice * 0.12);
        totalTxt.setText("Note: Hotel & Sightseeing included.\nRecommended Pocket Money: ₹" + Math.round(recommendedExtra));

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        view.findViewById(R.id.checkBudgetBtn).setOnClickListener(v -> {
            String input = userBudgetInput.getText().toString().trim();
            if (input.isEmpty()) {
                userBudgetInput.setError("Enter amount!");
                return;
            }

            try {
                double userCash = Double.parseDouble(input);
                resultLayout.setVisibility(View.VISIBLE);
                int score = (int) ((userCash / recommendedExtra) * 100);
                budgetBar.setProgress(Math.min(score, 100));

                double food = userCash * 0.60;
                double shopping = userCash * 0.30;
                double emergency = userCash * 0.10;

                String breakdown = "✅ Hotel & Sightseeing Included!\n\n" +
                        "📊 Spending Plan for your Pocket Money:\n" +
                        "• 🍴 Extra Meals & Drinks: ₹" + Math.round(food) + "\n" +
                        "• 🛍️ Gifts & Shopping: ₹" + Math.round(shopping) + "\n" +
                        "• 🆘 Emergency Fund: ₹" + Math.round(emergency);

                analysisTxt.setText(breakdown);

                if (score < 50) {
                    suggestionTxt.setText("🟠 Budget Traveler");
                    suggestionTxt.setTextColor(Color.parseColor("#E65100"));
                } else if (score < 90) {
                    suggestionTxt.setText("🟢 Comfort Traveler");
                    suggestionTxt.setTextColor(Color.parseColor("#2E7D32"));
                } else {
                    suggestionTxt.setText("💎 Premium Traveler");
                    suggestionTxt.setTextColor(Color.parseColor("#1565C0"));
                }
            } catch (Exception e) {
                Toast.makeText(this, "Invalid entry", Toast.LENGTH_SHORT).show();
            }
        });

        view.findViewById(R.id.closeBtn).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showBookingBottomSheet() {
        bookingSheet = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        BookingSummaryBottomsheetBinding sheetBinding = BookingSummaryBottomsheetBinding.inflate(getLayoutInflater());
        bookingSheet.setContentView(sheetBinding.getRoot());

        updatePriceDetails(sheetBinding);
        setupTransportLogic(sheetBinding);

        String[] points = {"Swargate (9:00 PM)", "Wakad (10:00 PM)", "Katraj (8:30 PM)"};
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, points);
        sheetBinding.pickupSpinner.setAdapter(adapter);

        sheetBinding.dateSelectorTxt.setOnClickListener(v -> {

            ArrayList<String> availableDates = object.getAvailableDates();

            if (availableDates != null && !availableDates.isEmpty()) {

                String[] datesArray = availableDates.toArray(new String[0]);


                new AlertDialog.Builder(DetailActivity.this)
                        .setTitle("Select Trip Batch Date")
                        .setItems(datesArray, (dialog, which) -> {

                            selectedDate = datesArray[which];
                            sheetBinding.dateSelectorTxt.setText("Selected Date: " + selectedDate);
                            sheetBinding.dateSelectorTxt.setTextColor(Color.BLACK);

                            try {
                                sheetBinding.dateSelectorTxt.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_check_circle, 0);
                            } catch (Exception e) {

                                sheetBinding.dateSelectorTxt.setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.checkbox_on_background, 0);
                            }
                        })
                        .show();
            } else {

                Toast.makeText(this, "No specific dates available. Please contact guide.", Toast.LENGTH_LONG).show();
            }
        });

        sheetBinding.plusBtn.setOnClickListener(v -> {
            personCount++;
            updatePriceDetails(sheetBinding);
            if (travelMode.equals("Bus")) initSeatGrid(sheetBinding);
        });

        sheetBinding.minusBtn.setOnClickListener(v -> {
            if (personCount > 1) {
                personCount--;
                updatePriceDetails(sheetBinding);
                if (travelMode.equals("Bus")) initSeatGrid(sheetBinding);
            }
        });

        sheetBinding.proceedToPayBtn.setOnClickListener(v -> {
            if (selectedDate.isEmpty()) {
                Toast.makeText(this, "Select an available date first!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (travelMode.equals("Bus") && selectedSeatsNames.size() < personCount) {
                Toast.makeText(this, "Please select all " + personCount + " seats", Toast.LENGTH_SHORT).show();
                return;
            }
            selectedPickupPoint = sheetBinding.pickupSpinner.getSelectedItem().toString();
            showPhoneInputDialog();
            bookingSheet.dismiss();
        });

        bookingSheet.show();
    }

    private void setupTransportLogic(BookingSummaryBottomsheetBinding sheet) {
        sheet.transportGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.modeBus) {
                travelMode = "Bus";
                sheet.busDetailsLayout.setVisibility(View.VISIBLE);
                sheet.vehicleInfoTxt.setText("Vehicle: Force Urbania AC Sleeper (2+1 Layout)");
                sheet.infoNoteTxt.setText("Note: Group departure from pickup point.");
                transportExtra = 1000 * personCount;
                initSeatGrid(sheet);
            } else if (checkedId == R.id.modeCar) {
                travelMode = "Car";
                sheet.busDetailsLayout.setVisibility(View.GONE);
                transportExtra = 5000;
                selectedSeatsNames.clear();
                seatExtra = 0;
            } else {
                travelMode = "Self-Arrive";
                sheet.busDetailsLayout.setVisibility(View.GONE);
                transportExtra = 0;
                selectedSeatsNames.clear();
                seatExtra = 0;
            }
            updatePriceDetails(sheet);
        });
    }

    private void initSeatGrid(BookingSummaryBottomsheetBinding sheet) {
        ArrayList<SeatModel> seats = new ArrayList<>();
        selectedSeatsNames.clear();
        seatExtra = 0;

        databaseReference.child("Seats").child(object.getKey()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                seats.clear();
                for (int i = 1; i <= 32; i++) {
                    String sName = "S" + i;
                    int status = 0;
                    boolean isWindow = (i % 3 == 1 || i % 3 == 0);
                    if (snapshot.hasChild(sName)) {
                        Integer dbStatus = snapshot.child(sName).child("status").getValue(Integer.class);
                        if (dbStatus != null) status = dbStatus;
                    }
                    seats.add(new SeatModel(sName, status, isWindow));
                    if (i % 3 == 2) seats.add(new SeatModel("aisle", 0, false));
                }

                sheet.seatRecyclerView.setLayoutManager(new GridLayoutManager(DetailActivity.this, 4));
                SeatAdapter seatAdapter = new SeatAdapter(seats, personCount, (seat, isSelected) -> {
                    if (isSelected) {
                        selectedSeatsNames.add(seat.getName());
                        if (seat.isWindow()) seatExtra += 200;
                    } else {
                        selectedSeatsNames.remove(seat.getName());
                        if (seat.isWindow()) seatExtra -= 200;
                    }
                    sheet.selectedSeatsTxt.setText("Selected (" + selectedSeatsNames.size() + "/" + personCount + "): " + selectedSeatsNames.toString());
                    updatePriceDetails(sheet);
                });
                sheet.seatRecyclerView.setAdapter(seatAdapter);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updatePriceDetails(BookingSummaryBottomsheetBinding sheet) {
        double basePrice = object.getPrice() * personCount;
        totalPrice = (basePrice + transportExtra + seatExtra) * 1.10;
        sheet.personCountTxt.setText(String.valueOf(personCount));
        sheet.totalPriceTxt.setText(String.format("Total: ₹%,.0f", totalPrice));
        sheet.proceedToPayBtn.setVisibility(View.VISIBLE);

        if (travelMode.equals("Bus")) {
            boolean isReady = (selectedSeatsNames.size() == personCount);
            sheet.proceedToPayBtn.setEnabled(isReady);
            sheet.proceedToPayBtn.setAlpha(isReady ? 1.0f : 0.5f);
            if (isReady) {
                sheet.proceedToPayBtn.setText("Proceed to Pay ₹" + Math.round(totalPrice));
            } else {
                int left = personCount - selectedSeatsNames.size();
                sheet.proceedToPayBtn.setText("Select " + left + " More Seats");
            }
        } else {
            sheet.proceedToPayBtn.setEnabled(true);
            sheet.proceedToPayBtn.setAlpha(1.0f);
            sheet.proceedToPayBtn.setText("Proceed to Pay");
        }
    }

    private void showPhoneInputDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("📞 Contact Details");
        builder.setMessage("Enter your 10-digit number for trip updates:");
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_PHONE);
        input.setHint("98XXXXXXXX");
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(50, 30, 50, 0);
        input.setLayoutParams(lp);
        container.addView(input);
        builder.setView(container);
        builder.setPositiveButton("PAY NOW", (dialog, which) -> {
            String phone = input.getText().toString().trim();
            if (phone.length() == 10) {
                selectedUserPhone = phone;
                startPayment();
            } else {
                Toast.makeText(this, "Please enter valid 10-digit number", Toast.LENGTH_SHORT).show();
                showPhoneInputDialog();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void startPayment() {
        Checkout checkout = new Checkout();
        checkout.setKeyID("rzp_test_SDaFABKC6Ae6PP");
        try {
            JSONObject options = new JSONObject();
            options.put("name", "ExploreWorld");
            options.put("description", "Booking for " + object.getTitle());
            options.put("currency", "INR");
            options.put("amount", Math.round(totalPrice * 100));
            JSONObject prefill = new JSONObject();
            prefill.put("contact", selectedUserPhone);
            options.put("prefill", prefill);
            checkout.open(this, options);
        } catch (Exception e) {
            Toast.makeText(this, "Payment Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onPaymentSuccess(String razorpayId) {
        try {
            String id = databaseReference.child("Bookings").push().getKey();
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            String userName = (currentUser != null) ? currentUser.getEmail().split("@")[0] : "Guest";

            BookingModel booking = new BookingModel();
            booking.setId(id);
            booking.setUserId(FirebaseAuth.getInstance().getUid());
            booking.setUserName(userName);
            booking.setUserPhone(selectedUserPhone);
            booking.setTitle(object.getTitle());
            booking.setDate(selectedDate);
            booking.setPersonCount(String.valueOf(personCount));
            booking.setTotalAmount(totalPrice);
            booking.setStatus("Confirmed");
            booking.setPicPath((object.getPic() != null && !object.getPic().isEmpty()) ? object.getPic().get(0) : "");
            booking.setTravelMode(travelMode);
            booking.setPickupPoint(selectedPickupPoint);
            booking.setSelectedSeats(selectedSeatsNames.toString());
            booking.setPackageKey(object.getKey());
            booking.setPaymentStatus("Paid");
            booking.setTimestamp(System.currentTimeMillis());

            databaseReference.child("Bookings").child(id).setValue(booking).addOnSuccessListener(aVoid -> {
                if (travelMode.equals("Bus") && object.getKey() != null) {
                    for (String seatName : selectedSeatsNames) {
                        databaseReference.child("Seats").child(object.getKey()).child(seatName).child("status").setValue(2);
                    }
                }
                updatePackageSlots();
                showSuccessDialog(booking);
            });
        } catch (Exception e) {
            Log.e("DetailActivity", "Booking Error: " + e.getMessage());
        }
    }

    @Override public void onPaymentError(int i, String s) { Toast.makeText(this, "Payment Failed: " + s, Toast.LENGTH_SHORT).show(); }

    private void updatePackageSlots() {
        databaseReference.child("Popular").child(object.getKey()).child("slots")
                .runTransaction(new Transaction.Handler() {
                    @NonNull
                    @Override
                    public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                        Integer current = currentData.getValue(Integer.class);
                        if (current != null && current > 0) currentData.setValue(current - 1);
                        return Transaction.success(currentData);
                    }
                    @Override public void onComplete(DatabaseError error, boolean committed, DataSnapshot snapshot) {}
                });
    }

    private void showSuccessDialog(BookingModel booking) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_booking_success, null);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        view.findViewById(R.id.viewTicketBtn).setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, TicketActivity.class).putExtra("booking", booking));
            finish();
        });
        dialog.show();
    }

    private void toggleWishlist() {
        boolean exists = false;
        int index = -1;
        for (int i = 0; i < wishlist.size(); i++) {
            if (wishlist.get(i).getTitle().equals(object.getTitle())) {
                exists = true;
                index = i;
                break;
            }
        }
        if (exists) {
            wishlist.remove(index);
            binding.favBtn.setImageResource(R.drawable.ic_heart_outline);
            binding.favBtn.setColorFilter(null);
        } else {
            wishlist.add(object);
            binding.favBtn.setImageResource(R.drawable.ic_heart_filled);
            binding.favBtn.setColorFilter(Color.RED);
        }
        sharedPreferences.edit().putString("wishlist_data", new Gson().toJson(wishlist)).apply();
    }

    private void loadWishlist() {
        String json = sharedPreferences.getString("wishlist_data", null);
        if (json != null) wishlist = new Gson().fromJson(json, new TypeToken<ArrayList<ItemModel>>() {}.getType());
    }

    private void checkIsFavorite() {
        for (ItemModel item : wishlist) {
            if (item.getTitle().equals(object.getTitle())) {
                binding.favBtn.setImageResource(R.drawable.ic_heart_filled);
                binding.favBtn.setColorFilter(Color.RED);
                return;
            }
        }
    }

    private void initList() {
        if (object.getPic() != null && !object.getPic().isEmpty()) {
            Glide.with(this).load(object.getPic().get(0)).into(binding.pic);
            binding.picList.setAdapter(new PicListAdapter(object.getPic(), binding.pic));
            binding.picList.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        }
    }
}