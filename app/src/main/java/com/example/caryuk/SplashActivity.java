package com.example.caryuk;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DELAY = 2500; // 2.5 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Hide action bar for full screen splash
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        new Handler().postDelayed(() -> {
            checkOnboardingStatus();
        }, SPLASH_DELAY);
    }

    private void checkOnboardingStatus() {
        // Check if user has seen onboarding before
        boolean onboardingComplete = getSharedPreferences("CaryukPrefs", MODE_PRIVATE)
                .getBoolean("onboarding_complete", false);

        if (onboardingComplete) {
            // Check if user is already logged in
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null) {
                startActivity(new Intent(this, MainActivity.class));
            } else {
                startActivity(new Intent(this, LoginActivity.class));
            }
        } else {
            // Show onboarding
            startActivity(new Intent(this, OnboardingActivity.class));
        }

        finish(); // Close splash so user can't go back to it
    }
}