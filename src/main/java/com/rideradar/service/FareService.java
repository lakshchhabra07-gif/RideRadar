package com.rideradar.service;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rideradar.dao.FareDAO;
import com.rideradar.dao.ProviderDAO;
import com.rideradar.dao.SearchDAO;
import com.rideradar.exception.ValidationException;
import com.rideradar.model.FareEstimate;
import com.rideradar.model.RideProvider;
import com.rideradar.model.RideSearch;
import com.rideradar.model.VehicleCategory;
import com.rideradar.service.calculator.FareCalculator;
import com.rideradar.service.calculator.FareCalculatorFactory;
import com.rideradar.service.routing.OsmRoutingService;
import com.rideradar.service.routing.RouteResult;
import com.rideradar.util.comparator.FareDurationComparator;
import com.rideradar.util.comparator.FarePriceComparator;

/**
 * FareService - Core business service for RideRadar fare comparison.
 * 
 * Features:
 * - Real road network routing via OpenStreetMap / OSRM API.
 * - Dynamic fare recalculation for Uber, Ola, and Rapido using accurate road distance & duration.
 * - Multi-category comparison (Bike Taxi, Auto Rickshaw, Economy Cab, Premium Cab).
 * - Real-time Indian city peak surge estimation.
 * - Collections sorting & smart badge assignments (Cheapest, Fastest, Best Value).
 * - MySQL persistence via DAO layer.
 */
public class FareService {

    private final ProviderDAO providerDAO;
    private final FareDAO fareDAO;
    private final SearchDAO searchDAO;
    private final OsmRoutingService osmRoutingService;

    public FareService() {
        this.providerDAO = new ProviderDAO();
        this.fareDAO = new FareDAO();
        this.searchDAO = new SearchDAO();
        this.osmRoutingService = new OsmRoutingService();
    }

    // Constructor with injected dependencies for testability
    public FareService(ProviderDAO providerDAO, FareDAO fareDAO, SearchDAO searchDAO, OsmRoutingService osmRoutingService) {
        this.providerDAO = providerDAO;
        this.fareDAO = fareDAO;
        this.searchDAO = searchDAO;
        this.osmRoutingService = osmRoutingService;
    }

    /**
     * Compares fares across all active providers for the requested route.
     * 
     * @param userId Logged in user ID (optional, can be null)
     * @param pickup Starting location
     * @param drop Destination location
     * @param distanceKm Route distance in kilometers (if <= 0, automatically calculated via OSM/OSRM)
     * @param categoryStr Vehicle category filter (ALL, BIKE, AUTO, CAB_ECONOMY, CAB_PREMIUM)
     * @param customSurge Optional user surge override (1.0 to 2.5), or 0 for auto-detection
     * @return RideSearch result containing all ranked FareEstimate items
     * @throws ValidationException if inputs are invalid
     */
    public RideSearch compareFares(Integer userId, String pickup, String drop, double distanceKm, String categoryStr, double customSurge) throws ValidationException {
        if (pickup == null || pickup.trim().isEmpty()) {
            throw new ValidationException("Pickup location cannot be empty.");
        }
        if (drop == null || drop.trim().isEmpty()) {
            throw new ValidationException("Drop location cannot be empty.");
        }
        if (pickup.trim().equalsIgnoreCase(drop.trim())) {
            throw new ValidationException("Pickup and drop locations cannot be the same.");
        }

        // 1. Determine distance and travel duration
        boolean isUserDistance = false;
        String distanceSource;
        int estimatedDurationMin;
        double[] pickupCoords = null;
        double[] dropCoords = null;
        String routeGeometry = null;

        if (distanceKm > 0.1) {
            // Commuter manually specified exact route distance
            isUserDistance = true;
            distanceKm = Math.round(distanceKm * 10.0) / 10.0;
            distanceSource = "User Entered Distance";
            estimatedDurationMin = Math.max(5, (int) Math.round(5.0 + distanceKm * 2.3));
        } else {
            // Automatically calculate actual road distance & duration using OpenStreetMap / OSRM
            RouteResult route = osmRoutingService.calculateRoute(pickup, drop);
            distanceKm = route.getDistanceKm();
            estimatedDurationMin = route.getDurationMin();
            distanceSource = route.getSource();
            pickupCoords = route.getPickupCoordinates();
            dropCoords = route.getDropCoordinates();
            routeGeometry = route.getRouteGeometry();
        }

        VehicleCategory category = VehicleCategory.fromString(categoryStr);

        // 2. Determine surge multiplier (auto-detect based on peak hours if not overridden)
        double surgeMultiplier = (customSurge >= 1.0) ? customSurge : calculateAutoSurge();
        surgeMultiplier = Math.round(surgeMultiplier * 100.0) / 100.0;

        // 3. Create and save Search record in MySQL
        RideSearch search = new RideSearch(pickup.trim(), drop.trim(), distanceKm, estimatedDurationMin, category.name());
        search.setUserId(userId);
        search.setCustomDistance(isUserDistance);
        search.setDistanceSource(distanceSource);
        search.setPickupCoordinates(pickupCoords);
        search.setDropCoordinates(dropCoords);
        search.setRouteGeometry(routeGeometry);

        int searchId = searchDAO.saveSearch(search);
        search.setSearchId(searchId);

        // 4. Fetch providers (Uber, Ola, Rapido)
        List<RideProvider> providers = providerDAO.getActiveProviders();

        // 5. Calculate estimates across providers and categories using corrected distance
        List<FareEstimate> estimates = new ArrayList<>();

        if (category == VehicleCategory.ALL) {
            VehicleCategory[] categoriesToCompare = {
                VehicleCategory.BIKE,
                VehicleCategory.AUTO,
                VehicleCategory.CAB_ECONOMY,
                VehicleCategory.CAB_PREMIUM
            };

            for (VehicleCategory cat : categoriesToCompare) {
                for (RideProvider provider : providers) {
                    FareCalculator calculator = FareCalculatorFactory.getCalculator(provider.getProviderName());
                    FareEstimate estimate = calculator.calculate(provider, distanceKm, estimatedDurationMin, cat, surgeMultiplier);
                    estimates.add(estimate);
                }
            }
        } else {
            for (RideProvider provider : providers) {
                FareCalculator calculator = FareCalculatorFactory.getCalculator(provider.getProviderName());
                FareEstimate estimate = calculator.calculate(provider, distanceKm, estimatedDurationMin, category, surgeMultiplier);
                estimates.add(estimate);
            }
        }

        // 6. Apply smart badges using Java Collections & Comparators
        assignSmartBadges(estimates);

        // 7. Persist generated estimates in DB
        fareDAO.saveAllFareEstimates(searchId, estimates);

        search.setEstimates(estimates);
        return search;
    }

    /**
     * Assigns "Cheapest", "Fastest", and "Best Value" badges.
     */
    public void assignSmartBadges(List<FareEstimate> estimates) {
        if (estimates == null || estimates.isEmpty()) return;

        // Find cheapest using FarePriceComparator
        FareEstimate cheapest = Collections.min(estimates, new FarePriceComparator());
        cheapest.setBadge("Cheapest");

        // Find fastest using FareDurationComparator
        FareEstimate fastest = Collections.min(estimates, new FareDurationComparator());
        if (fastest.getBadge().isEmpty()) {
            fastest.setBadge("Fastest");
        } else {
            fastest.setBadge(fastest.getBadge() + " & Fastest");
        }

        // Identify Best Value / Popular Choice
        for (FareEstimate fe : estimates) {
            if (fe != cheapest && fe != fastest && fe.getSurgeMultiplier() <= 1.15) {
                fe.setBadge("Popular Choice");
                break;
            }
        }
    }

    /**
     * Determines peak hour surge multiplier based on current Indian standard time.
     * Morning Peak: 08:30 - 11:00 AM (1.35x)
     * Evening Peak: 17:30 - 21:00 PM (1.40x)
     * Late Night: 23:00 - 05:00 AM (1.20x)
     * Off-Peak: 1.00x
     */
    public double calculateAutoSurge() {
        LocalTime now = LocalTime.now();
        int hour = now.getHour();
        int minute = now.getMinute();
        int totalMinutes = hour * 60 + minute;

        // Morning Rush: 8:30 to 11:00
        if (totalMinutes >= 510 && totalMinutes <= 660) {
            return 1.35;
        }
        // Evening Rush: 17:30 to 21:00
        if (totalMinutes >= 1050 && totalMinutes <= 1260) {
            return 1.40;
        }
        // Late Night: 23:00 to 05:00
        if (hour >= 23 || hour <= 4) {
            return 1.20;
        }

        return 1.00;
    }

    /**
     * Retrieves previous comparison searches for user.
     */
    public List<RideSearch> getRecentSearches(Integer userId, int limit) {
        return searchDAO.getRecentSearches(userId, limit);
    }
}
