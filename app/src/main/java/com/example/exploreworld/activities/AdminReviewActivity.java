package com.example.exploreworld.activities;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.exploreworld.adapters.ReviewAdapter;
import com.example.exploreworld.databinding.ActivityAdminReviewBinding;
import com.example.exploreworld.domain.ReviewModel;
import com.google.firebase.database.*;
import java.util.ArrayList;
import java.util.Collections;

public class AdminReviewActivity extends AppCompatActivity {
    private ActivityAdminReviewBinding binding;
    private String packageKey;
    private ArrayList<ReviewModel> list = new ArrayList<>();
    private ReviewAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminReviewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        packageKey = getIntent().getStringExtra("packageKey");
        String packageName = getIntent().getStringExtra("packageName");

        binding.titleTxt.setText("Reviews for: " + packageName);
        binding.backBtn.setOnClickListener(v -> finish());

        setupRecyclerView();
        loadReviews();
    }

    private void setupRecyclerView() {
        binding.reviewRecycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReviewAdapter(list);
        binding.reviewRecycler.setAdapter(adapter);
    }

    private void loadReviews() {
        if (packageKey == null) return;

        binding.progressBar.setVisibility(View.VISIBLE);
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Reviews").child(packageKey);

        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                list.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    ReviewModel model = ds.getValue(ReviewModel.class);
                    if (model != null) list.add(model);
                }

                // नवीन रिव्ह्यू वर दाखवण्यासाठी लिस्ट रिव्हर्स करा
                Collections.reverse(list);
                adapter.notifyDataSetChanged();

                binding.progressBar.setVisibility(View.GONE);
                if (list.isEmpty()) {
                    binding.noDataTxt.setVisibility(View.VISIBLE);
                } else {
                    binding.noDataTxt.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
            }
        });
    }
}