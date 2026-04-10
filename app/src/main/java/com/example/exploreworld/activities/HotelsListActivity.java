package com.example.exploreworld.activities;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.exploreworld.adapters.PopularAdapter;
import com.example.exploreworld.databinding.ActivityHotelsListBinding;
import com.example.exploreworld.domain.ItemModel;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query; // ✅ योग्य Query इम्पोर्ट
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class HotelsListActivity extends AppCompatActivity {
    ActivityHotelsListBinding binding;
    ArrayList<ItemModel> hotelList = new ArrayList<>();
    PopularAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHotelsListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // RecyclerView Setup
        binding.hotelsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PopularAdapter(hotelList);
        binding.hotelsRecyclerView.setAdapter(adapter);

        loadHotels();

        // बॅक बटनसाठी (पर्यायी - जर तुमच्या लेआउटमध्ये असेल तर)
        if (binding.backBtn != null) {
            binding.backBtn.setOnClickListener(v -> finish());
        }
    }

    private void loadHotels() {
        // Firebase मधील 'Popular' नोडचा रेफरन्स
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Popular");

        // ✅ फक्त 'hotel' टाईपचे आयटम फिल्टर करा
        Query query = ref.orderByChild("type").equalTo("hotel");

        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                hotelList.clear();
                if (snapshot.exists()) {
                    for (DataSnapshot data : snapshot.getChildren()) {
                        ItemModel model = data.getValue(ItemModel.class);
                        if (model != null) {
                            hotelList.add(model);
                        }
                    }
                    adapter.notifyDataSetChanged(); // अडॅप्टर अपडेट करा
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // एरर हँडलिंग इथे करू शकता
            }
        });
    }
}