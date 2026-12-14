package com.rideradar.service.routing;

/**
 * RouteResult - Encapsulates road routing information returned by the routing engine.
 */
public class RouteResult {

    private final double distanceKm;
    private final int durationMin;
    private final String source; // e.g., "OSRM Live Road Routing", "User Specified", "Corridor Fallback"
    private final boolean liveRouting;
    private final String pickupResolvedName;
    private final String dropResolvedName;
    private final double[] pickupCoordinates; // [lat, lon]
    private final double[] dropCoordinates;   // [lat, lon]
    private final String routeGeometry;       // GeoJSON or polyline string from OSRM

    public RouteResult(double distanceKm, int durationMin, String source, boolean liveRouting, 
                       String pickupResolvedName, String dropResolvedName) {
        this(distanceKm, durationMin, source, liveRouting, pickupResolvedName, dropResolvedName, null, null, null);
    }

    public RouteResult(double distanceKm, int durationMin, String source, boolean liveRouting, 
                       String pickupResolvedName, String dropResolvedName,
                       double[] pickupCoordinates, double[] dropCoordinates, String routeGeometry) {
        this.distanceKm = Math.round(distanceKm * 10.0) / 10.0;
        this.durationMin = Math.max(5, durationMin);
        this.source = source;
        this.liveRouting = liveRouting;
        this.pickupResolvedName = pickupResolvedName;
        this.dropResolvedName = dropResolvedName;
        this.pickupCoordinates = pickupCoordinates;
        this.dropCoordinates = dropCoordinates;
        this.routeGeometry = routeGeometry;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public int getDurationMin() {
        return durationMin;
    }

    public String getSource() {
        return source;
    }

    public boolean isLiveRouting() {
        return liveRouting;
    }

    public String getPickupResolvedName() {
        return pickupResolvedName;
    }

    public String getDropResolvedName() {
        return dropResolvedName;
    }

    public double[] getPickupCoordinates() {
        return pickupCoordinates;
    }

    public double[] getDropCoordinates() {
        return dropCoordinates;
    }

    public String getRouteGeometry() {
        return routeGeometry;
    }

    @Override
    public String toString() {
        return "RouteResult{" +
                "distanceKm=" + distanceKm +
                ", durationMin=" + durationMin +
                ", source='" + source + '\'' +
                ", liveRouting=" + liveRouting +
                '}';
    }
}
