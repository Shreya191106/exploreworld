package com.example.exploreworld.activities;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.exploreworld.R;
import com.example.exploreworld.adapters.CategoryAdapters;
import com.example.exploreworld.adapters.PopularAdapter;
import com.example.exploreworld.databinding.ActivityMainBinding;
import com.example.exploreworld.domain.BookingModel;
import com.example.exploreworld.domain.CategoryModel;
import com.example.exploreworld.domain.ItemModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private FirebaseDatabase database;
    private ArrayList<ItemModel> fullList = new ArrayList<>();
    private PopularAdapter popularAdapter;
    private ValueEventListener statusListener;
    private DatabaseReference userRef;

    private final ActivityResultLauncher<Intent> voiceLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    ArrayList<String> spokenText = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (spokenText != null && !spokenText.isEmpty()) {
                        String voiceQuery = spokenText.get(0);
                        binding.editTextText.setText(voiceQuery);
                        filter(voiceQuery);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);

        // लॉगिन चेक
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            goToLogin();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        database = FirebaseDatabase.getInstance();

        // MainActivity.java -> onCreate()
        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("all_users");

        checkUserStatus(); // ✅ रिअल-टाइम ब्लॉक चेक
        setupSearchBar();
        setupBottomMenu();
        setupBackNavigation();
        checkInternetAndLoadData();
        listenForAdminNotifications();

        if (binding.viewAllFavs != null) {
            binding.viewAllFavs.setOnClickListener(v ->
                    startActivity(new Intent(MainActivity.this, AllPopularActivity.class)));
        }

        setupAdminModeLogic();
    }

    // ✅ १. रिअल-टाइम युजर स्टेटस चेक (Block/Unblock लॉजिक)
    private void checkUserStatus() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            if ("exploreworld708@gmail.com".equalsIgnoreCase(user.getEmail())) return;

            userRef = database.getReference("Users").child(user.getUid());
            statusListener = new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (isFinishing()) return;
                    if (snapshot.exists()) {
                        String status = snapshot.child("status").getValue(String.class);
                        if ("blocked".equalsIgnoreCase(status)) {
                            forceLogout("Your account is suspended by Admin. Contact support.");
                        }
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            };
            userRef.addValueEventListener(statusListener);
        }
    }

    private void forceLogout(String message) {
        if (userRef != null && statusListener != null) {
            userRef.removeEventListener(statusListener);
        }
        FirebaseAuth.getInstance().signOut();
        Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finishAffinity(); // ✅ अ‍ॅप पूर्णपणे 'Clean' लॉगआउट करण्यासाठी
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupBottomMenu() {
        binding.bottomMenu.setItemSelected(R.id.home, true);
        binding.bottomMenu.setOnItemSelectedListener(id -> {
            if (id == R.id.home) {
                filter("");
                binding.noResultsLayout.setVisibility(View.GONE);
                binding.recyclerViewPopular.setVisibility(View.VISIBLE);
            } else if (id == R.id.search) {
                startSmartExplorerWizard();
            } else if (id == R.id.bookmark) {
                startActivity(new Intent(MainActivity.this, WishListActivity.class));
            } else if (id == R.id.cart) {
                startActivity(new Intent(MainActivity.this, MyBookingsActivity.class));
            } else if (id == R.id.profile) {
                startActivity(new Intent(MainActivity.this, ProfileActivity.class));
            }
        });
    }

    private void startSmartExplorerWizard() {
        String[] options = {"🏖️ Beaches", "⛰️ Mountains", "🌿 Nature & Greenery", "🏛️ Historical Places", "☁️ Search by Weather"};
        new AlertDialog.Builder(this)
                .setTitle("Step 1: Choose your interest")
                .setItems(options, (dialog, which) -> {
                    if (which == 4) {
                        askWeatherForWizard("");
                    } else {
                        String selectedCategory = (which == 0) ? "beach" : (which == 1) ? "mountain" : (which == 2) ? "nature" : "history";
                        askBudgetForWizard(selectedCategory, "");
                    }
                }).show();
    }

    private void askWeatherForWizard(String category) {
        String[] weatherOptions = {"❄️ Cold/Snow", "☀️ Sunny", "☁️ Pleasant Weather"};
        new AlertDialog.Builder(this)
                .setTitle("Step 2: Track preferred weather")
                .setItems(weatherOptions, (dialog, which) -> {
                    String weather = (which == 0) ? "snow" : (which == 1) ? "sunny" : "hill";
                    askBudgetForWizard(category, weather);
                }).show();
    }

    private void askBudgetForWizard(String category, String weather) {
        String[] budgets = {"💰 Under ₹5,000", "💳 ₹5,000 - ₹20,000", "💎 Above ₹20,000"};
        new AlertDialog.Builder(this)
                .setTitle("Final Step: Select Your Budget")
                .setItems(budgets, (dialog, which) -> {
                    int limit = (which == 0) ? 5000 : (which == 1) ? 20000 : 999999;
                    performSmartFilter(category, limit, weather);
                }).show();
    }

    private void performSmartFilter(String category, int budget, String weather) {
        ArrayList<ItemModel> resultList = new ArrayList<>();
        for (ItemModel item : fullList) {
            String desc = item.getDescription().toLowerCase();
            String title = item.getTitle().toLowerCase();
            String type = item.getType().toLowerCase();
            double price = item.getPrice();

            boolean isWithinBudget = (budget == 5000) ? (price <= 5000) :
                    (budget == 20000) ? (price > 5000 && price <= 20000) :
                            (budget == 999999) ? (price > 20000) : true;

            boolean matchesCategory = false;
            if (category == null || category.isEmpty()) matchesCategory = true;
            else {
                String selected = category.toLowerCase();
                if (selected.contains("mountain")) matchesCategory = type.contains("mountain") || type.contains("hill") || desc.contains("hill");
                else if (selected.contains("nature")) matchesCategory = type.contains("nature") || desc.contains("forest") || desc.contains("lake");
                else if (selected.contains("history")) matchesCategory = type.contains("history") || title.contains("fort") || desc.contains("ancient");
                else if (selected.contains("beach")) matchesCategory = type.contains("beach") || desc.contains("sea");
                else matchesCategory = type.contains(selected) || title.contains(selected);
            }

            boolean matchesWeather = true;
            if (weather != null && !weather.isEmpty()) {
                String w = weather.toLowerCase();
                matchesWeather = desc.contains(w) || title.contains(w) || type.contains(w);
            }

            if (isWithinBudget && matchesCategory && matchesWeather) resultList.add(item);
        }

        if (popularAdapter != null) {
            popularAdapter.updateList(resultList);
            binding.noResultsLayout.setVisibility(resultList.isEmpty() ? View.VISIBLE : View.GONE);
            binding.recyclerViewPopular.setVisibility(resultList.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private void listenForAdminNotifications() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || "exploreworld708@gmail.com".equalsIgnoreCase(user.getEmail())) return;

        database.getReference("Bookings").orderByChild("userId").equalTo(user.getUid())
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("d/M/yyyy", java.util.Locale.getDefault());
                        String todayDate = sdf.format(new java.util.Date());
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            BookingModel b = ds.getValue(BookingModel.class);
                            if (b != null && "Confirmed".equalsIgnoreCase(b.getStatus()) && todayDate.equals(b.getDate())) {
                                startEmergencyListener();
                                break;
                            }
                        }
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void startEmergencyListener() {
        database.getReference("GlobalNotifications").limitToLast(1)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            for (DataSnapshot ds : snapshot.getChildren()) {
                                String msgId = ds.getKey();
                                String message = ds.getValue(String.class);
                                android.content.SharedPreferences pref = getSharedPreferences("NotiPrefs", MODE_PRIVATE);
                                if (msgId != null && !msgId.equals(pref.getString("last_msg_id", ""))) {
                                    if (!isFinishing()) {
                                        new AlertDialog.Builder(MainActivity.this)
                                                .setTitle("🚨 EMERGENCY ALERT").setMessage(message)
                                                .setPositiveButton("I UNDERSTOOD", (d, w) -> pref.edit().putString("last_msg_id", msgId).apply()).show();
                                    }
                                }
                            }
                        }
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    private void loadUserProfile() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            database.getReference("Users").child(user.getUid()).addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (binding == null) return;
                    String name = snapshot.child("name").getValue(String.class);
                    binding.profileImgMain.setVisibility(View.GONE);
                    binding.nameLetterMainTxt.setVisibility(View.VISIBLE);
                    if ("exploreworld708@gmail.com".equalsIgnoreCase(user.getEmail())) {
                        binding.hiTxt.setText("Hello Admin,");
                        binding.userNameTxt.setText("ExploreWorld Admin");
                        binding.nameLetterMainTxt.setText("A");
                    } else {
                        binding.hiTxt.setText("Hello,");
                        binding.userNameTxt.setText((name != null && !name.isEmpty()) ? name : "User");
                        binding.nameLetterMainTxt.setText((name != null && !name.isEmpty()) ? String.valueOf(name.charAt(0)).toUpperCase() : "U");
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void setupAdminModeLogic() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && "exploreworld708@gmail.com".equalsIgnoreCase(user.getEmail())) {
            binding.profileBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Admin Panel")
                    .setPositiveButton("Admin Dashboard", (d, w) -> startActivity(new Intent(this, AdminDashboardActivity.class)))
                    .setNegativeButton("My Profile", (d, w) -> startActivity(new Intent(this, ProfileActivity.class))).show());
        } else {
            binding.profileBtn.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        }
    }

    private void filter(String text) {
        ArrayList<ItemModel> filteredList = new ArrayList<>();
        String query = text.toLowerCase().trim();
        if (query.isEmpty()) filteredList = new ArrayList<>(fullList);
        else {
            for (ItemModel item : fullList) {
                if (item.getTitle().toLowerCase().contains(query) || item.getDescription().toLowerCase().contains(query)) filteredList.add(item);
            }
        }
        if (popularAdapter != null) popularAdapter.updateList(filteredList);
        binding.noResultsLayout.setVisibility(filteredList.isEmpty() && !query.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void setupSearchBar() {
        binding.editTextText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
        binding.mikeBtn.setOnClickListener(v -> {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            try { voiceLauncher.launch(intent); } catch (Exception e) {}
        });
    }

    private void initPopular() {
        binding.shimmerLayout.setVisibility(View.VISIBLE);
        database.getReference("Popular").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ArrayList<ItemModel> list = new ArrayList<>();
                fullList.clear();
                if (snapshot.exists()) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        ItemModel item = ds.getValue(ItemModel.class);
                        if (item != null) {
                            item.setKey(ds.getKey());
                            if (!"hotel".equalsIgnoreCase(item.getType())) list.add(item);
                        }
                    }
                    fullList = new ArrayList<>(list);
                    if (popularAdapter == null) {
                        popularAdapter = new PopularAdapter(list);
                        binding.recyclerViewPopular.setLayoutManager(new LinearLayoutManager(MainActivity.this));
                        binding.recyclerViewPopular.setAdapter(popularAdapter);
                    } else popularAdapter.updateList(list);
                }
                binding.shimmerLayout.setVisibility(View.GONE);
                binding.recyclerViewPopular.setVisibility(View.VISIBLE);
                loadUserProfile();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void initCategory() {
        database.getReference("Category").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ArrayList<CategoryModel> list = new ArrayList<>();
                if (snapshot.exists()) {
                    for (DataSnapshot ds : snapshot.getChildren()) list.add(ds.getValue(CategoryModel.class));
                    binding.recyclerViewCategory.setLayoutManager(new GridLayoutManager(MainActivity.this, 4));
                    binding.recyclerViewCategory.setAdapter(new CategoryAdapters(list));
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void checkInternetAndLoadData() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo net = cm != null ? cm.getActiveNetworkInfo() : null;
        if (net != null && net.isConnected()) {
            initCategory();
            initPopular();
        } else {
            new AlertDialog.Builder(this).setTitle("No Internet").setMessage("Check settings!").setPositiveButton("Retry", (d, w) -> checkInternetAndLoadData()).show();
        }
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (popularAdapter != null && fullList.size() != popularAdapter.getItemCount()) {
                    filter("");
                    binding.bottomMenu.setItemSelected(R.id.home, true);
                    binding.noResultsLayout.setVisibility(View.GONE);
                    binding.recyclerViewPopular.setVisibility(View.VISIBLE);
                } else {
                    finish();
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userRef != null && statusListener != null) {
            userRef.removeEventListener(statusListener);
        }
    }
}