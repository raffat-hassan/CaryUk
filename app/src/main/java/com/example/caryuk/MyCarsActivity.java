package com.example.caryuk;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class MyCarsActivity extends AppCompatActivity {

    private ImageView ivBack;
    private MaterialCardView ivAdd;
    private RecyclerView rvMyCars;
    private LinearLayout llEmptyState;
    private TextView btnPostFirst;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private MyCarsAdapter myCarsAdapter;
    private List<Car> myCars = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_cars);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        initViews();
        loadMyCars();
    }

    private void initViews() {
        ivBack       = findViewById(R.id.ivBack);
        rvMyCars     = findViewById(R.id.rvMyCars);
        llEmptyState = findViewById(R.id.llEmptyState);
        btnPostFirst = findViewById(R.id.btnPostFirst);
        ivAdd = findViewById(R.id.btnAddNew);


        ivBack.setOnClickListener(v -> finish());

        ivAdd.setOnClickListener(v -> {
            startActivity(new Intent(this, PostCarActivity.class));
            finish();
        });

        btnPostFirst.setOnClickListener(v -> {
            startActivity(new Intent(this, PostCarActivity.class));
            finish();
        });

        myCarsAdapter = new MyCarsAdapter(myCars,
                car -> {
                    // View detail
                    Intent intent = new Intent(this, CarDetailActivity.class);
                    intent.putExtra("carId", car.getCarId());
                    startActivity(intent);
                },
                car -> confirmDeleteCar(car)
        );

        rvMyCars.setLayoutManager(new LinearLayoutManager(this));
        rvMyCars.setAdapter(myCarsAdapter);
    }

    private void loadMyCars() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("cars")
                .whereEqualTo("sellerId", user.getUid())
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {
                    myCars.clear();
                    for (QueryDocumentSnapshot doc : snapshot) {
                        Car car = doc.toObject(Car.class);
                        car.setCarId(doc.getId());
                        myCars.add(car);
                    }

                    if (myCars.isEmpty()) {
                        rvMyCars.setVisibility(View.GONE);
                        llEmptyState.setVisibility(View.VISIBLE);
                    } else {
                        rvMyCars.setVisibility(View.VISIBLE);
                        llEmptyState.setVisibility(View.GONE);
                        myCarsAdapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    private void confirmDeleteCar(Car car) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Listing")
                .setMessage("Remove \"" + car.getFullName() + "\" from your listings?")
                .setPositiveButton("Delete", (d, w) -> deleteCar(car))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteCar(Car car) {
        db.collection("cars").document(car.getCarId())
                .delete()
                .addOnSuccessListener(unused -> {
                    myCars.remove(car);
                    myCarsAdapter.notifyDataSetChanged();
                    Toast.makeText(this, "Listing deleted", Toast.LENGTH_SHORT).show();
                    if (myCars.isEmpty()) {
                        rvMyCars.setVisibility(View.GONE);
                        llEmptyState.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMyCars();
    }
}