package com.example.caryuk;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class AllCarsActivity extends AppCompatActivity {

    private ImageView ivBack;
    private TextView tvTitle;
    private RecyclerView rvAllCars;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private CarAdapter adapter;
    private List<Car> allCars      = new ArrayList<>();
    private List<Car> filteredCars = new ArrayList<>();

    private String filterType = "all";
    private String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_cars);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        filterType  = getIntent().getStringExtra("filter");
        searchQuery = getIntent().getStringExtra("query");
        if (filterType  == null) filterType  = "all";
        if (searchQuery == null) searchQuery = "";

        initViews();
        setTitle();
        setupRecyclerView();
        loadCars();
    }

    private void initViews() {
        ivBack    = findViewById(R.id.ivBack);
        tvTitle   = findViewById(R.id.tvTitle);
        rvAllCars = findViewById(R.id.rvAllCars);
        ivBack.setOnClickListener(v -> finish());
    }

    private void setTitle() {
        switch (filterType) {
            case "search":      tvTitle.setText("Results: \"" + searchQuery + "\""); break;
            case "popular":     tvTitle.setText("Popular Cars");   break;
            case "under_30k":   tvTitle.setText("Under $30k");     break;
            case "40k_90k":     tvTitle.setText("$40k – $90k");    break;
            case "recommendations": tvTitle.setText("Recommended For You"); break;
            default:            tvTitle.setText("All Cars");        break;
        }
    }

    private void setupRecyclerView() {
        adapter = new CarAdapter(filteredCars,
                car -> {
                    Intent intent = new Intent(this, CarDetailActivity.class);
                    intent.putExtra("carId", car.getCarId());
                    startActivity(intent);
                },
                car -> toggleFavorite(car));

        rvAllCars.setLayoutManager(new GridLayoutManager(this, 2));
        rvAllCars.setAdapter(adapter);
    }

    private void loadCars() {
        Query query = db.collection("cars").whereEqualTo("isSold", false);

        // Apply Firestore-level filters where possible
        switch (filterType) {
            case "popular":
            case "recommendations":
            case "all":
                query = query.orderBy("createdAt", Query.Direction.DESCENDING).limit(50);
                break;
            default:
                query = query.orderBy("createdAt", Query.Direction.DESCENDING).limit(50);
                break;
        }

        query.get().addOnSuccessListener(snapshot -> {
            allCars.clear();
            for (QueryDocumentSnapshot doc : snapshot) {
                Car car = doc.toObject(Car.class);
                car.setCarId(doc.getId());

                // Apply local filters
                if (filterType.equals("under_30k") && car.getPrice() >= 30000) continue;
                if (filterType.equals("40k_90k") &&
                        (car.getPrice() < 40000 || car.getPrice() > 90000)) continue;
                if (filterType.equals("search") && !searchQuery.isEmpty()) {
                    boolean matches =
                            car.getMake().toLowerCase().contains(searchQuery.toLowerCase()) ||
                                    car.getModel().toLowerCase().contains(searchQuery.toLowerCase()) ||
                                    car.getStyle().toLowerCase().contains(searchQuery.toLowerCase()) ||
                                    car.getCity().toLowerCase().contains(searchQuery.toLowerCase());
                    if (!matches) continue;
                }

                allCars.add(car);
            }
            loadFavoriteStatus();
        }).addOnFailureListener(e ->
                Toast.makeText(this, "Failed to load: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }

    private void loadFavoriteStatus() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            filteredCars.addAll(allCars);
            adapter.notifyDataSetChanged();
            return;
        }

        db.collection("favorites").document(user.getUid())
                .collection("cars").get()
                .addOnSuccessListener(favSnapshot -> {
                    List<String> favIds = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : favSnapshot) {
                        favIds.add(doc.getId());
                    }
                    for (Car car : allCars) {
                        car.setFavorite(favIds.contains(car.getCarId()));
                    }
                    filteredCars.addAll(allCars);
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    filteredCars.addAll(allCars);
                    adapter.notifyDataSetChanged();
                });
    }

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
                adapter.notifyDataSetChanged();
                Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show();
            });
        } else {
            java.util.Map<String, Object> data = new java.util.HashMap<>();
            data.put("carId", car.getCarId());
            data.put("savedAt", com.google.firebase.Timestamp.now());
            favRef.set(data).addOnSuccessListener(unused -> {
                car.setFavorite(true);
                adapter.notifyDataSetChanged();
                Toast.makeText(this, "Added to favorites ❤", Toast.LENGTH_SHORT).show();
            });
        }
    }
}