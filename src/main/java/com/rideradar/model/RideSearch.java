package com.rideradar.model;

import java.util.ArrayList;
import java.util.List;

/**
 * RideSearch - Model representing a route search query and comparison record.
 */
public class RideSearch {
    private int searchId;
    private Integer userId;
    private String pickupLocation;
    private String dropLocation;
    private double distanceKm;
    private int estimatedDurationMin;
    private String vehicleType;
    private String searchTimestamp;
    private String distanceSource = "Algorithmic Estimate";
    private boolean isCustomDistance = false;
    private double[] pickupCoordinates; // [lat, lon]
    private double[] dropCoordinates;   // [lat, lon]
    private String routeGeometry;       // GeoJSON geometry string
    private List<FareEstimate> estimates = new ArrayList<>();

    public RideSearch() {}

    public RideSearch(String pickupLocation, String dropLocation, double distanceKm, int estimatedDurationMin, String vehicleType) {
        this.pickupLocation = pickupLocation;
        this.dropLocation = dropLocation;
        this.distanceKm = distanceKm;
        this.estimatedDurationMin = estimatedDurationMin;
        this.vehicleType = vehicleType;
    }

    public int getSearchId() {
        return searchId;
    }

    public void setSearchId(int searchId) {
        this.searchId = searchId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }

    public String getDropLocation() {
        return dropLocation;
    }

    public void setDropLocation(String dropLocation) {
        this.dropLocation = dropLocation;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public int getEstimatedDurationMin() {
        return estimatedDurationMin;
    }

    public void setEstimatedDurationMin(int estimatedDurationMin) {
        this.estimatedDurationMin = estimatedDurationMin;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getSearchTimestamp() {
        return searchTimestamp;
    }

    public void setSearchTimestamp(String searchTimestamp) {
        this.searchTimestamp = searchTimestamp;
    }

    public List<FareEstimate> getEstimates() {
        return estimates;
    }

    public void setEstimates(List<FareEstimate> estimates) {
        this.estimates = estimates;
    }

    public String getDistanceSource() {
        return distanceSource;
    }

    public void setDistanceSource(String distanceSource) {
        this.distanceSource = distanceSource;
    }

    public boolean isCustomDistance() {
        return isCustomDistance;
    }

    public void setCustomDistance(boolean customDistance) {
        isCustomDistance = customDistance;
    }

    public double[] getPickupCoordinates() {
        return pickupCoordinates;
    }

    public void setPickupCoordinates(double[] pickupCoordinates) {
        this.pickupCoordinates = pickupCoordinates;
    }

    public double[] getDropCoordinates() {
        return dropCoordinates;
    }

    public void setDropCoordinates(double[] dropCoordinates) {
        this.dropCoordinates = dropCoordinates;
    }

    public String getRouteGeometry() {
        return routeGeometry;
    }

    public void setRouteGeometry(String routeGeometry) {
        this.routeGeometry = routeGeometry;
    }
}
