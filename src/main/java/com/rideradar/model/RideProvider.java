package com.rideradar.model;

/**
 * RideProvider - Model representing a ride-hailing company (Uber, Ola, Rapido).
 */
public class RideProvider {
    private int providerId;
    private String providerName;
    private String description;
    private String logoUrl;
    private double rating;
    private double baseFare;
    private double perKmRate;
    private double perMinRate;
    private boolean active;

    public RideProvider() {}

    public RideProvider(int providerId, String providerName, double rating, double baseFare, double perKmRate, double perMinRate) {
        this.providerId = providerId;
        this.providerName = providerName;
        this.rating = rating;
        this.baseFare = baseFare;
        this.perKmRate = perKmRate;
        this.perMinRate = perMinRate;
        this.active = true;
    }

    // Getters and Setters
    public int getProviderId() {
        return providerId;
    }

    public void setProviderId(int providerId) {
        this.providerId = providerId;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public double getBaseFare() {
        return baseFare;
    }

    public void setBaseFare(double baseFare) {
        this.baseFare = baseFare;
    }

    public double getPerKmRate() {
        return perKmRate;
    }

    public void setPerKmRate(double perKmRate) {
        this.perKmRate = perKmRate;
    }

    public double getPerMinRate() {
        return perMinRate;
    }

    public void setPerMinRate(double perMinRate) {
        this.perMinRate = perMinRate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return "RideProvider{" +
                "providerId=" + providerId +
                ", providerName='" + providerName + '\'' +
                ", rating=" + rating +
                ", baseFare=" + baseFare +
                ", perKmRate=" + perKmRate +
                '}';
    }
}
