package com.example.exploreworld.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.exploreworld.adapters.UserAdapter;
import com.example.exploreworld.databinding.ActivityAdminUserBinding;
import com.example.exploreworld.domain.UserModel;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class AdminUserActivity extends AppCompatActivity {
    private ActivityAdminUserBinding binding;
    private DatabaseReference userRef;
    private ArrayList<UserModel> userList = new ArrayList<>();
    private UserAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminUserBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        userRef = FirebaseDatabase.getInstance().getReference("Users");

        setupRecyclerView();
        setupSearchBar();

        binding.backBtn.setOnClickListener(v -> finish());

        loadUsers();
    }

    private void setupRecyclerView() {
        binding.userRecycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserAdapter(userList);
        binding.userRecycler.setAdapter(adapter);
    }

    private void setupSearchBar() {
        binding.searchEdit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // युजर जसा अक्षर टाईप करेल तसा फिल्टर कॉल होईल
                filterUsers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadUsers() {
        binding.progressBar.setVisibility(View.VISIBLE);
        userRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userList.clear();
                if (snapshot.exists()) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        UserModel user = ds.getValue(UserModel.class);
                        if (user != null) {
                            user.setUid(ds.getKey());
                            userList.add(user);
                        }
                    }
                }

                binding.userCountTxt.setText("Active Community: " + userList.size() + " Users");

                // सुरुवातीला लिस्ट रिकामी असेल तर 'No Registered Users' दाखवा
                if (userList.isEmpty()) {
                    binding.noDataTxt.setVisibility(View.VISIBLE);
                    binding.noDataTxt.setText("No Registered Users");
                    binding.userRecycler.setVisibility(View.GONE);
                } else {
                    binding.noDataTxt.setVisibility(View.GONE);
                    binding.userRecycler.setVisibility(View.VISIBLE);
                }

                adapter.notifyDataSetChanged();
                binding.progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(AdminUserActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ✅ सुधारित फिल्टर फंक्शन (Null Safety आणि योग्य मेसेजसह)
    private void filterUsers(String text) {
        String query = text.toLowerCase().trim();
        ArrayList<UserModel> filtered = new ArrayList<>();

        for (UserModel u : userList) {
            // १. युजरचे नाव आणि ईमेल मिळवा (null चेकसह)
            String name = (u.getName() != null) ? u.getName().toLowerCase() : "";
            String email = (u.getEmail() != null) ? u.getEmail().toLowerCase() : "";

            // २. जर नाव किंवा ईमेलमध्ये सर्च शब्द असेल तर लिस्टमध्ये ॲड करा
            if (name.contains(query) || email.contains(query)) {
                filtered.add(u);
            }
        }

        if (adapter != null) {
            // ३. अडॅप्टरला नवीन फिल्टर केलेली लिस्ट पाठवा
            adapter.updateList(filtered);

            // ४. UI अपडेट करणे (डेटा नसेल तर योग्य मेसेज दाखवणे)
            if (filtered.isEmpty() && !query.isEmpty()) {
                // सर्च रिझल्ट मिळाला नाही
                binding.noDataTxt.setVisibility(View.VISIBLE);
                binding.noDataTxt.setText("No user found for '" + text + "'");
                binding.userRecycler.setVisibility(View.GONE);
            } else if (filtered.isEmpty() && query.isEmpty()) {
                // लिस्ट मुळातच रिकामी आहे
                binding.noDataTxt.setVisibility(View.VISIBLE);
                binding.noDataTxt.setText("No Registered Users");
                binding.userRecycler.setVisibility(View.GONE);
            } else {
                // रिझल्ट सापडला
                binding.noDataTxt.setVisibility(View.GONE);
                binding.userRecycler.setVisibility(View.VISIBLE);
            }
        }
    }
}