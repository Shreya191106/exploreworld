package com.example.exploreworld.activities;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.exploreworld.adapters.PopularAdapter;
import com.example.exploreworld.databinding.ActivityAllPopularBinding;
import com.example.exploreworld.domain.ItemModel;
import com.google.firebase.database.*;

import java.util.ArrayList;

public class AllPopularActivity extends AppCompatActivity {
    ActivityAllPopularBinding binding;
    FirebaseDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // ✅ ही ओळ डार्क मोडमध्ये सुद्धा ॲपला पांढऱ्या रंगात (Light Mode) ठेवेल
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

        super.onCreate(savedInstanceState);
        binding = ActivityAllPopularBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        database = FirebaseDatabase.getInstance();

        binding.backBtn.setOnClickListener(v -> finish());

        loadAllDestinations();
    }

    private void loadAllDestinations() {
        DatabaseReference myRef = database.getReference("Popular");

        myRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ArrayList<ItemModel> list = new ArrayList<>();
                if (snapshot.exists()) {
                    for (DataSnapshot issue : snapshot.getChildren()) {
                        list.add(issue.getValue(ItemModel.class));
                    }
                    binding.recyclerViewAll.setLayoutManager(new LinearLayoutManager(AllPopularActivity.this));
                    binding.recyclerViewAll.setAdapter(new PopularAdapter(list));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}