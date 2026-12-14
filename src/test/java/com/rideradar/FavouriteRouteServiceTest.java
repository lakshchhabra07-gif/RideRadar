package com.rideradar;

import com.rideradar.dao.FavouriteRouteDAO;
import com.rideradar.exception.DatabaseException;
import com.rideradar.exception.ValidationException;
import com.rideradar.model.FavouriteRoute;
import com.rideradar.service.FavouriteRouteService;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class FavouriteRouteServiceTest {
    @Test
    public void addRetrieveAndRemoveFavourite() throws Exception {
        InMemoryFavouriteRouteDAO dao = new InMemoryFavouriteRouteDAO();
        FavouriteRouteService service = new FavouriteRouteService(dao);

        FavouriteRoute saved = service.addFavouriteRoute(7, " Delhi ", " Jaipur ");
        assertEquals("Delhi", saved.getSource());
        assertEquals("Jaipur", saved.getDestination());
        assertEquals(1, service.getFavouriteRoutes(7).size());
        assertTrue(service.removeFavouriteRoute(7, saved.getFavouriteId()));
        assertTrue(service.getFavouriteRoutes(7).isEmpty());
    }

    @Test(expected = ValidationException.class)
    public void duplicateFavouriteIsRejected() throws Exception {
        InMemoryFavouriteRouteDAO dao = new InMemoryFavouriteRouteDAO();
        FavouriteRouteService service = new FavouriteRouteService(dao);
        service.addFavouriteRoute(7, "Delhi", "Jaipur");
        service.addFavouriteRoute(7, " Delhi ", "Jaipur");
    }

    @Test
    public void invalidUserIdIsRejected() {
        try {
            new FavouriteRouteService(new InMemoryFavouriteRouteDAO()).getFavouriteRoutes(0);
            fail("Expected validation failure");
        } catch (ValidationException expected) {
            assertTrue(expected.getMessage().contains("authenticated user"));
        }
    }

    @Test(expected = DatabaseException.class)
    public void databaseFailureIsPropagated() throws Exception {
        FavouriteRouteDAO dao = new InMemoryFavouriteRouteDAO() {
            @Override public boolean isFavouriteRoute(int userId, String source, String destination) {
                throw new DatabaseException("simulated failure", null);
            }
        };
        new FavouriteRouteService(dao).addFavouriteRoute(7, "Delhi", "Jaipur");
    }

    private static class InMemoryFavouriteRouteDAO extends FavouriteRouteDAO {
        private final List<FavouriteRoute> routes = new ArrayList<>();
        private int nextId = 1;

        @Override public FavouriteRoute addFavouriteRoute(FavouriteRoute route) {
            route.setFavouriteId(nextId++);
            routes.add(route);
            return route;
        }

        @Override public List<FavouriteRoute> getFavouriteRoutesByUserId(int userId) {
            List<FavouriteRoute> result = new ArrayList<>();
            for (FavouriteRoute route : routes) if (route.getUserId() == userId) result.add(route);
            return result;
        }

        @Override public FavouriteRoute getFavouriteRouteById(int userId, int favouriteId) {
            for (FavouriteRoute route : routes) {
                if (route.getUserId() == userId && route.getFavouriteId() == favouriteId) return route;
            }
            return null;
        }

        @Override public boolean removeFavouriteRoute(int userId, int favouriteId) {
            FavouriteRoute route = getFavouriteRouteById(userId, favouriteId);
            return route != null && routes.remove(route);
        }

        @Override public boolean isFavouriteRoute(int userId, String source, String destination) {
            return routes.stream().anyMatch(route -> route.getUserId() == userId
                    && route.getSource().equals(source) && route.getDestination().equals(destination));
        }
    }
}
