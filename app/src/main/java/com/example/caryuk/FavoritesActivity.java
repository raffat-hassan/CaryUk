package com.example.caryuk;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class FavoritesActivity extends AppCompatActivity {

    private ImageView ivBack;
    private RecyclerView rvFavorites;
    private LinearLayout llEmptyState;
    private TextView tvEmptyMsg;
    private BottomNavigationView bottomNav;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FavoriteCarAdapter favoriteAdapter;
    private List<Car> favoriteCars = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        initViews();
        setupRecyclerView();
        loadFavorites();
        setupBottomNavigation();
    }

    private void initViews() {
        ivBack       = findViewById(R.id.ivBack);
        rvFavorites  = findViewById(R.id.rvFavorites);
        llEmptyState = findViewById(R.id.llEmptyState);
        tvEmptyMsg   = findViewById(R.id.tvEmptyMsg);
        bottomNav    = findViewById(R.id.bottomNav);

        ivBack.setOnClickListener(v -> finish());
    }

    // ─── Setup RecyclerView ───────────────────────────────────────────
    private void setupRecyclerView() {
        favoriteAdapter = new FavoriteCarAdapter(favoriteCars,
                // On card click → open detail
                car -> {
                    Intent intent = new Intent(this, CarDetailActivity.class);
                    intent.putExtra("carId", car.getCarId());
                    startActivity(intent);
                },
                // On heart click → remove from favorites
                car -> removeFavorite(car)
        );

        rvFavorites.setLayoutManager(new LinearLayoutManager(this));
        rvFavorites.setAdapter(favoriteAdapter);
    }

    // ─── Load favorites from Firestore ───────────────────────────────
    private void loadFavorites() {

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            showEmptyState("Please login to see your favorites");
            return;
        }

        // Step 1: Get all favorited carIds for this user
        db.collection("favorites")
                .document(user.getUid())
                .collection("cars")
                .get()
                .addOnSuccessListener(favSnapshot -> {
                    if (favSnapshot.isEmpty()) {
                        showEmptyState("No favorites yet!\nTap ❤ on any car to save it.");
                        return;
                    }

                    // Step 2: Collect all carIds
                    List<String> carIds = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : favSnapshot) {
                        String carId = doc.getString("carId");
                        if (carId != null) carIds.add(carId);
                    }

                    // Step 3: Fetch each car document
                    fetchCarsById(carIds);
                })
                .addOnFailureListener(e -> {
                    showEmptyState("Failed to load favorites");
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ─── Fetch car details by IDs ─────────────────────────────────────
    private void fetchCarsById(List<String> carIds) {
        favoriteCars.clear();
        final int[] loadedCount = {0};

        if (carIds.isEmpty()) {
            showEmptyState("No favorites yet!\nTap ❤ on any car to save it.");
            return;
        }

        for (String carId : carIds) {
            db.collection("cars").document(carId)
                    .get()
                    .addOnSuccessListener(carDoc -> {
                        if (carDoc.exists()) {
                            Car car = carDoc.toObject(Car.class);
                            if (car != null) {
                                car.setCarId(carDoc.getId());
                                car.setFavorite(true); // all cars here are favorites
                                favoriteCars.add(car);
                            }
                        }
                        loadedCount[0]++;
                        // When all cars are loaded → update UI
                        if (loadedCount[0] == carIds.size()) {
                            if (favoriteCars.isEmpty()) {
                                showEmptyState("No favorites yet!\nTap ❤ on any car to save it.");
                            } else {
                                hideEmptyState();
                                favoriteAdapter.notifyDataSetChanged();
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        loadedCount[0]++;
                        if (loadedCount[0] == carIds.size()) {
                            favoriteAdapter.notifyDataSetChanged();
                        }
                    });
        }
    }

    // ─── Remove car from favorites ────────────────────────────────────
    private void removeFavorite(Car car) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("favorites")
                .document(user.getUid())
                .collection("cars")
                .document(car.getCarId())
                .delete()
                .addOnSuccessListener(unused -> {
                    int pos = favoriteCars.indexOf(car);
                    if (pos != -1) {
                        favoriteCars.remove(pos);
                        favoriteAdapter.notifyItemRemoved(pos);
                        Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show();
                    }
                    if (favoriteCars.isEmpty()) {
                        showEmptyState("No favorites yet!\nTap ❤ on any car to save it.");
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to remove: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    private void showEmptyState(String message) {
        rvFavorites.setVisibility(View.GONE);
        llEmptyState.setVisibility(View.VISIBLE);
        tvEmptyMsg.setText(message);
    }

    private void hideEmptyState() {
        rvFavorites.setVisibility(View.VISIBLE);
        llEmptyState.setVisibility(View.GONE);
    }

    // ─── Bottom Navigation ────────────────────────────────────────────
    private void setupBottomNavigation() {
        bottomNav.setSelectedItemId(R.id.nav_favorites);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
                return true;
            } else if (id == R.id.nav_search) {
                startActivity(new Intent(this, SearchActivity.class));
                finish();
                return true;
            } else if (id == R.id.nav_favorites) {
                return true;
            } else if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!favoriteCars.isEmpty()) {
        favoriteCars.clear();
        loadFavorites();
        }
    }
}