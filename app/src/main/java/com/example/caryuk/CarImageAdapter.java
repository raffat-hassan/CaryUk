package com.example.caryuk;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class CarImageAdapter extends RecyclerView.Adapter<CarImageAdapter.ImageViewHolder> {

    private List<String> imageUrls;

    public CarImageAdapter(List<String> imageUrls) {
        this.imageUrls = imageUrls;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_car_image, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        Glide.with(holder.ivCarImage.getContext())
                .load(imageUrls.get(position))
                .centerCrop()
                .placeholder(R.drawable.ic_car_placeholder)
                .error(R.drawable.ic_car_placeholder)
                .into(holder.ivCarImage);
    }

    @Override
    public int getItemCount() { return imageUrls.size(); }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCarImage;
        public ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCarImage = itemView.findViewById(R.id.ivCarImage);
        }
    }
}