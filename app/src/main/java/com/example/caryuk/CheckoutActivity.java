package com.example.caryuk;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class CheckoutActivity extends AppCompatActivity {

    // Views
    private ImageView ivBack;
    private TextView tvDeliveryAddress;
    private ImageView ivCarImage;
    private TextView tvCarName, tvCarPrice, tvRating;
    private TextView tvCardNumber, tvCardExpiry, tvCardHolder, tvCardBrand;
    private TextView tvCardDigits;
    private EditText etVoucher;
    private TextView tvTotalPrice;
    private Button btnConfirmPayment;
    private MaterialCardView cvVoucher;

    // Data
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String carId;
    private Car currentCar;
    private double totalPrice    = 0;
    private double discountAmount = 0;
    private String appliedVoucher = "";

    // Hardcoded demo card (in real app this comes from user's saved cards)
    private static final String DEMO_CARD_MASKED  = "1234****12";
    private static final String DEMO_CARD_DIGITS  = "1234   5555   6464   4444";
    private static final String DEMO_CARD_EXPIRY  = "08/2037";
    private static final String DEMO_CARD_HOLDER  = "Paul Walker";
    private static final String DEMO_CARD_BRAND   = "AUSE";

    // Valid voucher codes
    private static final String VOUCHER_50OFF  = "SAVE50";   // 50% off
    private static final String VOUCHER_20OFF  = "CARYUK20"; // 20% off
    private static final String VOUCHER_10OFF  = "WELCOME10";// 10% off

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        carId = getIntent().getStringExtra("carId");

        if (carId == null || carId.isEmpty()) {
            Toast.makeText(this, "No car selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        loadCarDetails();
        loadUserAddress();
        setupCardUI();
        setupVoucher();
        setupConfirmPayment();
    }

    private void initViews() {
        ivBack            = findViewById(R.id.ivBack);
        tvDeliveryAddress = findViewById(R.id.tvDeliveryAddress);
        ivCarImage        = findViewById(R.id.ivCarImage);
        tvCarName         = findViewById(R.id.tvCarName);
        tvCarPrice        = findViewById(R.id.tvCarPrice);
        tvRating          = findViewById(R.id.tvRating);
        tvCardNumber      = findViewById(R.id.tvCardNumber);
        tvCardExpiry      = findViewById(R.id.tvCardExpiry);
        tvCardHolder      = findViewById(R.id.tvCardHolder);
        tvCardBrand       = findViewById(R.id.tvCardBrand);
        tvCardDigits      = findViewById(R.id.tvCardDigits);
        etVoucher         = findViewById(R.id.etVoucher);
        tvTotalPrice      = findViewById(R.id.tvTotalPrice);
        btnConfirmPayment = findViewById(R.id.btnConfirmPayment);
        cvVoucher         = findViewById(R.id.cvVoucher);

        ivBack.setOnClickListener(v -> finish());
    }

    // ─── Load car details from Firestore ─────────────────────────────
    private void loadCarDetails() {
        db.collection("cars").document(carId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    currentCar = doc.toObject(Car.class);
                    if (currentCar == null) return;
                    currentCar.setCarId(doc.getId());

                    // Car name & price
                    tvCarName.setText(currentCar.getFullName());
                    tvCarPrice.setText(currentCar.getFormattedPrice());
                    tvRating.setText("5.0");

                    // Total price
                    totalPrice = currentCar.getPrice();
                    updateTotalPrice();

                    // Car image
                    if (currentCar.getImageUrls() != null
                            && !currentCar.getImageUrls().isEmpty()) {
                        Glide.with(this)
                                .load(currentCar.getImageUrls().get(0))
                                .centerCrop()
                                .placeholder(R.drawable.ic_car_placeholder)
                                .into(ivCarImage);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load car", Toast.LENGTH_SHORT).show());
    }

    // ─── Load user address from Firestore ────────────────────────────
    private void loadUserAddress() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("users").document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    String address = doc.getString("address");
                    if (!TextUtils.isEmpty(address)) {
                        tvDeliveryAddress.setText(address);
                    } else {
                        tvDeliveryAddress.setText("No address saved. Please update your profile.");
                    }
                });
    }

    // ─── Setup card UI (demo card data) ──────────────────────────────
    private void setupCardUI() {
        tvCardNumber.setText(DEMO_CARD_MASKED);
        tvCardExpiry.setText(DEMO_CARD_EXPIRY);
        tvCardDigits.setText(DEMO_CARD_DIGITS);
        tvCardHolder.setText(DEMO_CARD_HOLDER);
        tvCardBrand.setText(DEMO_CARD_BRAND);
    }

    // ─── Voucher Logic ────────────────────────────────────────────────
    private void setupVoucher() {
        cvVoucher.setOnClickListener(v -> etVoucher.requestFocus());

        // Apply button inside voucher field
        findViewById(R.id.btnApplyVoucher).setOnClickListener(v -> {
            String code = etVoucher.getText().toString().trim().toUpperCase();
            applyVoucher(code);
        });
    }

    private void applyVoucher(String code) {
        if (TextUtils.isEmpty(code)) {
            Toast.makeText(this, "Enter a voucher code", Toast.LENGTH_SHORT).show();
            return;
        }

        if (totalPrice <= 0) {
            Toast.makeText(this, "Car price not loaded yet", Toast.LENGTH_SHORT).show();
            return;
        }

        double basePrice = currentCar != null ? currentCar.getPrice() : totalPrice;

        switch (code) {
            case VOUCHER_50OFF:
                discountAmount = basePrice * 0.50;
                appliedVoucher = code;
                totalPrice = basePrice - discountAmount;
                updateTotalPrice();
                Toast.makeText(this, "50% discount applied! 🎉", Toast.LENGTH_SHORT).show();
                break;

            case VOUCHER_20OFF:
                discountAmount = basePrice * 0.20;
                appliedVoucher = code;
                totalPrice = basePrice - discountAmount;
                updateTotalPrice();
                Toast.makeText(this, "20% discount applied! 🎉", Toast.LENGTH_SHORT).show();
                break;

            case VOUCHER_10OFF:
                discountAmount = basePrice * 0.10;
                appliedVoucher = code;
                totalPrice = basePrice - discountAmount;
                updateTotalPrice();
                Toast.makeText(this, "10% discount applied! 🎉", Toast.LENGTH_SHORT).show();
                break;

            default:
                Toast.makeText(this, "Invalid voucher code", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void updateTotalPrice() {
        // Format price — e.g. 90000 → "90K"
        String formatted;
        if (totalPrice >= 1000) {
            long k = Math.round(totalPrice / 1000);
            formatted = k + "K";
        } else {
            formatted = String.valueOf((int) totalPrice);
        }
        tvTotalPrice.setText(formatted);
    }

    // ─── Confirm Payment ──────────────────────────────────────────────
    private void setupConfirmPayment() {
        btnConfirmPayment.setOnClickListener(v -> {
            FirebaseUser user = mAuth.getCurrentUser();
            if (user == null) {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
                return;
            }
            if (currentCar == null) {
                Toast.makeText(this, "Car data not loaded", Toast.LENGTH_SHORT).show();
                return;
            }

            // Show confirmation dialog
            new AlertDialog.Builder(this)
                    .setTitle("Confirm Payment")
                    .setMessage("Pay " + tvTotalPrice.getText() + "K for "
                            + currentCar.getFullName() + "?\n\nCard: " + DEMO_CARD_MASKED)
                    .setPositiveButton("Confirm", (dialog, which) -> processPayment(user))
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void processPayment(FirebaseUser user) {
        btnConfirmPayment.setEnabled(false);
        btnConfirmPayment.setText("Processing...");

        // Save order to Firestore /orders collection
        Map<String, Object> order = new HashMap<>();
        order.put("orderId",       db.collection("orders").document().getId());
        order.put("userId",        user.getUid());
        order.put("carId",         carId);
        order.put("carName",       currentCar.getFullName());
        order.put("carMake",       currentCar.getMake());
        order.put("carModel",      currentCar.getModel());
        order.put("originalPrice", currentCar.getPrice());
        order.put("discountAmount",discountAmount);
        order.put("totalPaid",     totalPrice);
        order.put("voucherUsed",   appliedVoucher);
        order.put("cardMasked",    DEMO_CARD_MASKED);
        order.put("status",        "confirmed");
        order.put("createdAt",     Timestamp.now());

        db.collection("orders")
                .add(order)
                .addOnSuccessListener(docRef -> {
                    // Mark car as sold
                    db.collection("cars").document(carId)
                            .update("isSold", true);

                    // Remove from cart
                    db.collection("cart").document(user.getUid())
                            .collection("items").document(carId)
                            .delete();

                    // Remove from favorites
                    db.collection("favorites").document(user.getUid())
                            .collection("cars").document(carId)
                            .delete();

                    NotificationHelper.sendOrderNotification(
                            currentCar.getSellerId(),    // seller gets "Your car was sold"
                            user.getUid(),               // buyer gets "Order confirmed"
                            currentCar.getFullName(),
                            currentCar.getFormattedPrice()
                    );

                    // Show success
                    showPaymentSuccess(docRef.getId());
                })
                .addOnFailureListener(e -> {
                    btnConfirmPayment.setEnabled(true);
                    btnConfirmPayment.setText("Confirm Payment");
                    Toast.makeText(this,
                            "Payment failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void showPaymentSuccess(String orderId) {
        new AlertDialog.Builder(this)
                .setTitle("Payment Successful! 🎉")
                .setMessage("Your order has been confirmed!\n\nOrder ID: " + orderId
                        + "\n\nThe seller will contact you shortly.")
                .setPositiveButton("Go Home", (dialog, which) -> {
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setCancelable(false)
                .show();
    }
}