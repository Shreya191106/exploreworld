package com.example.exploreworld.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log; // ✅ Log वापरण्यासाठी हा इम्पॉर्ट गरजेचा आहे
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.exploreworld.databinding.ActivitySignupBinding;
import com.example.exploreworld.domain.UserModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SignupActivity extends AppCompatActivity {
    private ActivitySignupBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();

        binding.signupBtn.setOnClickListener(v -> {
            String name = binding.nameEt.getText().toString().trim();
            String email = binding.emailEt.getText().toString().trim();
            String phone = binding.phoneEt.getText().toString().trim();
            String pass = binding.passEt.getText().toString().trim();

            if (name.isEmpty() || email.isEmpty() || phone.length() < 10 || pass.length() < 6) {
                Toast.makeText(this, "Please fill all details correctly (Phone min 10 digits)", Toast.LENGTH_SHORT).show();
                return;
            }

            mAuth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    FirebaseUser firebaseUser = mAuth.getCurrentUser();
                    if (firebaseUser != null) {
                        UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                .setDisplayName(name)
                                .build();
                        firebaseUser.updateProfile(profileUpdates);
                        saveUserToDatabase(firebaseUser.getUid(), name, email, phone);
                    }
                } else {
                    Toast.makeText(this, "Error: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        });

        binding.loginTxt.setOnClickListener(v -> finish());
    }

    private void saveUserToDatabase(String uid, String name, String email, String phone) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        String currentDate = sdf.format(new Date());

        UserModel userModel = new UserModel();
        userModel.setUid(uid);
        userModel.setName(name);
        userModel.setEmail(email);
        userModel.setPhone(phone);
        userModel.setJoiningDate(currentDate);
        userModel.setTotalTrips(0);
        userModel.setStatus("active");
        userModel.setWalletBalance(0L);


        database.getReference("Users").child(uid).setValue(userModel)
                .addOnSuccessListener(aVoid -> {

                    Log.d("SIGNUP", "User successfully saved to database node!");
                    Toast.makeText(SignupActivity.this, "Registration Successful!", Toast.LENGTH_SHORT).show();


                    startActivity(new Intent(SignupActivity.this, IntroActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> {

                    Log.e("SIGNUP", "Failed to save user in database: " + e.getMessage());
                    Toast.makeText(SignupActivity.this, "Database Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}