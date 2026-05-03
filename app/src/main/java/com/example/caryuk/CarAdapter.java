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

public class CarAdapter extends RecyclerView.Adapter<CarAdapter.CarViewHolder> {

    public interface OnCarClickListener     { void onCarClick(Car car); }
    public interface OnFavoriteClickListener { void onFavoriteClick(Car car); }

    private List<Car> cars;
    private OnCarClickListener carClickListener;
    private OnFavoriteClickListener favoriteClickListener;

    public CarAdapter(List<Car> cars,
                      OnCarClickListener carClickListener,
                      OnFavoriteClickListener favoriteClickListener) {
        this.cars                  = cars;
        this.carClickListener      = carClickListener;
        this.favoriteClickListener = favoriteClickListener;
    }

    @NonNull
    @Override
    public CarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_car_card, parent, false);
        return new CarViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CarViewHolder holder, int position) {
        Car car = cars.get(position);

        holder.tvCarName.setText(car.getFullName());
        holder.tvCarStyle.setText(car.getStyle());
        holder.tvCarPrice.setText(car.getFormattedPrice());

        // Favorite icon — filled red if favorited, outline if not
        holder.ivFavorite.setImageResource(
                car.isFavorite() ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);

        // Load first image with Glide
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

        // Click listeners
        holder.itemView.setOnClickListener(v -> carClickListener.onCarClick(car));
        holder.ivFavorite.setOnClickListener(v -> favoriteClickListener.onFavoriteClick(car));
    }

    @Override
    public int getItemCount() { return cars.size(); }

    static class CarViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCarImage, ivFavorite;
        TextView tvCarName, tvCarStyle, tvCarPrice;

        public CarViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCarImage  = itemView.findViewById(R.id.ivCarImage);
            ivFavorite  = itemView.findViewById(R.id.ivFavorite);
            tvCarName   = itemView.findViewById(R.id.tvCarName);
            tvCarStyle  = itemView.findViewById(R.id.tvCarStyle);
            tvCarPrice  = itemView.findViewById(R.id.tvCarPrice);
        }
    }
}