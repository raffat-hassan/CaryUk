package com.example.caryuk;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    // ── Main Views ────────────────────────────────────────────────────
    private TextView tvUserName, tvUserLocation, tvSeeAllBudget, tvViewAllRec;
    private ImageView ivProfilePic, ivMenu;
    private ImageView ivBell;
    private EditText etSearch;
    private MaterialCardView btnUnder30k, btnFrom40k90k;
    private RecyclerView rvRecommendations;
    private BottomNavigationView bottomNav;
    private DrawerLayout drawerLayout;
    private View notifBadge;

    // ── Drawer Views ──────────────────────────────────────────────────
    private LinearLayout drawerMyCars, drawerPostCar, drawerLogout;
    private TextView drawerUserName, drawerUserEmail;
    private ImageView drawerProfilePic;

    // ── Data ──────────────────────────────────────────────────────────
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private CarAdapter carAdapter;
    private List<Car> allCars      = new ArrayList<>();
    private List<Car> filteredCars = new ArrayList<>();
    private String currentBudgetFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        initViews();
        initDrawer();
        loadUserProfile();
        setupRecyclerView();
        setupSearch();
        setupBudgetButtons();
        setupClickListeners();
        loadCarsFromFirestore();
        setupBottomNavigation();
        listenForUnreadNotifications();

        // Handle back press — close drawer if open
        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (drawerLayout.isDrawerOpen(
                                androidx.core.view.GravityCompat.START)) {
                            drawerLayout.closeDrawers();
                        } else {
                            // Allow normal back behavior
                            setEnabled(false);
                            getOnBackPressedDispatcher().onBackPressed();
                        }
                    }
                });
    }

    // ─── Init main views ──────────────────────────────────────────────
    private void initViews() {
        drawerLayout      = findViewById(R.id.drawerLayout);
        tvUserName        = findViewById(R.id.tvUserName);
        tvUserLocation    = findViewById(R.id.tvUserLocation);
        ivProfilePic      = findViewById(R.id.ivProfilePic);
        ivMenu            = findViewById(R.id.ivMenu);
        etSearch          = findViewById(R.id.etSearch);
        btnUnder30k       = findViewById(R.id.btnUnder30k);
        btnFrom40k90k     = findViewById(R.id.btnFrom40k90k);
        tvSeeAllBudget    = findViewById(R.id.tvSeeAllBudget);
        tvViewAllRec      = findViewById(R.id.tvViewAllRec);
        rvRecommendations = findViewById(R.id.rvRecommendations);
        bottomNav         = findViewById(R.id.bottomNav);
        ivBell = findViewById(R.id.ivBell);
        notifBadge = findViewById(R.id.notifBadge);


        ivBell.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));

        // Hamburger menu → open drawer
        ivMenu.setOnClickListener(v ->
                drawerLayout.openDrawer(androidx.core.view.GravityCompat.START));

        // Location tap
        tvUserLocation.setOnClickListener(v -> showLocationDialog());

        findViewById(R.id.ivFilter).setOnClickListener(v -> showFilterDialog());

    }

    // ─── Init drawer ──────────────────────────────────────────────────
    private void initDrawer() {
        drawerMyCars     = findViewById(R.id.drawerMyCars);
        drawerPostCar    = findViewById(R.id.drawerPostCar);
        drawerLogout     = findViewById(R.id.drawerLogout);
        drawerUserName   = findViewById(R.id.drawerUserName);
        drawerUserEmail  = findViewById(R.id.drawerUserEmail);
        drawerProfilePic = findViewById(R.id.drawerProfilePic);

        // My Cars
        drawerMyCars.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(this, MyCarsActivity.class));
        });

        // Post a Car
        drawerPostCar.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(this, PostCarActivity.class));
        });

        // Logout
        drawerLogout.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            showLogoutDialog();
        });
    }

    private void listenForUnreadNotifications() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("notifications")
                .document(user.getUid())
                .collection("items")
                .whereEqualTo("read", false)
                .addSnapshotListener((snapshot, error) -> {
                    if (snapshot == null) return;
                    // Show red dot if any unread notifications
                    boolean hasUnread = !snapshot.isEmpty();
                    notifBadge.setVisibility(hasUnread ? View.VISIBLE : View.GONE);
                });
    }

    // ─── Logout dialog ────────────────────────────────────────────────
    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    mAuth.signOut();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ─── Load user profile (real-time) ───────────────────────────────
    private void loadUserProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("users").document(user.getUid())
                .addSnapshotListener((doc, error) -> {
                    if (error != null || doc == null || !doc.exists()) return;

                    String username = doc.getString("username");
                    String city     = doc.getString("city");
                    String email    = doc.getString("email");
                    String imageUrl = doc.getString("profileImageUrl");

                    // Main screen
                    tvUserName.setText(username != null && !username.isEmpty()
                            ? username : "User");
                    tvUserLocation.setText(city != null && !city.isEmpty()
                            ? city : "Set your location");

                    // Drawer header
                    drawerUserName.setText(username != null ? username : "User");
                    drawerUserEmail.setText(email != null ? email : "");

                    // Profile image in both places
                    if (imageUrl != null && !imageUrl.isEmpty()) {
                        Glide.with(this).load(imageUrl).circleCrop()
                                .placeholder(R.drawable.ic_person).into(ivProfilePic);
                        Glide.with(this).load(imageUrl).circleCrop()
                                .placeholder(R.drawable.ic_person).into(drawerProfilePic);
                    }
                });
    }



    // ─── City selection dialog ────────────────────────────────────────
    private void showLocationDialog() {
        String[] cities = {
                "Lahore", "Karachi", "Islamabad", "Rawalpindi", "Faisalabad",
                "Multan", "Peshawar", "Quetta", "Sialkot", "Gujranwala",
                "Hyderabad", "Abbottabad", "Bahawalpur", "Sargodha", "Sukkur"
        };

        String currentCity = tvUserLocation.getText().toString();
        int checkedItem = -1;
        for (int i = 0; i < cities.length; i++) {
            if (cities[i].equals(currentCity)) { checkedItem = i; break; }
        }

        new AlertDialog.Builder(this)
                .setTitle("Select Your City")
                .setSingleChoiceItems(cities, checkedItem, null)
                .setPositiveButton("Confirm", (dialog, which) -> {
                    int selected = ((AlertDialog) dialog)
                            .getListView().getCheckedItemPosition();
                    if (selected >= 0) {
                        String selectedCity = cities[selected];
                        tvUserLocation.setText(selectedCity);
                        saveLocationToFirestore(selectedCity);
                    } else {
                        Toast.makeText(this, "Please select a city",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ─── Save city to Firestore ───────────────────────────────────────
    private void saveLocationToFirestore(String city) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("users").document(user.getUid())
                .update("city", city)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Location set to " + city + " ✅",
                                Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> {
                    java.util.Map<String, Object> data = new java.util.HashMap<>();
                    data.put("city", city);
                    db.collection("users").document(user.getUid())
                            .set(data, com.google.firebase.firestore.SetOptions.merge())
                            .addOnSuccessListener(unused2 ->
                                    Toast.makeText(this, "Location set to " + city + " ✅",
                                            Toast.LENGTH_SHORT).show());
                });
    }

    // ─── RecyclerView ─────────────────────────────────────────────────
    private void setupRecyclerView() {
        carAdapter = new CarAdapter(filteredCars,
                car -> {
                    Intent intent = new Intent(this, CarDetailActivity.class);
                    intent.putExtra("carId", car.getCarId());
                    startActivity(intent);
                },
                car -> toggleFavorite(car));

        rvRecommendations.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvRecommendations.setAdapter(carAdapter);
    }

    // ─── Search ───────────────────────────────────────────────────────
    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {}
            @Override public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                filterCars(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    // ─── Budget Buttons ───────────────────────────────────────────────
    private void setupBudgetButtons() {
        btnUnder30k.setOnClickListener(v -> {
            currentBudgetFilter = currentBudgetFilter.equals("under_30k") ? "all" : "under_30k";
            updateBudgetButtonUI();
            filterCars(etSearch.getText().toString());
        });

        btnFrom40k90k.setOnClickListener(v -> {
            currentBudgetFilter = currentBudgetFilter.equals("40k_90k") ? "all" : "40k_90k";
            updateBudgetButtonUI();
            filterCars(etSearch.getText().toString());
        });
    }

    private void updateBudgetButtonUI() {
        btnUnder30k.setCardBackgroundColor(getColor(R.color.white));
        btnFrom40k90k.setCardBackgroundColor(getColor(R.color.white));
        ((TextView) btnUnder30k.getChildAt(0)).setTextColor(getColor(R.color.text_dark));
        ((TextView) btnFrom40k90k.getChildAt(0)).setTextColor(getColor(R.color.text_dark));

        if (currentBudgetFilter.equals("under_30k")) {
            btnUnder30k.setCardBackgroundColor(getColor(R.color.brand_yellow));
            ((TextView) btnUnder30k.getChildAt(0)).setTextColor(getColor(R.color.white));
        } else if (currentBudgetFilter.equals("40k_90k")) {
            btnFrom40k90k.setCardBackgroundColor(getColor(R.color.brand_yellow));
            ((TextView) btnFrom40k90k.getChildAt(0)).setTextColor(getColor(R.color.white));
        }
    }

    // ─── Filter cars ──────────────────────────────────────────────────
    private void filterCars(String searchText) {
        filteredCars.clear();
        for (Car car : allCars) {
            boolean matchesSearch = searchText.isEmpty()
                    || car.getMake().toLowerCase().contains(searchText.toLowerCase())
                    || car.getModel().toLowerCase().contains(searchText.toLowerCase())
                    || car.getCity().toLowerCase().contains(searchText.toLowerCase())
                    || car.getStyle().toLowerCase().contains(searchText.toLowerCase());

            boolean matchesBudget = true;
            if (currentBudgetFilter.equals("under_30k")) {
                matchesBudget = car.getPrice() < 30000;
            } else if (currentBudgetFilter.equals("40k_90k")) {
                matchesBudget = car.getPrice() >= 40000 && car.getPrice() <= 90000;
            }

            if (matchesSearch && matchesBudget) filteredCars.add(car);
        }
        carAdapter.notifyDataSetChanged();
    }

    // ─── Load cars ────────────────────────────────────────────────────
    private void loadCarsFromFirestore() {
        db.collection("cars")
                .whereEqualTo("isSold", false)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    allCars.clear();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        Car car = doc.toObject(Car.class);
                        car.setCarId(doc.getId());
                        allCars.add(car);
                    }
                    loadFavoriteStatus();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load cars: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    // ─── Favorite status ──────────────────────────────────────────────
    private void loadFavoriteStatus() {
        filteredCars.clear();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            filteredCars.addAll(allCars);
            carAdapter.notifyDataSetChanged();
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
                    for (Car car : allCars) {
                        car.setFavorite(favIds.contains(car.getCarId()));
                    }
                    filteredCars.addAll(allCars);
                    carAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    filteredCars.clear();
                    filteredCars.addAll(allCars);
                    carAdapter.notifyDataSetChanged();
                });
    }

    // ─── Toggle favorite ──────────────────────────────────────────────
    private void toggleFavorite(Car car) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        var favRef = db.collection("favorites")
                .document(user.getUid())
                .collection("cars")
                .document(car.getCarId());

        if (car.isFavorite()) {
            favRef.delete().addOnSuccessListener(unused -> {
                car.setFavorite(false);
                carAdapter.notifyDataSetChanged();
                Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show();
            });
        } else {
            java.util.Map<String, Object> favData = new java.util.HashMap<>();
            favData.put("carId",   car.getCarId());
            favData.put("savedAt", com.google.firebase.Timestamp.now());
            favRef.set(favData).addOnSuccessListener(unused -> {
                car.setFavorite(true);
                carAdapter.notifyDataSetChanged();
                Toast.makeText(this, "Added to favorites ❤", Toast.LENGTH_SHORT).show();
                if (car.getSellerId() != null
                        && !car.getSellerId().equals(mAuth.getCurrentUser().getUid())) {
                    NotificationHelper.sendFavoriteNotification(
                            car.getSellerId(), car.getFullName());
                }
            });
        }
    }

    // ─── See All / View All ───────────────────────────────────────────
    private void setupClickListeners() {
        tvSeeAllBudget.setOnClickListener(v -> {
            Intent intent = new Intent(this, AllCarsActivity.class);
            intent.putExtra("filter", "all");
            startActivity(intent);
        });

        tvViewAllRec.setOnClickListener(v -> {
            Intent intent = new Intent(this, AllCarsActivity.class);
            intent.putExtra("filter", "recommendations");
            startActivity(intent);
        });
    }

    // ─── Bottom Navigation ────────────────────────────────────────────
    private void setupBottomNavigation() {
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                return true;
            } else if (id == R.id.nav_search) {
                startActivity(new Intent(this, SearchActivity.class));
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

    // ─── onResume ─────────────────────────────────────────────────────
    @Override
    protected void onResume() {
        super.onResume();
        if (!allCars.isEmpty()) {
            allCars.clear();
            filteredCars.clear();
            loadCarsFromFirestore();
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

        List<Car> source = allCars; // filter from full list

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

        carAdapter.notifyDataSetChanged();

        // Show result count
        String msg = filteredCars.isEmpty()
                ? "No cars found for \"" + filter + "\""
                : filteredCars.size() + " car(s) found";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}