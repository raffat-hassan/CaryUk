package com.example.caryuk;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import org.json.JSONArray;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.List;

public class SearchActivity extends AppCompatActivity {

    private static final String PREFS_NAME      = "CaryukPrefs";
    private static final String KEY_SEARCH_HIST = "search_history";
    private static final int    MAX_HISTORY     = 6;

    // Views
    private ImageView ivBack;
    private EditText etSearch;
    private ImageView ivDeleteHistory;
    private ChipGroup chipGroupHistory;
    private TextView tvNoHistory, tvHistoryLabel;
    private TextView tvViewAllPopular;
    private RecyclerView rvPopularProducts;
    private BottomNavigationView bottomNav;
    private LinearLayout llHistorySection;

    // Data
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private CarAdapter popularAdapter;
    private List<Car> popularCars  = new ArrayList<>();
    private List<Car> filteredCars = new ArrayList<>();
    private List<String> searchHistory = new ArrayList<>();
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        initViews();
        loadSearchHistory();
        setupSearch();
        setupClickListeners();
        loadPopularCars();
        setupBottomNavigation();
    }

    private void initViews() {
        ivBack           = findViewById(R.id.ivBack);
        etSearch         = findViewById(R.id.etSearch);
        ivDeleteHistory  = findViewById(R.id.ivDeleteHistory);
        chipGroupHistory = findViewById(R.id.chipGroupHistory);
        tvNoHistory      = findViewById(R.id.tvNoHistory);
        tvHistoryLabel   = findViewById(R.id.tvHistoryLabel);
        llHistorySection = findViewById(R.id.llHistorySection);
        tvViewAllPopular = findViewById(R.id.tvViewAllPopular);
        rvPopularProducts = findViewById(R.id.rvPopularProducts);
        bottomNav        = findViewById(R.id.bottomNav);
        findViewById(R.id.ivFilter).setOnClickListener(v -> showFilterDialog());

    }

    // ─── Load history from SharedPreferences ─────────────────────────
    private void loadSearchHistory() {
        searchHistory.clear();
        String json = prefs.getString(KEY_SEARCH_HIST, "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                searchHistory.add(arr.getString(i));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        renderHistoryChips();
    }

    // ─── Save history to SharedPreferences ───────────────────────────
    private void saveSearchHistory() {
        JSONArray arr = new JSONArray(searchHistory);
        prefs.edit().putString(KEY_SEARCH_HIST, arr.toString()).apply();
    }

    // ─── Add a new search term to history ────────────────────────────
    private void addToHistory(String term) {
        if (term.isEmpty()) return;
        // Remove if already exists (avoid duplicates)
        searchHistory.remove(term);
        // Add to front
        searchHistory.add(0, term);
        // Keep max 6 items
        if (searchHistory.size() > MAX_HISTORY) {
            searchHistory = searchHistory.subList(0, MAX_HISTORY);
        }
        saveSearchHistory();
        renderHistoryChips();
    }

    // ─── Render chips from history list ──────────────────────────────
    private void renderHistoryChips() {
        chipGroupHistory.removeAllViews();

        if (searchHistory.isEmpty()) {
            tvNoHistory.setVisibility(View.VISIBLE);
            chipGroupHistory.setVisibility(View.GONE);
            ivDeleteHistory.setVisibility(View.GONE);
        } else {
            tvNoHistory.setVisibility(View.GONE);
            chipGroupHistory.setVisibility(View.VISIBLE);
            ivDeleteHistory.setVisibility(View.VISIBLE);

            for (String term : searchHistory) {
                Chip chip = new Chip(this);
                chip.setText(term);
                chip.setClickable(true);
                chip.setCheckable(false);
                chip.setChipBackgroundColorResource(R.color.chip_bg);
                chip.setTextColor(getColor(R.color.text_dark));
                chip.setTextSize(12f);

                chip.setOnClickListener(v -> {
                    // Fill search bar with this history term and search
                    etSearch.setText(term);
                    etSearch.setSelection(term.length());
                    performSearch(term);
                });

                chipGroupHistory.addView(chip);
            }
        }
    }

    // ─── Setup search bar ─────────────────────────────────────────────
    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                if (query.isEmpty()) {
                    // Show all popular cars when search is cleared
                    filteredCars.clear();
                    filteredCars.addAll(popularCars);
                    popularAdapter.notifyDataSetChanged();
                    llHistorySection.setVisibility(View.VISIBLE);
                } else {
                    llHistorySection.setVisibility(View.GONE);
                    filterPopularCars(query);
                }
            }
        });

        // When user presses search/done on keyboard
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            String query = etSearch.getText().toString().trim();
            if (!query.isEmpty()) {
                addToHistory(query);
                performSearch(query);
            }
            return true;
        });
    }

    // ─── Filter popular cars locally ──────────────────────────────────
    private void filterPopularCars(String query) {
        filteredCars.clear();
        for (Car car : popularCars) {
            if (car.getMake().toLowerCase().contains(query.toLowerCase())
                    || car.getModel().toLowerCase().contains(query.toLowerCase())
                    || car.getStyle().toLowerCase().contains(query.toLowerCase())
                    || car.getCity().toLowerCase().contains(query.toLowerCase())) {
                filteredCars.add(car);
            }
        }
        popularAdapter.notifyDataSetChanged();
    }

    // ─── Full search — open AllCarsActivity with query ────────────────
    private void performSearch(String query) {
        addToHistory(query);
        Intent intent = new Intent(this, AllCarsActivity.class);
        intent.putExtra("filter", "search");
        intent.putExtra("query", query);
        startActivity(intent);
    }

    // ─── Load popular cars from Firestore ────────────────────────────
    private void loadPopularCars() {
        // Popular = most recently added, not sold — you can later sort by views/favorites
        db.collection("cars")
                .whereEqualTo("isSold", false)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    popularCars.clear();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        Car car = doc.toObject(Car.class);
                        car.setCarId(doc.getId());
                        popularCars.add(car);
                    }
                    loadFavoriteStatusForPopular();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load cars", Toast.LENGTH_SHORT).show());
    }

    private void loadFavoriteStatusForPopular() {
        filteredCars.clear();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            filteredCars.addAll(popularCars);
            setupRecyclerView();
            return;
        }

        db.collection("favorites").document(user.getUid())
                .collection("cars").get()
                .addOnSuccessListener(favSnapshot -> {
                    filteredCars.clear();
                    List<String> favIds = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : favSnapshot) {
                        favIds.add(doc.getId());
                    }
                    for (Car car : popularCars) {
                        car.setFavorite(favIds.contains(car.getCarId()));
                    }
                    filteredCars.addAll(popularCars);
                    setupRecyclerView();
                })
                .addOnFailureListener(e -> {
                    filteredCars.clear();
                    filteredCars.addAll(popularCars);
                    setupRecyclerView();
                });
    }

    // ─── RecyclerView — Grid 2 columns ───────────────────────────────
    private void setupRecyclerView() {
        popularAdapter = new CarAdapter(filteredCars,
                car -> {
                    Intent intent = new Intent(this, CarDetailActivity.class);
                    intent.putExtra("carId", car.getCarId());
                    startActivity(intent);
                },
                car -> toggleFavorite(car));

        rvPopularProducts.setLayoutManager(new GridLayoutManager(this, 2));
        rvPopularProducts.setAdapter(popularAdapter);
    }

    // ─── Toggle Favorite ──────────────────────────────────────────────
    private void toggleFavorite(Car car) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please login to save favorites", Toast.LENGTH_SHORT).show();
            return;
        }

        var favRef = db.collection("favorites")
                .document(user.getUid())
                .collection("cars")
                .document(car.getCarId());

        if (car.isFavorite()) {
            favRef.delete().addOnSuccessListener(unused -> {
                car.setFavorite(false);
                popularAdapter.notifyDataSetChanged();
                Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show();
            });
        } else {
            java.util.Map<String, Object> favData = new java.util.HashMap<>();
            favData.put("carId",   car.getCarId());
            favData.put("savedAt", com.google.firebase.Timestamp.now());
            favRef.set(favData).addOnSuccessListener(unused -> {
                car.setFavorite(true);
                popularAdapter.notifyDataSetChanged();
                Toast.makeText(this, "Added to favorites ❤", Toast.LENGTH_SHORT).show();
            });
        }
    }

    // ─── Click Listeners ──────────────────────────────────────────────
    private void setupClickListeners() {
        ivBack.setOnClickListener(v -> finish());

        // Delete all history
        ivDeleteHistory.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Clear History")
                    .setMessage("Delete all search history?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        searchHistory.clear();
                        saveSearchHistory();
                        renderHistoryChips();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // View all popular
        tvViewAllPopular.setOnClickListener(v -> {
            Intent intent = new Intent(this, AllCarsActivity.class);
            intent.putExtra("filter", "popular");
            startActivity(intent);
        });
    }

    // ─── Bottom Navigation ────────────────────────────────────────────
    private void setupBottomNavigation() {
        bottomNav.setSelectedItemId(R.id.nav_search);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
                return true;
            } else if (id == R.id.nav_search) {
                return true;
            } else if (id == R.id.nav_favorites) {
                startActivity(new Intent(this, FavoritesActivity.class));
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
        // Reload favorites status when coming back
        if (!popularCars.isEmpty()) {
        popularCars.clear();
        filteredCars.clear();
        loadPopularCars();
        loadSearchHistory();
        }
    }


    private void showFilterDialog() {
        String[] filterOptions = {
                "All Cars",
                "Price: Low to High",
                "Price: High to Low",
                "Newest First",
                "Under $30k",
                "From $40k - $90k",
                "Above $90k",
                "Automatic",
                "Manual",
                "Electric / Hybrid"
        };

        // Find which filter is currently active
        int checkedItem = 0; // default "All Cars"

        new AlertDialog.Builder(this)
                .setTitle("Filter Cars")
                .setSingleChoiceItems(filterOptions, checkedItem, null)
                .setPositiveButton("Apply", (dialog, which) -> {
                    int selected = ((AlertDialog) dialog)
                            .getListView().getCheckedItemPosition();
                    applyFilter(filterOptions[selected]);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }


    private void applyFilter(String filter) {
        filteredCars.clear();

        List<Car> source = popularCars; // filter from full list

        switch (filter) {

            case "All Cars":
                filteredCars.addAll(source);
                break;

            case "Price: Low to High":
                filteredCars.addAll(source);
                filteredCars.sort((a, b) -> Double.compare(a.getPrice(), b.getPrice()));
                break;

            case "Price: High to Low":
                filteredCars.addAll(source);
                filteredCars.sort((a, b) -> Double.compare(b.getPrice(), a.getPrice()));
                break;

            case "Newest First":
                filteredCars.addAll(source);
                filteredCars.sort((a, b) -> {
                    if (a.getCreatedAt() == null || b.getCreatedAt() == null) return 0;
                    return b.getCreatedAt().compareTo(a.getCreatedAt());
                });
                break;

            case "Under $30k":
                for (Car car : source) {
                    if (car.getPrice() < 30000) filteredCars.add(car);
                }
                break;

            case "From $40k - $90k":
                for (Car car : source) {
                    if (car.getPrice() >= 40000 && car.getPrice() <= 90000)
                        filteredCars.add(car);
                }
                break;

            case "Above $90k":
                for (Car car : source) {
                    if (car.getPrice() > 90000) filteredCars.add(car);
                }
                break;

            case "Automatic":
                for (Car car : source) {
                    if ("Automatic".equalsIgnoreCase(car.getTransmission()))
                        filteredCars.add(car);
                }
                break;

            case "Manual":
                for (Car car : source) {
                    if ("Manual".equalsIgnoreCase(car.getTransmission()))
                        filteredCars.add(car);
                }
                break;

            case "Electric / Hybrid":
                for (Car car : source) {
                    String fuel = car.getFuelType();
                    if (fuel != null && (fuel.equalsIgnoreCase("Electric")
                            || fuel.equalsIgnoreCase("Hybrid")))
                        filteredCars.add(car);
                }
                break;

            default:
                filteredCars.addAll(source);
                break;
        }

        popularAdapter.notifyDataSetChanged();

        // Show result count
        String msg = filteredCars.isEmpty()
                ? "No cars found for \"" + filter + "\""
                : filteredCars.size() + " car(s) found";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}