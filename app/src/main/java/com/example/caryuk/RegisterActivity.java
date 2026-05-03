package com.example.caryuk;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText etUsername, etEmail, etPhone, etPassword, etConfirmPassword;
    private Button btnRegister;
    private TextView tvLoginLink;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        initViews();
        setClickListeners();
    }

    private void initViews() {
        etUsername        = findViewById(R.id.etUsername);
        etEmail           = findViewById(R.id.etEmail);
        etPhone           = findViewById(R.id.etPhone);
        etPassword        = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister       = findViewById(R.id.btnRegister);
        tvLoginLink       = findViewById(R.id.tvLoginLink);
        progressBar       = findViewById(R.id.progressBar);
    }

    private void setClickListeners() {
        btnRegister.setOnClickListener(v -> {
            String username  = etUsername.getText().toString().trim();
            String email     = etEmail.getText().toString().trim();
            String phone     = etPhone.getText().toString().trim();
            String password  = etPassword.getText().toString().trim();
            String confirmPw = etConfirmPassword.getText().toString().trim();

            if (!validateInputs(username, email, phone, password, confirmPw)) return;

            registerUser(username, email, phone, password);
        });

        tvLoginLink.setOnClickListener(v -> {
            finish(); // Go back to Login
        });
    }

    private boolean validateInputs(String username, String email, String phone,
                                   String password, String confirmPw) {
        if (TextUtils.isEmpty(username)) {
            etUsername.setError("Username is required");
            etUsername.requestFocus();
            return false;
        }
        if (username.length() < 3) {
            etUsername.setError("Username must be at least 3 characters");
            etUsername.requestFocus();
            return false;
        }
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return false;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email");
            etEmail.requestFocus();
            return false;
        }
        if (TextUtils.isEmpty(phone)) {
            etPhone.setError("Phone number is required");
            etPhone.requestFocus();
            return false;
        }
        if (phone.length() < 10) {
            etPhone.setError("Enter a valid phone number");
            etPhone.requestFocus();
            return false;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return false;
        }
        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return false;
        }
        if (!password.equals(confirmPw)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return false;
        }
        return true;
    }

    private void registerUser(String username, String email, String phone, String password) {
        showLoading(true);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        String userId = mAuth.getCurrentUser().getUid();
                        saveUserToFirestore(userId, username, email, phone);
                    } else {
                        showLoading(false);
                        String errorMsg = task.getException() != null
                                ? task.getException().getMessage()
                                : "Registration failed";
                        Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToFirestore(String userId, String username,
                                     String email, String phone) {
        // Create user document in Firestore
        Map<String, Object> user = new HashMap<>();
        user.put("userId",          userId);
        user.put("username",        username);
        user.put("email",           email);
        user.put("phone",           phone);
        user.put("profileImageUrl", "");
        user.put("createdAt",       com.google.firebase.Timestamp.now());

        db.collection("users").document(userId)
                .set(user)
                .addOnSuccessListener(unused -> {
                    NotificationHelper.sendWelcomeNotification(userId, username);
                    showLoading(false);
                    Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();
                    // Go to MainActivity and clear back stack
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Account created but profile save failed: "
                            + e.getMessage(), Toast.LENGTH_LONG).show();
                    // Still navigate to main since auth succeeded
                    startActivity(new Intent(this, MainActivity.class));
                    finishAffinity();
                });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!show);
    }
}