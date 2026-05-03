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

public class MyCarsAdapter extends RecyclerView.Adapter<MyCarsAdapter.MyCarViewHolder> {

    public interface OnCarClick   { void onClick(Car car); }
    public interface OnDeleteClick { void onDelete(Car car); }

    private List<Car> cars;
    private OnCarClick carClick;
    private OnDeleteClick deleteClick;

    public MyCarsAdapter(List<Car> cars, OnCarClick carClick, OnDeleteClick deleteClick) {
        this.cars        = cars;
        this.carClick    = carClick;
        this.deleteClick = deleteClick;
    }

    @NonNull
    @Override
    public MyCarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_car, parent, false);
        return new MyCarViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MyCarViewHolder h, int position) {
        Car car = cars.get(position);
        boolean sold = car.isSold();

        h.tvCarName.setText(car.getFullName());
        h.tvCarPrice.setText(car.getFormattedPrice());
        h.tvCarCity.setText(car.getCity() != null ? car.getCity() : "");
        h.tvCarYear.setText(car.getYear() > 0 ? String.valueOf(car.getYear()) : "");
        h.tvStatus.setText(sold ? "Sold" : "Available");
        h.tvStatus.setTextColor(h.itemView.getContext().getColor(
                sold ? R.color.error_red : R.color.success_green));

        if (car.getImageUrls() != null && !car.getImageUrls().isEmpty()) {
            Glide.with(h.itemView.getContext())
                    .load(car.getImageUrls().get(0))
                    .centerCrop()
                    .placeholder(R.drawable.ic_car_placeholder)
                    .into(h.ivCarImage);
        } else {
            h.ivCarImage.setImageResource(R.drawable.ic_car_placeholder);
        }

        h.itemView.setOnClickListener(v -> carClick.onClick(car));
        h.ivDelete.setOnClickListener(v -> deleteClick.onDelete(car));
    }

    @Override
    public int getItemCount() { return cars.size(); }

    static class MyCarViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCarImage, ivDelete;
        TextView tvCarName, tvCarPrice, tvCarCity, tvCarYear, tvStatus;

        MyCarViewHolder(@NonNull View v) {
            super(v);
            ivCarImage  = v.findViewById(R.id.ivCarImage);
            ivDelete    = v.findViewById(R.id.ivDelete);
            tvCarName   = v.findViewById(R.id.tvCarName);
            tvCarPrice  = v.findViewById(R.id.tvCarPrice);
            tvCarCity   = v.findViewById(R.id.tvCarCity);
            tvCarYear   = v.findViewById(R.id.tvCarYear);
            tvStatus    = v.findViewById(R.id.tvStatus);
        }
    }
}