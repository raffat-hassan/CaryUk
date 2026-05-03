package com.example.caryuk;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class NotificationAdapter extends
        RecyclerView.Adapter<NotificationAdapter.NotifViewHolder> {

    public interface OnNotifClick   { void onClick(NotificationItem n); }
    public interface OnNotifDelete  { void onDelete(NotificationItem n); }

    private List<NotificationItem> items;
    private OnNotifClick clickListener;
    private OnNotifDelete deleteListener;

    public NotificationAdapter(List<NotificationItem> items,
                               OnNotifClick click,
                               OnNotifDelete delete) {
        this.items         = items;
        this.clickListener = click;
        this.deleteListener = delete;
    }

    @NonNull
    @Override
    public NotifViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new NotifViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull NotifViewHolder h, int position) {
        NotificationItem notif = items.get(position);

        h.tvTitle.setText(notif.getTitle());
        h.tvMessage.setText(notif.getMessage());
        h.tvTime.setText(notif.getTimeAgo());
        h.ivIcon.setImageResource(notif.getIconRes());

        // Unread = white bg with yellow left border, Read = grey bg
        h.itemView.setAlpha(notif.isRead() ? 0.7f : 1.0f);
        h.tvUnreadDot.setVisibility(notif.isRead() ? View.GONE : View.VISIBLE);

        // Click → mark as read
        h.itemView.setOnClickListener(v -> clickListener.onClick(notif));

        // Delete
        h.ivDelete.setOnClickListener(v -> deleteListener.onDelete(notif));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class NotifViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon, ivDelete;
        TextView tvTitle, tvMessage, tvTime;
        View tvUnreadDot;

        NotifViewHolder(@NonNull View v) {
            super(v);
            ivIcon      = v.findViewById(R.id.ivNotifIcon);
            ivDelete    = v.findViewById(R.id.ivNotifDelete);
            tvTitle     = v.findViewById(R.id.tvNotifTitle);
            tvMessage   = v.findViewById(R.id.tvNotifMessage);
            tvTime      = v.findViewById(R.id.tvNotifTime);
            tvUnreadDot = v.findViewById(R.id.tvUnreadDot);
        }
    }
}