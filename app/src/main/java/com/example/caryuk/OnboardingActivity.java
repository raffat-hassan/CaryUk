package com.example.caryuk;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;
import java.util.ArrayList;
import java.util.List;

public class OnboardingActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private OnboardingAdapter adapter;
    private View[] indicators;
    private TextView tvSkip;
    private ImageButton btnNext;
    private Button btnLetsStarted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        if (getSupportActionBar() != null) getSupportActionBar().hide();

        viewPager    = findViewById(R.id.viewPager);
        tvSkip       = findViewById(R.id.tvSkip);
        btnNext      = findViewById(R.id.btnNext);
        btnLetsStarted = findViewById(R.id.btnLetsStarted);

        indicators = new View[]{
                findViewById(R.id.indicator1),
                findViewById(R.id.indicator2),
                findViewById(R.id.indicator3),
                findViewById(R.id.indicator4)
        };

        // Build onboarding pages
        List<OnboardingItem> items = new ArrayList<>();
        items.add(new OnboardingItem("Chapter 1", "Buy Your Dream Car", "Browse thousands of verified used cars near you."));
        items.add(new OnboardingItem("Chapter 2", "Find Your Perfect Ride", "Post Your Car In Minutes. Sell Smart, Sell With Speed."));
        items.add(new OnboardingItem("Chapter 3", "Sell It. Fast & Easy.", "Secure Transactions And Real Buyers."));

        adapter = new OnboardingAdapter(items);
        viewPager.setAdapter(adapter);

        updateIndicators(0);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateIndicators(position);
                updateButtons(position);
            }
        });

        // Skip button — go straight to Login
        tvSkip.setOnClickListener(v -> navigateToLogin());

        // Next button — go to next page
        btnNext.setOnClickListener(v -> {
            int current = viewPager.getCurrentItem();
            if (current < items.size() - 1) {
                viewPager.setCurrentItem(current + 1);
            }
        });

        // Let's Started button — shown on last page
        btnLetsStarted.setOnClickListener(v -> navigateToLogin());
    }

    private void updateIndicators(int position) {
        for (int i = 0; i < indicators.length; i++) {
            if (i == position + 1) { // active indicator (offset by 1 because indicator[0] is always grey)
                indicators[i].setBackgroundResource(R.drawable.indicator_active);
            } else {
                indicators[i].setBackgroundResource(R.drawable.indicator_inactive);
            }
        }
        // Always highlight the matching one
        for (int i = 0; i < indicators.length; i++) {
            indicators[i].setBackgroundResource(i == position ? R.drawable.indicator_active : R.drawable.indicator_inactive);
        }
    }

    private void updateButtons(int position) {
        if (position == 2) { // Last page
            btnNext.setVisibility(View.GONE);
            tvSkip.setVisibility(View.GONE);
            btnLetsStarted.setVisibility(View.VISIBLE);
        } else {
            btnNext.setVisibility(View.VISIBLE);
            tvSkip.setVisibility(View.VISIBLE);
            btnLetsStarted.setVisibility(View.GONE);
        }
    }

    private void navigateToLogin() {
        // Mark onboarding as complete
        SharedPreferences prefs = getSharedPreferences("CaryukPrefs", MODE_PRIVATE);
        prefs.edit().putBoolean("onboarding_complete", true).apply();

        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}