package com.example.caryuk;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CarDetailActivity extends AppCompatActivity {

    // Views — Top
    private ImageView ivBack;
    private ViewPager2 vpCarImages;
    private ImageView ivShare, ivWishlist;
    private View dot1, dot2, dot3;

    // Views — Car Info
    private TextView tvCategory, tvCarName, tvCarPrice;
    private TextView tvRating, tvReviewCount;

    // Views — Specs
    private TextView tvMileage, tvSeats, tvFuelType, tvTransmission;

    // Views — Tabs
    private Button btnDescription, btnFeatures, btnVehicleInfo;
    private TextView tvDescription;

    // Views — Seller
    private TextView tvSellerInitial, tvSellerName, tvSellerRole;
    private MaterialCardView ivChat, ivCall;

    // Views — Bottom
    private ImageView ivFavorite, ivCart;
    private Button btnCheckout;

    // Data
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String carId;
    private Car currentCar;
    private String sellerPhone = "";
    private boolean isFavorite = false;
    private boolean isInCart   = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_car_detail);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        carId = getIntent().getStringExtra("carId");

        if (carId == null || carId.isEmpty()) {
            Toast.makeText(this, "Car not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        loadCarDetail();
    }

    private void initViews() {
        ivBack          = findViewById(R.id.ivBack);
        vpCarImages     = findViewById(R.id.vpCarImages);
        ivShare         = findViewById(R.id.ivShare);
        ivWishlist      = findViewById(R.id.ivWishlist);
        dot1            = findViewById(R.id.dot1);
        dot2            = findViewById(R.id.dot2);
        dot3            = findViewById(R.id.dot3);

        tvCategory      = findViewById(R.id.tvCategory);
        tvCarName       = findViewById(R.id.tvCarName);
        tvCarPrice      = findViewById(R.id.tvCarPrice);
        tvRating        = findViewById(R.id.tvRating);
        tvReviewCount   = findViewById(R.id.tvReviewCount);

        tvMileage       = findViewById(R.id.tvMileage);
        tvSeats         = findViewById(R.id.tvSeats);
        tvFuelType      = findViewById(R.id.tvFuelType);
        tvTransmission  = findViewById(R.id.tvTransmission);

        btnDescription  = findViewById(R.id.btnDescription);
        btnFeatures     = findViewById(R.id.btnFeatures);
        btnVehicleInfo  = findViewById(R.id.btnVehicleInfo);
        tvDescription   = findViewById(R.id.tvDescription);

        tvSellerInitial = findViewById(R.id.tvSellerInitial);
        tvSellerName    = findViewById(R.id.tvSellerName);
        tvSellerRole    = findViewById(R.id.tvSellerRole);
        ivChat          = findViewById(R.id.ivChat);
        ivCall          = findViewById(R.id.ivCall);

        ivFavorite      = findViewById(R.id.ivFavorite);
        ivCart          = findViewById(R.id.ivCart);
        btnCheckout     = findViewById(R.id.btnCheckout);

        ivBack.setOnClickListener(v -> finish());
        setupTabButtons();
        setupBottomActions();
        setupShareButton();
    }

    // ─── Load Car from Firestore ──────────────────────────────────────
    private void loadCarDetail() {
        db.collection("cars").document(carId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Toast.makeText(this, "Car not found", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    currentCar = doc.toObject(Car.class);
                    if (currentCar == null) return;
                    currentCar.setCarId(doc.getId());

                    populateCarUI();
                    loadSellerInfo(currentCar.getSellerId());
                    checkFavoriteStatus();
                    checkCartStatus();
                    checkIfOwnCar();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load car: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    // ─── Populate all UI with car data ────────────────────────────────
    private void populateCarUI() {
        // Images ViewPager
        List<String> images = currentCar.getImageUrls();
        if (images != null && !images.isEmpty()) {
            CarImageAdapter imageAdapter = new CarImageAdapter(images);
            vpCarImages.setAdapter(imageAdapter);
            setupImageDots(images.size());
        }

        // Category, Name, Price
        tvCategory.setText(currentCar.getStyle() != null ? currentCar.getStyle() : "Used Car");
        tvCarName.setText(currentCar.getFullName());
        tvCarPrice.setText(currentCar.getFormattedPrice());

        // Rating
        tvRating.setText("5.0");
        tvReviewCount.setText("(12 Reviews)");

        // Specs
        tvMileage.setText(currentCar.getMileage() > 0
                ? currentCar.getMileage() + "km" : "N/A");
        tvSeats.setText(currentCar.getSeats() > 0
                ? currentCar.getSeats() + " Seat" : "5 Seat");
        tvFuelType.setText(!TextUtils.isEmpty(currentCar.getFuelType())
                ? currentCar.getFuelType() : "Gasoline");
        tvTransmission.setText(!TextUtils.isEmpty(currentCar.getTransmission())
                ? currentCar.getTransmission() : "Manual");

        // Description (default tab)
        tvDescription.setText(!TextUtils.isEmpty(currentCar.getDescription())
                ? currentCar.getDescription() : "No description available.");

        // Wishlist icon
        ivWishlist.setImageResource(isFavorite
                ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
    }

    // ─── Image dots indicator ─────────────────────────────────────────
    private void setupImageDots(int count) {
        dot1.setVisibility(count >= 1 ? View.VISIBLE : View.GONE);
        dot2.setVisibility(count >= 2 ? View.VISIBLE : View.GONE);
        dot3.setVisibility(count >= 3 ? View.VISIBLE : View.GONE);

        vpCarImages.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                dot1.setBackgroundResource(position == 0
                        ? R.drawable.indicator_active : R.drawable.indicator_inactive);
                dot2.setBackgroundResource(position == 1
                        ? R.drawable.indicator_active : R.drawable.indicator_inactive);
                dot3.setBackgroundResource(position == 2
                        ? R.drawable.indicator_active : R.drawable.indicator_inactive);
            }
        });
    }

    // ─── Load seller info from Firestore /users ───────────────────────
    private void loadSellerInfo(String sellerId) {
        if (TextUtils.isEmpty(sellerId)) return;

        db.collection("users").document(sellerId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    String name  = doc.getString("username");
                    String phone = doc.getString("phone");

                    if (name != null) {
                        tvSellerName.setText(name);
                        // Show first letter as avatar
                        tvSellerInitial.setText(
                                name.length() > 0
                                        ? String.valueOf(name.charAt(0)).toUpperCase()
                                        : "S");
                    }
                    tvSellerRole.setText("Owner");

                    if (phone != null) {
                        sellerPhone = phone;
                    }

                    // Setup call & SMS now that we have phone
                    setupSellerContact();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Seller info unavailable", Toast.LENGTH_SHORT).show());
    }

    // ─── Call and SMS ─────────────────────────────────────────────────
    private void setupSellerContact() {
        ivCall.setOnClickListener(v -> {
            if (TextUtils.isEmpty(sellerPhone)) {
                Toast.makeText(this, "Seller phone not available", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent callIntent = new Intent(Intent.ACTION_DIAL);
            callIntent.setData(Uri.parse("tel:" + sellerPhone));
            startActivity(callIntent);
        });

        ivChat.setOnClickListener(v -> {
            if (TextUtils.isEmpty(sellerPhone)) {
                Toast.makeText(this, "Seller phone not available", Toast.LENGTH_SHORT).show();
                return;
            }
            // Open SMS app with seller number
            Intent smsIntent = new Intent(Intent.ACTION_SENDTO);
            smsIntent.setData(Uri.parse("smsto:" + sellerPhone));
            smsIntent.putExtra("sms_body",
                    "Hi, I'm interested in your " + currentCar.getFullName()
                            + " listed on Caryuk for " + currentCar.getFormattedPrice());
            startActivity(smsIntent);
        });
    }

    // ─── Tab Buttons: Description / Features / Vehicle Info ───────────
    private void setupTabButtons() {
        btnDescription.setOnClickListener(v -> {
            setActiveTab(btnDescription);
            if (currentCar != null) {
                tvDescription.setText(!TextUtils.isEmpty(currentCar.getDescription())
                        ? currentCar.getDescription() : "No description available.");
            }
        });

        btnFeatures.setOnClickListener(v -> {
            setActiveTab(btnFeatures);
            if (currentCar != null) {
                // Build features text from car data
                StringBuilder features = new StringBuilder();
                if (currentCar.getMileage() > 0)
                    features.append("• Mileage: ").append(currentCar.getMileage()).append(" km\n");
                if (!TextUtils.isEmpty(currentCar.getFuelType()))
                    features.append("• Fuel Type: ").append(currentCar.getFuelType()).append("\n");
                if (!TextUtils.isEmpty(currentCar.getTransmission()))
                    features.append("• Transmission: ").append(currentCar.getTransmission()).append("\n");
                if (currentCar.getSeats() > 0)
                    features.append("• Seats: ").append(currentCar.getSeats()).append("\n");
                if (!TextUtils.isEmpty(currentCar.getCity()))
                    features.append("• Location: ").append(currentCar.getCity());
                tvDescription.setText(features.length() > 0
                        ? features.toString() : "No features listed.");
            }
        });

        btnVehicleInfo.setOnClickListener(v -> {
            setActiveTab(btnVehicleInfo);
            if (currentCar != null) {
                String info =
                        "Make: " + currentCar.getMake() + "\n" +
                                "Model: " + currentCar.getModel() + "\n" +
                                "Year: " + currentCar.getYear() + "\n" +
                                "Price: " + currentCar.getFormattedPrice() + "\n" +
                                "City: " + currentCar.getCity() + "\n" +
                                "Status: " + (currentCar.isSold() ? "Sold" : "Available");
                tvDescription.setText(info);
            }
        });
    }

    private void setActiveTab(Button activeBtn) {
        // Reset all tabs
        btnDescription.setBackgroundResource(R.drawable.btn_tab_inactive);
        btnFeatures.setBackgroundResource(R.drawable.btn_tab_inactive);
        btnVehicleInfo.setBackgroundResource(R.drawable.btn_tab_inactive);
        btnDescription.setTextColor(getColor(R.color.text_dark));
        btnFeatures.setTextColor(getColor(R.color.text_dark));
        btnVehicleInfo.setTextColor(getColor(R.color.text_dark));

        // Activate selected tab
        activeBtn.setBackgroundResource(R.drawable.btn_rounded_yellow);
        activeBtn.setTextColor(getColor(R.color.white));
    }

    // ─── Check if already favorited ───────────────────────────────────
    private void checkFavoriteStatus() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("favorites").document(user.getUid())
                .collection("cars").document(carId)
                .get()
                .addOnSuccessListener(doc -> {
                    isFavorite = doc.exists();
                    ivFavorite.setImageResource(isFavorite
                            ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
                    ivWishlist.setImageResource(isFavorite
                            ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
                });
    }

    // ─── Check if already in cart ─────────────────────────────────────
    private void checkCartStatus() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("cart").document(user.getUid())
                .collection("items").document(carId)
                .get()
                .addOnSuccessListener(doc -> {
                    isInCart = doc.exists();
                    ivCart.setImageResource(isInCart
                            ? R.drawable.ic_cart_filled : R.drawable.ic_cart);
                });
    }

    // ─── Bottom Actions: Favorite, Cart, Checkout ─────────────────────
    private void setupBottomActions() {

        // Favorite button (bottom left heart)
        ivFavorite.setOnClickListener(v -> toggleFavorite());

        // Wishlist (top right on image)
        ivWishlist.setOnClickListener(v -> toggleFavorite());

        // Add to Cart
        ivCart.setOnClickListener(v -> toggleCart());

        // Checkout
        btnCheckout.setOnClickListener(v -> {
            FirebaseUser user = mAuth.getCurrentUser();
            if (user == null) {
                Toast.makeText(this, "Please login to checkout", Toast.LENGTH_SHORT).show();
                return;
            }
            if (currentCar == null) return;

            // Add to cart first if not already, then open checkout
            if (!isInCart) {
                addToCart(() -> openCheckout());
            } else {
                openCheckout();
            }
        });
    }

    private void toggleFavorite() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        var favRef = db.collection("favorites")
                .document(user.getUid())
                .collection("cars").document(carId);

        if (isFavorite) {
            favRef.delete().addOnSuccessListener(unused -> {
                isFavorite = false;
                ivFavorite.setImageResource(R.drawable.ic_heart_outline);
                ivWishlist.setImageResource(R.drawable.ic_heart_outline);
                Toast.makeText(this, "Removed from favorites", Toast.LENGTH_SHORT).show();
            });
        } else {
            Map<String, Object> data = new HashMap<>();
            data.put("carId",   carId);
            data.put("savedAt", Timestamp.now());
            favRef.set(data).addOnSuccessListener(unused -> {
                isFavorite = true;
                ivFavorite.setImageResource(R.drawable.ic_heart_filled);
                ivWishlist.setImageResource(R.drawable.ic_heart_filled);
                Toast.makeText(this, "Added to favorites ❤", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void toggleCart() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isInCart) {
            // Remove from cart
            db.collection("cart").document(user.getUid())
                    .collection("items").document(carId)
                    .delete()
                    .addOnSuccessListener(unused -> {
                        isInCart = false;
                        ivCart.setImageResource(R.drawable.ic_cart);
                        Toast.makeText(this, "Removed from cart", Toast.LENGTH_SHORT).show();
                    });
        } else {
            addToCart(null);
        }
    }

    private void addToCart(Runnable onSuccess) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || currentCar == null) return;

        Map<String, Object> cartItem = new HashMap<>();
        cartItem.put("carId",    carId);
        cartItem.put("make",     currentCar.getMake());
        cartItem.put("model",    currentCar.getModel());
        cartItem.put("price",    currentCar.getPrice());
        cartItem.put("imageUrl", currentCar.getImageUrls() != null
                && !currentCar.getImageUrls().isEmpty()
                ? currentCar.getImageUrls().get(0) : "");
        cartItem.put("addedAt",  Timestamp.now());

        db.collection("cart").document(user.getUid())
                .collection("items").document(carId)
                .set(cartItem)
                .addOnSuccessListener(unused -> {
                    isInCart = true;
                    ivCart.setImageResource(R.drawable.ic_cart_filled);
                    Toast.makeText(this, "Added to cart 🛒", Toast.LENGTH_SHORT).show();
                    if (onSuccess != null) onSuccess.run();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to add to cart", Toast.LENGTH_SHORT).show());
    }

    private void openCheckout() {
        Intent intent = new Intent(this, CheckoutActivity.class);
        intent.putExtra("carId", carId);
        startActivity(intent);
    }

    // ─── Share Button ─────────────────────────────────────────────────
    private void setupShareButton() {
        ivShare.setOnClickListener(v -> {
            if (currentCar == null) return;
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT,
                    "Check out this car on Caryuk!\n" +
                            currentCar.getFullName() + " - " + currentCar.getFormattedPrice() + "\n" +
                            "City: " + currentCar.getCity());
            startActivity(Intent.createChooser(shareIntent, "Share via"));
        });
    }


    private void checkIfOwnCar() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        if (user.getUid().equals(currentCar.getSellerId())) {
            // This is the seller's own car — disable cart & checkout
            ivCart.setEnabled(false);
            ivCart.setAlpha(0.3f);
            btnCheckout.setEnabled(false);
            btnCheckout.setText("Your Listing");
            btnCheckout.setAlpha(0.5f);

            // Also disable favorite on own car (optional but makes sense)
            ivFavorite.setEnabled(false);
            ivFavorite.setAlpha(0.3f);
            ivWishlist.setEnabled(false);
            ivWishlist.setAlpha(0.3f);

            Toast.makeText(this, "This is your listing", Toast.LENGTH_SHORT).show();
        }
    }
}