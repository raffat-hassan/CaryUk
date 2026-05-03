package com.example.caryuk;

import com.google.firebase.Timestamp;

public class NotificationItem {

    // Types
    public static final String TYPE_FAVORITE    = "favorite";
    public static final String TYPE_NEW_CAR     = "new_car";
    public static final String TYPE_ORDER       = "order";
    public static final String TYPE_PRICE_DROP  = "price_drop";
    public static final String TYPE_WELCOME     = "welcome";

    private String notifId;     // local only
    private String title;
    private String message;
    private String type;        // favorite / new_car / order / price_drop / welcome
    private String carId;       // optional — related car
    private boolean read;
    private Timestamp createdAt;

    // Required empty constructor for Firestore
    public NotificationItem() {}

    public NotificationItem(String title, String message, String type,
                            String carId) {
        this.title     = title;
        this.message   = message;
        this.type      = type;
        this.carId     = carId;
        this.read      = false;
        this.createdAt = Timestamp.now();
    }

    // ── Getters & Setters ────────────────────────────────────────────
    public String getNotifId()              { return notifId; }
    public void setNotifId(String v)        { notifId = v; }

    public String getTitle()                { return title; }
    public void setTitle(String v)          { title = v; }

    public String getMessage()              { return message; }
    public void setMessage(String v)        { message = v; }

    public String getType()                 { return type; }
    public void setType(String v)           { type = v; }

    public String getCarId()                { return carId; }
    public void setCarId(String v)          { carId = v; }

    public boolean isRead()                 { return read; }
    public void setRead(boolean v)          { read = v; }

    public Timestamp getCreatedAt()         { return createdAt; }
    public void setCreatedAt(Timestamp v)   { createdAt = v; }

    // Get time ago string
    public String getTimeAgo() {
        if (createdAt == null) return "";
        long seconds = (Timestamp.now().getSeconds() - createdAt.getSeconds());
        if (seconds < 60)           return "Just now";
        if (seconds < 3600)         return (seconds / 60) + "m ago";
        if (seconds < 86400)        return (seconds / 3600) + "h ago";
        return (seconds / 86400) + "d ago";
    }

    // Get icon resource based on type
    public int getIconRes() {
        if (type == null) return R.drawable.ic_bell;
        switch (type) {
            case TYPE_FAVORITE:   return R.drawable.ic_heart_filled;
            case TYPE_ORDER:      return R.drawable.ic_cart_filled;
            case TYPE_NEW_CAR:    return R.drawable.ic_car_placeholder;
            case TYPE_PRICE_DROP: return R.drawable.ic_tag;
            default:              return R.drawable.ic_bell;
        }
    }
}