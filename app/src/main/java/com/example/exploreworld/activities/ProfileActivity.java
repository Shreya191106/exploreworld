package com.example.exploreworld.activities;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.exploreworld.databinding.ActivityProfileBinding;
import com.example.exploreworld.domain.UserModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.Calendar;
import java.util.HashMap;

public class ProfileActivity extends AppCompatActivity {
    private ActivityProfileBinding binding;
    private DatabaseReference userRef;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String userId = FirebaseAuth.getInstance().getUid();
        if (userId == null) {
            finish();
            return;
        }

        userRef = FirebaseDatabase.getInstance().getReference("Users").child(userId);

        setupUI();
        setFieldsEditable(false);
        loadUserData();
        loadWalletBalance();

        // ✅ ॲडमिन चेक करण्यासाठी फंक्शन कॉल
        checkAdminAccess();
    }

    // ✅ फक्त ॲडमिनलाच बटन दिसेल असे लॉजिक
    private void checkAdminAccess() {
        binding.adminBtn.setVisibility(View.GONE);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        String userEmail = user.getEmail();

        if (userEmail != null && userEmail.equalsIgnoreCase("exploreworld708@gmail.com")) {
            binding.adminBtn.setVisibility(View.VISIBLE);
        }

        binding.adminBtn.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, AdminDashboardActivity.class);
            startActivity(intent);
        });
    }

    private void loadWalletBalance() {
        String userId = FirebaseAuth.getInstance().getUid();
        if (userId == null) return;

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Users").child(userId);
        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists() && snapshot.hasChild("walletBalance")) {
                    Long balance = snapshot.child("walletBalance").getValue(Long.class);
                    // Ithe "$" ऐवजी "₹" kela aahe
                    binding.walletBalanceTxt.setText("₹" + (balance != null ? balance : 0));
                } else {
                    // Ithe pan badal kela
                    binding.walletBalanceTxt.setText("₹0");
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
    private void setupUI() {
        binding.backBtn.setOnClickListener(v -> finish());

        binding.editBtn.setOnClickListener(v -> {
            isEditMode = !isEditMode;
            if (isEditMode) {
                setFieldsEditable(true);
                binding.editBtn.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
                binding.editName.requestFocus();
                showKeyboard();
            } else {
                setFieldsEditable(false);
                binding.editBtn.setImageResource(android.R.drawable.ic_menu_edit);
                hideKeyboard();
                loadUserData();
            }
        });

        binding.editDOB.setOnClickListener(v -> {
            if (!isEditMode) return;
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                binding.editDOB.setText(dayOfMonth + "/" + (month + 1) + "/" + year);
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        binding.editGender.setOnClickListener(v -> {
            if (!isEditMode) return;
            String[] genders = {"Male", "Female", "Other"};
            new AlertDialog.Builder(this)
                    .setTitle("Select Gender")
                    .setItems(genders, (dialog, which) -> binding.editGender.setText(genders[which]))
                    .show();
        });

        binding.saveBtn.setOnClickListener(v -> saveProfile());
        binding.logoutBtn.setOnClickListener(v -> showLogoutDialog());
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout from ExploreWorld?")
                .setPositiveButton("Logout", (dialog, which) -> {

                    // १. Firebase मधून साइन आउट करा
                    FirebaseAuth.getInstance().signOut();

                    // २. थेट LoginActivity साठी Intent तयार करा
                    Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);

                    // ३. प्रोफेशनल फ्लॅग्स:
                    // FLAG_ACTIVITY_NEW_TASK आणि FLAG_ACTIVITY_CLEAR_TASK एकाच वेळी वापरल्यास
                    // जुन्या सर्व अ‍ॅक्टिव्हिटीज मेमरीमधून निघून जातात आणि युजर थेट लॉगिनवर जातो.
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP |
                            Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK);

                    startActivity(intent);

                    // ४. अ‍ॅप 'बंद' वाटू नये म्हणून finishAffinity() वापरा
                    // हे सध्याच्या टास्कमधील सर्व अ‍ॅक्टिव्हिटीज पूर्णपणे आणि सुरळीत बंद करते.
                    finishAffinity();

                    Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setFieldsEditable(boolean canEdit) {
        binding.editName.setEnabled(canEdit);
        binding.editContactEmail.setEnabled(canEdit);
        binding.editDOB.setEnabled(canEdit);
        binding.editGender.setEnabled(canEdit);
        binding.editNationality.setEnabled(canEdit);
        binding.saveBtn.setVisibility(canEdit ? View.VISIBLE : View.GONE);
    }

    private void saveProfile() {
        String name = binding.editName.getText().toString().trim();
        if (name.isEmpty()) {
            binding.editName.setError("Name is required");
            return;
        }

        binding.saveBtn.setEnabled(false);
        binding.saveBtn.setText("Updating...");

        HashMap<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("dob", binding.editDOB.getText().toString());
        map.put("gender", binding.editGender.getText().toString());
        map.put("nationality", binding.editNationality.getText().toString());
        map.put("contactEmail", binding.editContactEmail.getText().toString());

        userRef.updateChildren(map).addOnSuccessListener(unused -> {
            Toast.makeText(this, "Profile Updated Successfully!", Toast.LENGTH_SHORT).show();
            isEditMode = false;
            setFieldsEditable(false);
            binding.editBtn.setImageResource(android.R.drawable.ic_menu_edit);
            binding.saveBtn.setEnabled(true);
            binding.saveBtn.setText("SAVE CHANGES");
            hideKeyboard();
            updateAvatar(name);
        }).addOnFailureListener(e -> {
            binding.saveBtn.setEnabled(true);
            binding.saveBtn.setText("SAVE CHANGES");
            Toast.makeText(this, "Update Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void loadUserData() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    UserModel user = snapshot.getValue(UserModel.class);
                    if (user != null) {
                        binding.editName.setText(user.getName());
                        binding.editDOB.setText(user.getDob());
                        binding.editGender.setText(user.getGender());
                        binding.editNationality.setText(user.getNationality());
                        binding.editContactEmail.setText(user.getContactEmail());
                        updateAvatar(user.getName());
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ProfileActivity.this, "Error loading data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateAvatar(String name) {
        if (name != null && !name.isEmpty()) {
            binding.nameLetterTxt.setText(String.valueOf(name.charAt(0)).toUpperCase());
        }
    }

    private void showKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(binding.editName, InputMethodManager.SHOW_IMPLICIT);
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }
}