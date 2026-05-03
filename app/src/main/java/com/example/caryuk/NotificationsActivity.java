package com.example.caryuk;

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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private ImageView ivBack, ivClearAll;
    private RecyclerView rvNotifications;
    private LinearLayout llEmptyState;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private NotificationAdapter adapter;
    private List<NotificationItem> notifications = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        db    = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        initViews();
        loadNotifications();
    }

    private void initViews() {
        ivBack       = findViewById(R.id.ivBack);
        ivClearAll   = findViewById(R.id.ivClearAll);
        rvNotifications = findViewById(R.id.rvNotifications);
        llEmptyState = findViewById(R.id.llEmptyState);

        ivBack.setOnClickListener(v -> finish());

        ivClearAll.setOnClickListener(v -> confirmClearAll());

        adapter = new NotificationAdapter(notifications,
                notif -> markAsRead(notif),
                notif -> deleteNotification(notif));

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(adapter);
    }

    // ─── Load notifications from Firestore ───────────────────────────
    private void loadNotifications() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("notifications")
                .document(user.getUid())
                .collection("items")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) return;

                    notifications.clear();
                    for (QueryDocumentSnapshot doc : snapshot) {
                        NotificationItem item = doc.toObject(NotificationItem.class);
                        item.setNotifId(doc.getId());
                        notifications.add(item);
                    }

                    if (notifications.isEmpty()) {
                        rvNotifications.setVisibility(View.GONE);
                        llEmptyState.setVisibility(View.VISIBLE);
                        ivClearAll.setVisibility(View.GONE);
                    } else {
                        rvNotifications.setVisibility(View.VISIBLE);
                        llEmptyState.setVisibility(View.GONE);
                        ivClearAll.setVisibility(View.VISIBLE);
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    // ─── Mark notification as read ────────────────────────────────────
    private void markAsRead(NotificationItem notif) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || notif.isRead()) return;

        db.collection("notifications").document(user.getUid())
                .collection("items").document(notif.getNotifId())
                .update("read", true)
                .addOnSuccessListener(unused -> {
                    notif.setRead(true);
                    adapter.notifyDataSetChanged();
                });
    }

    // ─── Delete single notification ───────────────────────────────────
    private void deleteNotification(NotificationItem notif) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("notifications").document(user.getUid())
                .collection("items").document(notif.getNotifId())
                .delete()
                .addOnSuccessListener(unused -> {
                    notifications.remove(notif);
                    adapter.notifyDataSetChanged();
                    if (notifications.isEmpty()) {
                        rvNotifications.setVisibility(View.GONE);
                        llEmptyState.setVisibility(View.VISIBLE);
                        ivClearAll.setVisibility(View.GONE);
                    }
                });
    }

    // ─── Clear all notifications ──────────────────────────────────────
    private void confirmClearAll() {
        new AlertDialog.Builder(this)
                .setTitle("Clear All")
                .setMessage("Delete all notifications?")
                .setPositiveButton("Clear", (d, w) -> clearAllNotifications())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void clearAllNotifications() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        for (NotificationItem notif : new ArrayList<>(notifications)) {
            db.collection("notifications").document(user.getUid())
                    .collection("items").document(notif.getNotifId())
                    .delete();
        }
        notifications.clear();
        adapter.notifyDataSetChanged();
        rvNotifications.setVisibility(View.GONE);
        llEmptyState.setVisibility(View.VISIBLE);
        ivClearAll.setVisibility(View.GONE);
        Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show();
    }
}