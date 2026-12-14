package com.rideradar.service;

import com.rideradar.dao.FavouriteRouteDAO;
import com.rideradar.exception.ValidationException;
import com.rideradar.model.FavouriteRoute;

import java.util.List;

/** Business rules for authenticated users' favourite routes. */
public class FavouriteRouteService {
    private final FavouriteRouteDAO favouriteRouteDAO;

    public FavouriteRouteService() { this(new FavouriteRouteDAO()); }
    public FavouriteRouteService(FavouriteRouteDAO favouriteRouteDAO) { this.favouriteRouteDAO = favouriteRouteDAO; }

    public FavouriteRoute addFavouriteRoute(int userId, String source, String destination) throws ValidationException {
        validateUserId(userId);
        String cleanSource = validateLocation(source, "Source");
        String cleanDestination = validateLocation(destination, "Destination");
        if (cleanSource.equalsIgnoreCase(cleanDestination)) throw new ValidationException("Source and destination must be different.");
        if (favouriteRouteDAO.isFavouriteRoute(userId, cleanSource, cleanDestination)) {
            throw new ValidationException("This route is already saved as a favourite.");
        }
        return favouriteRouteDAO.addFavouriteRoute(new FavouriteRoute(userId, cleanSource, cleanDestination));
    }

    public List<FavouriteRoute> getFavouriteRoutes(int userId) throws ValidationException {
        validateUserId(userId);
        return favouriteRouteDAO.getFavouriteRoutesByUserId(userId);
    }

    public FavouriteRoute getFavouriteRoute(int userId, int favouriteId) throws ValidationException {
        validateUserId(userId);
        if (favouriteId <= 0) throw new ValidationException("Favourite route ID must be positive.");
        return favouriteRouteDAO.getFavouriteRouteById(userId, favouriteId);
    }

    public boolean removeFavouriteRoute(int userId, int favouriteId) throws ValidationException {
        validateUserId(userId);
        if (favouriteId <= 0) throw new ValidationException("Favourite route ID must be positive.");
        return favouriteRouteDAO.removeFavouriteRoute(userId, favouriteId);
    }

    public boolean isFavouriteRoute(int userId, String source, String destination) throws ValidationException {
        validateUserId(userId);
        return favouriteRouteDAO.isFavouriteRoute(userId, validateLocation(source, "Source"), validateLocation(destination, "Destination"));
    }

    private void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) throw new ValidationException("A valid authenticated user is required.");
    }

    private String validateLocation(String value, String label) throws ValidationException {
        if (value == null || value.trim().isEmpty()) throw new ValidationException(label + " is required.");
        String clean = value.trim();
        if (clean.length() > 255) throw new ValidationException(label + " must be 255 characters or fewer.");
        return clean;
    }
}
