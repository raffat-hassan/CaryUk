package com.example.caryuk;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private static final int PICK_IMAGE = 101;

    // Views
    private ImageView ivBack, ivProfilePic;
    private MaterialCardView cvEditPhoto;
    private TextView tvUserName, tvUserHandle;
    private LinearLayout rowEmail, rowPhone, rowPrivacy, rowFaqs, rowSettings;
    private Button btnLogout;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private FirebaseUser currentUser;

    // Data
    private String currentEmail = "";
    private String currentPhone = "";
    private String currentUsername = "";
    private Uri selectedImageUri = null;

    // Image picker launcher
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth   = FirebaseAuth.getInstance();
        db      = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        initViews();
        setupImagePicker();
        loadUserProfile();
        setupClickListeners();
    }

    private void initViews() {
        ivBack       = findViewById(R.id.ivBack);
        ivProfilePic = findViewById(R.id.ivProfilePic);
        cvEditPhoto  = findViewById(R.id.cvEditPhoto);
        tvUserName   = findViewById(R.id.tvUserName);
        tvUserHandle = findViewById(R.id.tvUserHandle);
        rowEmail     = findViewById(R.id.rowEmail);
        rowPhone     = findViewById(R.id.rowPhone);
        rowPrivacy   = findViewById(R.id.rowPrivacy);
        rowFaqs      = findViewById(R.id.rowFaqs);
        rowSettings  = findViewById(R.id.rowSettings);
        btnLogout    = findViewById(R.id.btnLogout);
    }

    // ─── Image Picker Setup ───────────────────────────────────────────
    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK
                            && result.getData() != null) {
                        selectedImageUri = result.getData().getData();
                        // Show selected image immediately
                        Glide.with(this)
                                .load(selectedImageUri)
                                .circleCrop()
                                .into(ivProfilePic);
                        // Upload to Firebase Storage
                        uploadProfileImage(selectedImageUri);
                    }
                });
    }

    // ─── Load user profile from Firestore ────────────────────────────
    private void loadUserProfile() {
        db.collection("users").document(currentUser.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    currentUsername = doc.getString("username") != null
                            ? doc.getString("username") : "";
                    currentEmail    = doc.getString("email") != null
                            ? doc.getString("email") : currentUser.getEmail();
                    currentPhone    = doc.getString("phone") != null
                            ? doc.getString("phone") : "";
                    String imageUrl = doc.getString("profileImageUrl");

                    // Set name & handle
                    tvUserName.setText(currentUsername.isEmpty() ? "User" : currentUsername);
                    tvUserHandle.setText("@" + currentUsername.toLowerCase()
                            .replace(" ", ""));

                    // Load profile image
                    if (imageUrl != null && !imageUrl.isEmpty()) {
                        Glide.with(this)
                                .load(imageUrl)
                                .circleCrop()
                                .placeholder(R.drawable.ic_person)
                                .into(ivProfilePic);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show());
    }

    // ─── Upload profile image to Firebase Storage ─────────────────────
    private void uploadProfileImage(Uri imageUri) {
        Toast.makeText(this, "Uploading photo...", Toast.LENGTH_SHORT).show();

        StorageReference ref = storage.getReference()
                .child("profile_images/" + currentUser.getUid() + ".jpg");

        ref.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot ->
                        ref.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                            // Save URL to Firestore
                            db.collection("users").document(currentUser.getUid())
                                    .update("profileImageUrl", downloadUri.toString())
                                    .addOnSuccessListener(unused ->
                                            Toast.makeText(this,
                                                    "Profile photo updated ✅",
                                                    Toast.LENGTH_SHORT).show());
                        }))
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Upload failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    // ─── All Row Click Listeners ──────────────────────────────────────
    private void setupClickListeners() {

        ivBack.setOnClickListener(v -> finish());

        // Edit photo
        cvEditPhoto.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        // Email row
        rowEmail.setOnClickListener(v -> showEditDialog(
                "Edit Email",
                "Enter new email address",
                currentEmail,
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                newValue -> updateEmail(newValue)
        ));

        // Phone row
        rowPhone.setOnClickListener(v -> showEditDialog(
                "Edit Phone Number",
                "Enter your phone number",
                currentPhone,
                InputType.TYPE_CLASS_PHONE,
                newValue -> updatePhone(newValue)
        ));

        // Privacy Policy
        rowPrivacy.setOnClickListener(v -> showInfoDialog(
                "Privacy Policy",
                "Caryuk respects your privacy.\n\n" +
                        "• We collect only the information needed to operate the app.\n" +
                        "• Your personal data is never sold to third parties.\n" +
                        "• Car listing data is visible to all users.\n" +
                        "• You can delete your account at any time.\n" +
                        "• Payments are processed securely.\n\n" +
                        "For questions: support@caryuk.com"
        ));

        // FAQs
        rowFaqs.setOnClickListener(v -> showInfoDialog(
                "Frequently Asked Questions",
                "Q: How do I post a car?\n" +
                        "A: Tap the + button on the home screen.\n\n" +
                        "Q: How does payment work?\n" +
                        "A: Payment is processed securely in-app.\n\n" +
                        "Q: Can I edit my listing?\n" +
                        "A: Yes, go to My Listings in your profile.\n\n" +
                        "Q: How do I contact a seller?\n" +
                        "A: Use the Call or SMS buttons on Car Detail.\n\n" +
                        "Q: Is my data safe?\n" +
                        "A: Yes, we use Firebase security and encryption."
        ));

        // Settings
        rowSettings.setOnClickListener(v -> showSettingsDialog());

        // Logout
        btnLogout.setOnClickListener(v -> showLogoutConfirmation());
    }

    // ─── Edit Dialog (for email & phone) ─────────────────────────────
    private void showEditDialog(String title, String hint, String currentValue,
                                int inputType, OnValueSaved callback) {
        EditText input = new EditText(this);
        input.setInputType(inputType);
        input.setText(currentValue);
        input.setSelection(currentValue.length());
        input.setPadding(40, 20, 40, 20);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newValue = input.getText().toString().trim();
                    if (!newValue.isEmpty()) {
                        callback.onSaved(newValue);
                    } else {
                        Toast.makeText(this, "Field cannot be empty", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    interface OnValueSaved { void onSaved(String value); }

    // ─── Update Email in Firebase Auth + Firestore ────────────────────
    private void updateEmail(String newEmail) {
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            Toast.makeText(this, "Invalid email address", Toast.LENGTH_SHORT).show();
            return;
        }

        // Firebase Auth requires re-authentication to change email
        // First update in Firestore
        db.collection("users").document(currentUser.getUid())
                .update("email", newEmail)
                .addOnSuccessListener(unused -> {
                    currentEmail = newEmail;
                    // Update in Firebase Auth
                    currentUser.updateEmail(newEmail)
                            .addOnSuccessListener(v ->
                                    Toast.makeText(this,
                                            "Email updated ✅", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e ->
                                    Toast.makeText(this,
                                            "Firestore updated but Auth update failed. " +
                                                    "Please re-login.", Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Update failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    // ─── Update Phone in Firestore ────────────────────────────────────
    private void updatePhone(String newPhone) {
        db.collection("users").document(currentUser.getUid())
                .update("phone", newPhone)
                .addOnSuccessListener(unused -> {
                    currentPhone = newPhone;
                    Toast.makeText(this, "Phone updated ✅", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Update failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show());
    }

    // ─── Info Dialog (Privacy & FAQs) ────────────────────────────────
    private void showInfoDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Got it", null)
                .show();
    }

    // ─── Settings Dialog ─────────────────────────────────────────────
    private void showSettingsDialog() {
        String[] options = {
                "Change Password",
                "Change Username",
                "Delete Account",
                "Cancel"
        };

        new AlertDialog.Builder(this)
                .setTitle("Settings")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: showChangePasswordDialog(); break;
                        case 1: showChangeUsernameDialog(); break;
                        case 2: showDeleteAccountDialog();  break;
                        case 3: dialog.dismiss();           break;
                    }
                })
                .show();
    }

    // ─── Change Password ──────────────────────────────────────────────
    private void showChangePasswordDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        EditText etCurrentPw  = view.findViewById(R.id.etCurrentPassword);
        EditText etNewPw      = view.findViewById(R.id.etNewPassword);
        EditText etConfirmPw  = view.findViewById(R.id.etConfirmPassword);

        new AlertDialog.Builder(this)
                .setTitle("Change Password")
                .setView(view)
                .setPositiveButton("Change", (dialog, which) -> {
                    String currentPw = etCurrentPw.getText().toString().trim();
                    String newPw     = etNewPw.getText().toString().trim();
                    String confirmPw = etConfirmPw.getText().toString().trim();

                    if (currentPw.isEmpty() || newPw.isEmpty() || confirmPw.isEmpty()) {
                        Toast.makeText(this, "All fields required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!newPw.equals(confirmPw)) {
                        Toast.makeText(this, "New passwords don't match", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (newPw.length() < 6) {
                        Toast.makeText(this, "Password must be at least 6 characters",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    changePassword(currentPw, newPw);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void changePassword(String currentPw, String newPw) {
        // Re-authenticate first (Firebase requires this for password change)
        AuthCredential credential = EmailAuthProvider.getCredential(
                currentUser.getEmail(), currentPw);

        currentUser.reauthenticate(credential)
                .addOnSuccessListener(unused ->
                        currentUser.updatePassword(newPw)
                                .addOnSuccessListener(v ->
                                        Toast.makeText(this,
                                                "Password changed ✅", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e ->
                                        Toast.makeText(this,
                                                "Failed: " + e.getMessage(),
                                                Toast.LENGTH_SHORT).show()))
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Current password incorrect", Toast.LENGTH_SHORT).show());
    }

    // ─── Change Username ──────────────────────────────────────────────
    private void showChangeUsernameDialog() {
        showEditDialog("Change Username", "Enter new username", currentUsername,
                InputType.TYPE_CLASS_TEXT, newUsername -> {
                    db.collection("users").document(currentUser.getUid())
                            .update("username", newUsername)
                            .addOnSuccessListener(unused -> {
                                currentUsername = newUsername;
                                tvUserName.setText(newUsername);
                                tvUserHandle.setText("@" + newUsername.toLowerCase()
                                        .replace(" ", ""));
                                Toast.makeText(this, "Username updated ✅",
                                        Toast.LENGTH_SHORT).show();
                            });
                });
    }

    // ─── Delete Account ───────────────────────────────────────────────
    private void showDeleteAccountDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to permanently delete your account? " +
                        "This cannot be undone. All your listings and data will be removed.")
                .setPositiveButton("Delete", (dialog, which) -> deleteAccount())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteAccount() {
        String uid = currentUser.getUid();

        // Delete user data from Firestore
        db.collection("users").document(uid).delete();

        // Delete Firebase Auth account
        currentUser.delete()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Delete failed. Please re-login and try again.",
                                Toast.LENGTH_LONG).show());
    }

    // ─── Logout ───────────────────────────────────────────────────────
    private void showLogoutConfirmation() {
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
}