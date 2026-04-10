package com.example.exploreworld.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.Window;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.exploreworld.adapters.PopularAdapter;
import com.example.exploreworld.databinding.ActivityWishListBinding;
import com.example.exploreworld.domain.ItemModel;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;

public class WishListActivity extends AppCompatActivity {
    private ActivityWishListBinding binding;
    private SharedPreferences sharedPreferences;
    private PopularAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ✅ Shared Element Transition साठी परवानगी
        getWindow().requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);
        // डिटेल स्क्रीनवरून परत येताना ॲनिमेशन स्मूथ दिसावे म्हणून
        supportPostponeEnterTransition();

        binding = ActivityWishListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sharedPreferences = getSharedPreferences("WishlistPrefs", MODE_PRIVATE);

        initView();
        loadWishlist();

        // लेआउट पूर्ण लोड झाल्यावर ट्रान्झिशन सुरू करा
        binding.getRoot().post(this::supportStartPostponedEnterTransition);
    }

    private void initView() {
        // ✅ बॅक बटण - finishAfterTransition मुळे ॲनिमेशन स्मूथ होते
        binding.backBtn.setOnClickListener(v -> finishAfterTransition());

        binding.wishlistRecyclerView.setLayoutManager(new LinearLayoutManager(this));
    }

    private void loadWishlist() {
        String json = sharedPreferences.getString("wishlist_data", null);

        if (json != null && !json.isEmpty()) {
            try {
                Type type = new TypeToken<ArrayList<ItemModel>>() {}.getType();
                ArrayList<ItemModel> wishlistItems = new Gson().fromJson(json, type);

                if (wishlistItems != null && !wishlistItems.isEmpty()) {
                    binding.emptyLayout.setVisibility(View.GONE);
                    binding.wishlistRecyclerView.setVisibility(View.VISIBLE);

                    // ✅ अडॅप्टर सेट करणे
                    adapter = new PopularAdapter(wishlistItems);
                    binding.wishlistRecyclerView.setAdapter(adapter);
                } else {
                    showEmptyState();
                }
            } catch (Exception e) {
                showEmptyState();
            }
        } else {
            showEmptyState();
        }
    }

    private void showEmptyState() {
        binding.emptyLayout.setVisibility(View.VISIBLE);
        binding.wishlistRecyclerView.setVisibility(View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // डिटेल स्क्रीनवर जाऊन Unlike केल्यास लिस्ट इथून रिफ्रेश होईल
        loadWishlist();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        // प्रोफेशनल बॅक ॲनिमेशनसाठी
        finishAfterTransition();
    }
}