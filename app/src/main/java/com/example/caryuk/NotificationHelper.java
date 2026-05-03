package com.example.caryuk;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

/**
 * Helper class to send notifications to any user.
 * Call NotificationHelper.send(...) from anywhere in the app.
 */
public class NotificationHelper {

    private static final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // ─── Generic send method ──────────────────────────────────────────
    public static void send(String toUserId, String title,
                            String message, String type, String carId) {
        if (toUserId == null || toUserId.isEmpty()) return;

        Map<String, Object> notif = new HashMap<>();
        notif.put("title",     title);
        notif.put("message",   message);
        notif.put("type",      type);
        notif.put("carId",     carId != null ? carId : "");
        notif.put("read",      false);
        notif.put("createdAt", Timestamp.now());

        db.collection("notifications")
                .document(toUserId)
                .collection("items")
                .add(notif);
        // Fire and forget — no need to wait for result
    }

    // ─── Shortcut methods ─────────────────────────────────────────────

    // Called when someone favorites the seller's car
    public static void sendFavoriteNotification(String sellerId, String carName) {
        send(sellerId,
                "Someone liked your car! ❤️",
                "A buyer added your " + carName + " to their favorites.",
                NotificationItem.TYPE_FAVORITE,
                null);
    }

    // Called when a new car is posted (send to all users — simplified: send to poster)
    public static void sendCarPostedNotification(String sellerId, String carName) {
        send(sellerId,
                "Your car is now live! 🚗",
                carName + " has been successfully listed on Caryuk.",
                NotificationItem.TYPE_NEW_CAR,
                null);
    }

    // Called when an order is confirmed
    public static void sendOrderNotification(String sellerId, String buyerId,
                                             String carName, String amount) {
        // Notify seller
        send(sellerId,
                "Your car was sold! 🎉",
                carName + " has been purchased for " + amount + ".",
                NotificationItem.TYPE_ORDER,
                null);

        // Notify buyer
        send(buyerId,
                "Order Confirmed! ✅",
                "You have successfully purchased " + carName
                        + " for " + amount + ". The seller will contact you shortly.",
                NotificationItem.TYPE_ORDER,
                null);
    }

    // Welcome notification on registration
    public static void sendWelcomeNotification(String userId, String username) {
        send(userId,
                "Welcome to Caryuk! 👋",
                "Hi " + username + "! Start browsing or post your first car.",
                NotificationItem.TYPE_WELCOME,
                null);
    }
}