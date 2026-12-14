package com.rideradar.model;

/** A route saved by a user for quick reuse. */
public class FavouriteRoute {
    private int favouriteId;
    private int userId;
    private String source;
    private String destination;
    private String createdAt;

    public FavouriteRoute() {
    }

    public FavouriteRoute(int favouriteId, int userId, String source, String destination, String createdAt) {
        this.favouriteId = favouriteId;
        this.userId = userId;
        this.source = source;
        this.destination = destination;
        this.createdAt = createdAt;
    }

    public FavouriteRoute(int userId, String source, String destination) {
        this(0, userId, source, destination, null);
    }

    public int getFavouriteId() { return favouriteId; }
    public void setFavouriteId(int favouriteId) { this.favouriteId = favouriteId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
