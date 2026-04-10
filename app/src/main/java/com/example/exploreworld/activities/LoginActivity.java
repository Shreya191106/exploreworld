package com.example.exploreworld.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.example.exploreworld.databinding.ActivityLoginBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();

        // ✅ १. Auto-login Check (आधीच लॉगिन असेल तर)
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            handleUserRedirection(currentUser.getEmail());
        }

        // २. लॉगिन बटन क्लिक
        binding.loginBtn.setOnClickListener(v -> {
            String email = binding.emailEt.getText().toString().trim();
            String pass = binding.passEt.getText().toString().trim();

            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            binding.progressBar.setVisibility(View.VISIBLE); // प्रोग्रेस बार दाखवा

            mAuth.signInWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
                binding.progressBar.setVisibility(View.GONE);
                if (task.isSuccessful()) {
                    FirebaseUser user = mAuth.getCurrentUser();
                    if (user != null) {
                        handleUserRedirection(user.getEmail());
                    }
                } else {
                    Toast.makeText(this, "Login Failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });

        binding.signupTxt.setOnClickListener(v -> startActivity(new Intent(this, SignupActivity.class)));

        binding.forgotPassTxt.setOnClickListener(v -> {
            String email = binding.emailEt.getText().toString().trim();
            if (!email.isEmpty()) {
                mAuth.sendPasswordResetEmail(email).addOnSuccessListener(aVoid ->
                        Toast.makeText(this, "Reset link sent!", Toast.LENGTH_SHORT).show());
            } else {
                Toast.makeText(this, "Enter email to reset password", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * ✅ रिअल-टाइम चेक: लॉगिन ईमेलनुसार ॲडमिन, युजर किंवा ब्लॉक स्टेटस तपासणे
     */
    private void handleUserRedirection(String email) {
        if (email == null) return;

        String loginEmail = email.toLowerCase().trim();
        String adminEmail = "exploreworld708@gmail.com";

        // १. जर ॲडमिन लॉगिन असेल तर थेट डॅशबोर्डवर पाठवा
        if (loginEmail.equals(adminEmail)) {
            Toast.makeText(this, "Welcome Admin", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(LoginActivity.this, AdminDashboardActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
        // २. नॉर्मल युजर असेल तर आधी 'Block Status' तपासा
        else {
            String uid = mAuth.getUid();
            if (uid == null) return;

            FirebaseDatabase.getInstance().getReference("Users").child(uid)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            if (snapshot.exists()) {
                                String status = snapshot.child("status").getValue(String.class);

                                // 🚫 जर युजर ब्लॉक असेल तर
                                if ("blocked".equalsIgnoreCase(status)) {
                                    mAuth.signOut(); // साइन आउट करा
                                    Toast.makeText(LoginActivity.this, "Your account is suspended by Admin. Contact support.", Toast.LENGTH_LONG).show();
                                }
                                // ✅ जर युजर ॲक्टिव्ह असेल तर
                                else {
                                    Intent intent = new Intent(LoginActivity.this, IntroActivity.class);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                }
                            } else {
                                // जर युजरचा डेटा डेटाबेसमध्ये नसेल (नवीन युजर)
                                Intent intent = new Intent(LoginActivity.this, IntroActivity.class);
                                startActivity(intent);
                                finish();
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Toast.makeText(LoginActivity.this, "Database Error", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }
}