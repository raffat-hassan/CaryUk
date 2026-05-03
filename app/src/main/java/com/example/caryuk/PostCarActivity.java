package com.example.caryuk;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PostCarActivity extends AppCompatActivity {

    // Views
    private ImageView ivBack;
    private LinearLayout llAddPhoto;
    private LinearLayout llImageContainer;
    private EditText etMake, etModel, etYear, etPrice, etMileage,
            etSeats, etCity, etDescription;
    private Spinner spinnerFuelType, spinnerTransmission, spinnerStyle;
    private Button btnPostCar;
    private ProgressBar progressBar;
    private TextView tvPhotoCount;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;

    // Images
    private List<Uri> selectedImageUris = new ArrayList<>();
    private List<String> uploadedImageUrls = new ArrayList<>();
    private int uploadedCount = 0;

    private ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_car);

        mAuth   = FirebaseAuth.getInstance();
        db      = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        initViews();
        setupSpinners();
        setupImagePicker();
    }

    private void initViews() {
        ivBack           = findViewById(R.id.ivBack);
        llAddPhoto       = findViewById(R.id.llAddPhoto);
        llImageContainer = findViewById(R.id.llImageContainer);
        etMake           = findViewById(R.id.etMake);
        etModel          = findViewById(R.id.etModel);
        etYear           = findViewById(R.id.etYear);
        etPrice          = findViewById(R.id.etPrice);
        etMileage        = findViewById(R.id.etMileage);
        etSeats          = findViewById(R.id.etSeats);
        etCity           = findViewById(R.id.etCity);
        etDescription    = findViewById(R.id.etDescription);
        spinnerFuelType  = findViewById(R.id.spinnerFuelType);
        spinnerTransmission = findViewById(R.id.spinnerTransmission);
        spinnerStyle     = findViewById(R.id.spinnerStyle);
        btnPostCar       = findViewById(R.id.btnPostCar);
        progressBar      = findViewById(R.id.progressBar);
        tvPhotoCount     = findViewById(R.id.tvPhotoCount);

        ivBack.setOnClickListener(v -> finish());
        llAddPhoto.setOnClickListener(v -> pickImages());
        btnPostCar.setOnClickListener(v -> validateAndPost());
    }

    private void setupSpinners() {
        // Fuel Type
        ArrayAdapter<String> fuelAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Gasoline", "Diesel", "Electric", "Hybrid", "CNG"});
        fuelAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFuelType.setAdapter(fuelAdapter);

        // Transmission
        ArrayAdapter<String> transAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Manual", "Automatic"});
        transAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTransmission.setAdapter(transAdapter);

        // Style / Category
        ArrayAdapter<String> styleAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Sedan", "SUV", "Hatchback", "Coupe", "Sportscar",
                        "Pickup", "Van", "Crossover", "Convertible", "Wagon"});
        styleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStyle.setAdapter(styleAdapter);
    }

    // ─── Image Picker ─────────────────────────────────────────────────
    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK
                            && result.getData() != null) {

                        // Support multiple image selection
                        if (result.getData().getClipData() != null) {
                            int count = result.getData().getClipData().getItemCount();
                            for (int i = 0; i < count && selectedImageUris.size() < 5; i++) {
                                selectedImageUris.add(
                                        result.getData().getClipData().getItemAt(i).getUri());
                            }
                        } else if (result.getData().getData() != null) {
                            selectedImageUris.add(result.getData().getData());
                        }

                        updatePhotoCount();
                    }
                });
    }

    private void pickImages() {
        if (selectedImageUris.size() >= 5) {
            Toast.makeText(this, "Maximum 5 photos allowed", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        imagePickerLauncher.launch(intent);
    }

    private void updatePhotoCount() {
        int count = selectedImageUris.size();
        tvPhotoCount.setText(count + "/5 photos selected");
        tvPhotoCount.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    // ─── Validate Form ────────────────────────────────────────────────
    private void validateAndPost() {
        String make        = etMake.getText().toString().trim();
        String model       = etModel.getText().toString().trim();
        String yearStr     = etYear.getText().toString().trim();
        String priceStr    = etPrice.getText().toString().trim();
        String mileageStr  = etMileage.getText().toString().trim();
        String seatsStr    = etSeats.getText().toString().trim();
        String city        = etCity.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(make)) {
            etMake.setError("Make is required"); etMake.requestFocus(); return;
        }
        if (TextUtils.isEmpty(model)) {
            etModel.setError("Model is required"); etModel.requestFocus(); return;
        }
        if (TextUtils.isEmpty(yearStr)) {
            etYear.setError("Year is required"); etYear.requestFocus(); return;
        }
        if (TextUtils.isEmpty(priceStr)) {
            etPrice.setError("Price is required"); etPrice.requestFocus(); return;
        }
        if (TextUtils.isEmpty(city)) {
            etCity.setError("City is required"); etCity.requestFocus(); return;
        }
        if (TextUtils.isEmpty(description)) {
            etDescription.setError("Description is required");
            etDescription.requestFocus(); return;
        }

        int year       = Integer.parseInt(yearStr);
        double price   = Double.parseDouble(priceStr);
        int mileage    = mileageStr.isEmpty() ? 0 : Integer.parseInt(mileageStr);
        int seats      = seatsStr.isEmpty() ? 5 : Integer.parseInt(seatsStr);
        String fuel    = spinnerFuelType.getSelectedItem().toString();
        String trans   = spinnerTransmission.getSelectedItem().toString();
        String style   = spinnerStyle.getSelectedItem().toString();

        showLoading(true);

        if (selectedImageUris.isEmpty()) {
            // No images → post directly
            saveCarToFirestore(make, model, year, price, mileage,
                    seats, fuel, trans, style, city, description,
                    new ArrayList<>());
        } else {
            // Upload images first
            uploadImages(make, model, year, price, mileage,
                    seats, fuel, trans, style, city, description);
        }
    }

    // ─── Upload images to Firebase Storage ───────────────────────────
    private void uploadImages(String make, String model, int year, double price,
                              int mileage, int seats, String fuel, String trans,
                              String style, String city, String description) {
        uploadedImageUrls.clear();
        uploadedCount = 0;

        for (Uri uri : selectedImageUris) {
            String fileName = "car_images/" + UUID.randomUUID().toString() + ".jpg";
            StorageReference ref = storage.getReference().child(fileName);

            ref.putFile(uri)
                    .addOnSuccessListener(task ->
                            ref.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                                uploadedImageUrls.add(downloadUri.toString());
                                uploadedCount++;

                                if (uploadedCount == selectedImageUris.size()) {
                                    // All images uploaded → save car
                                    saveCarToFirestore(make, model, year, price, mileage,
                                            seats, fuel, trans, style, city, description,
                                            uploadedImageUrls);
                                }
                            }))
                    .addOnFailureListener(e -> {
                        showLoading(false);
                        Toast.makeText(this,
                                "Image upload failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
        }
    }

    // ─── Save car document to Firestore ──────────────────────────────
    private void saveCarToFirestore(String make, String model, int year,
                                    double price, int mileage, int seats,
                                    String fuel, String trans, String style,
                                    String city, String description,
                                    List<String> imageUrls) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) { showLoading(false); return; }

        Map<String, Object> car = new HashMap<>();
        car.put("sellerId",     user.getUid());
        car.put("make",         make);
        car.put("model",        model);
        car.put("year",         year);
        car.put("price",        price);
        car.put("mileage",      mileage);
        car.put("seats",        seats);
        car.put("fuelType",     fuel);
        car.put("transmission", trans);
        car.put("style",        style);
        car.put("city",         city);
        car.put("description",  description);
        car.put("imageUrls",    imageUrls);
        car.put("isSold",       false);
        car.put("createdAt",    Timestamp.now());

        db.collection("cars")
                .add(car)
                .addOnSuccessListener(docRef -> {
                    NotificationHelper.sendCarPostedNotification(
                            user.getUid(), make + " " + model);
                    showLoading(false);
                    Toast.makeText(this,
                            "Car listed successfully! 🎉", Toast.LENGTH_LONG).show();
                    finish(); // Go back to previous screen
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this,
                            "Failed to post: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnPostCar.setEnabled(!show);
        btnPostCar.setText(show ? "Posting..." : "Post Car");
    }
}