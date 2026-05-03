package com.example.caryuk;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class FavoriteCarAdapter extends RecyclerView.Adapter<FavoriteCarAdapter.FavViewHolder> {

    public interface OnCarClickListener      { void onClick(Car car); }
    public interface OnUnfavoriteListener    { void onUnfavorite(Car car); }

    private List<Car> cars;
    private OnCarClickListener carClickListener;
    private OnUnfavoriteListener unfavoriteListener;

    public FavoriteCarAdapter(List<Car> cars,
                              OnCarClickListener carClickListener,
                              OnUnfavoriteListener unfavoriteListener) {
        this.cars               = cars;
        this.carClickListener   = carClickListener;
        this.unfavoriteListener = unfavoriteListener;
    }

    @NonNull
    @Override
    public FavViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_favorite_car, parent, false);
        return new FavViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FavViewHolder holder, int position) {
        Car car = cars.get(position);

        holder.tvCarName.setText(car.getFullName());
        holder.tvCarPrice.setText(car.getFormattedPrice());
        holder.tvRating.setText("5.0"); // static for now, extend later with ratings

        // Load car image
        if (car.getImageUrls() != null && !car.getImageUrls().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(car.getImageUrls().get(0))
                    .centerCrop()
                    .placeholder(R.drawable.ic_car_placeholder)
                    .error(R.drawable.ic_car_placeholder)
                    .into(holder.ivCarImage);
        } else {
            holder.ivCarImage.setImageResource(R.drawable.ic_car_placeholder);
        }

        // Heart is always filled red on this screen (all are favorites)
        holder.ivHeart.setImageResource(R.drawable.ic_heart_filled);

        // Click entire card → open detail
        holder.itemView.setOnClickListener(v -> carClickListener.onClick(car));

        // Click heart → remove from favorites
        holder.ivHeart.setOnClickListener(v -> unfavoriteListener.onUnfavorite(car));
    }

    @Override
    public int getItemCount() { return cars.size(); }

    static class FavViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCarImage, ivHeart;
        TextView tvCarName, tvCarPrice, tvRating;

        public FavViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCarImage = itemView.findViewById(R.id.ivCarImage);
            ivHeart    = itemView.findViewById(R.id.ivHeart);
            tvCarName  = itemView.findViewById(R.id.tvCarName);
            tvCarPrice = itemView.findViewById(R.id.tvCarPrice);
            tvRating   = itemView.findViewById(R.id.tvRating);
        }
    }
}