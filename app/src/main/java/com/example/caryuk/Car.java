package com.example.caryuk;

import com.google.firebase.Timestamp;
import java.util.List;

public class Car {
    private String carId;
    private String sellerId;
    private String make;
    private String model;
    private String style;
    private int year;
    private double price;
    private int mileage;
    private int seats;
    private String fuelType;
    private String transmission;
    private String city;
    private String description;
    private List<String> imageUrls;
    private boolean sold;
    private boolean isFavorite;
    private Timestamp createdAt;

    public Car() {}

    public String getFormattedPrice() {
        if (price >= 1000) { long k = Math.round(price / 1000); return "$" + k + "k"; }
        return "$" + (int) price;
    }
    public String getFullName() { return make + " " + model; }
    public String getBudgetCategory() {
        if (price < 30000) return "under_30k";
        else if (price <= 90000) return "40k_90k";
        else return "above_90k";
    }

    public String getCarId() { return carId; }
    public void setCarId(String v) { carId = v; }
    public String getSellerId() { return sellerId; }
    public void setSellerId(String v) { sellerId = v; }
    public String getMake() { return make; }
    public void setMake(String v) { make = v; }
    public String getModel() { return model; }
    public void setModel(String v) { model = v; }
    public String getStyle() { return style; }
    public void setStyle(String v) { style = v; }
    public int getYear() { return year; }
    public void setYear(int v) { year = v; }
    public double getPrice() { return price; }
    public void setPrice(double v) { price = v; }
    public int getMileage() { return mileage; }
    public void setMileage(int v) { mileage = v; }
    public int getSeats() { return seats; }
    public void setSeats(int v) { seats = v; }
    public String getFuelType() { return fuelType; }
    public void setFuelType(String v) { fuelType = v; }
    public String getTransmission() { return transmission; }
    public void setTransmission(String v) { transmission = v; }
    public String getCity() { return city; }
    public void setCity(String v) { city = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { description = v; }
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> v) { imageUrls = v; }
    public boolean isSold() { return sold; }
    public void setSold(boolean v) { sold = v; }
    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean v) { isFavorite = v; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp v) { createdAt = v; }
}