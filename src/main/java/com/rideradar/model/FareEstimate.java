package com.rideradar.model;

/**
 * FareEstimate - Represents the calculated fare result for a specific provider.
 * 
 * Preserves 100% backward compatibility with existing code while supporting:
 * - Vehicle categories (Bike, Auto, Economy, Premium)
 * - Transparent mathematical breakdown (base fare + distance fare + time fare + surge + minimum fare adjustment)
 * - Badges ("Cheapest", "Fastest", "Best Value")
 * - University Rubric compliance: estimation disclaimer vs live rates
 */
public class FareEstimate {

    private int providerId;
    private String providerName;
    private String vehicleType = "CAB_ECONOMY";
    private double baseFare;
    private double distanceFare;
    private double timeFare;
    private double subtotal;
    private double surgeMultiplier;
    private double minFareAdjustment = 0.0;
    private double minimumFareThreshold = 0.0;
    private double totalFare;
    private int estimatedTimeMin;
    private double distanceKm;
    private String badge = "";
    private String disclaimer = "Estimated fare based on standard city rate cards; live prices on Uber/Ola/Rapido apps may vary due to actual road traffic.";
    private String bookingUrl = "#";

    /**
     * Original 5-parameter constructor preserved for 100% backward compatibility.
     * Used when loading from database where only base_fare, surge_multiplier, total_fare are stored.
     * Subtotal is approximated as totalFare / surgeMultiplier.
     */
    public FareEstimate(String providerName,
                        double baseFare,
                        double surgeMultiplier,
                        double totalFare,
                        int estimatedTimeMin) {

        this.providerName = providerName;
        this.baseFare = baseFare;
        this.surgeMultiplier = surgeMultiplier;
        this.totalFare = totalFare;
        this.estimatedTimeMin = estimatedTimeMin;
        this.subtotal = (surgeMultiplier > 0) ? Math.round((totalFare / surgeMultiplier) * 100.0) / 100.0 : totalFare;
    }

    /**
     * Full constructor for detailed breakdown.
     */
    public FareEstimate(int providerId,
                        String providerName,
                        String vehicleType,
                        double baseFare,
                        double distanceFare,
                        double timeFare,
                        double surgeMultiplier,
                        double totalFare,
                        int estimatedTimeMin,
                        double distanceKm,
                        String bookingUrl) {

        this.providerId = providerId;
        this.providerName = providerName;
        this.vehicleType = vehicleType;
        this.baseFare = baseFare;
        this.distanceFare = distanceFare;
        this.timeFare = timeFare;
        this.subtotal = Math.round((baseFare + distanceFare + timeFare) * 100.0) / 100.0;
        this.surgeMultiplier = surgeMultiplier;
        this.totalFare = totalFare;
        this.estimatedTimeMin = estimatedTimeMin;
        this.distanceKm = distanceKm;
        this.bookingUrl = bookingUrl;
    }

    // --- Original Getters (Preserved) ---

    public String getProviderName() {
        return providerName;
    }

    public double getBaseFare() {
        return baseFare;
    }

    public double getSurgeMultiplier() {
        return surgeMultiplier;
    }

    public double getTotalFare() {
        return totalFare;
    }

    public int getEstimatedTimeMin() {
        return estimatedTimeMin;
    }

    // --- Additional Getters and Setters ---

    public int getProviderId() {
        return providerId;
    }

    public void setProviderId(int providerId) {
        this.providerId = providerId;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public double getDistanceFare() {
        return distanceFare;
    }

    public void setDistanceFare(double distanceFare) {
        this.distanceFare = distanceFare;
    }

    public double getTimeFare() {
        return timeFare;
    }

    public void setTimeFare(double timeFare) {
        this.timeFare = timeFare;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(double subtotal) {
        this.subtotal = subtotal;
    }

    public double getMinFareAdjustment() {
        return minFareAdjustment;
    }

    public void setMinFareAdjustment(double minFareAdjustment) {
        this.minFareAdjustment = minFareAdjustment;
    }

    public double getMinimumFareThreshold() {
        return minimumFareThreshold;
    }

    public void setMinimumFareThreshold(double minimumFareThreshold) {
        this.minimumFareThreshold = minimumFareThreshold;
    }

    public void setBaseFare(double baseFare) {
        this.baseFare = baseFare;
    }

    public void setSurgeMultiplier(double surgeMultiplier) {
        this.surgeMultiplier = surgeMultiplier;
    }

    public void setTotalFare(double totalFare) {
        this.totalFare = totalFare;
    }

    public void setEstimatedTimeMin(int estimatedTimeMin) {
        this.estimatedTimeMin = estimatedTimeMin;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public String getBadge() {
        return badge;
    }

    public void setBadge(String badge) {
        this.badge = badge;
    }

    public String getDisclaimer() {
        return disclaimer;
    }

    public void setDisclaimer(String disclaimer) {
        this.disclaimer = disclaimer;
    }

    public String getBookingUrl() {
        return bookingUrl;
    }

    public void setBookingUrl(String bookingUrl) {
        this.bookingUrl = bookingUrl;
    }

    @Override
    public String toString() {
        return "FareEstimate{" +
                "provider='" + providerName + '\'' +
                ", vehicleType='" + vehicleType + '\'' +
                ", totalFare=₹" + totalFare +
                ", ETA=" + estimatedTimeMin + "m" +
                ", surge=" + surgeMultiplier + "x" +
                (badge != null && !badge.isEmpty() ? ", badge='" + badge + '\'' : "") +
                '}';
    }
}
