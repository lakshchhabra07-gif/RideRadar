package com.rideradar;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.rideradar.dao.ProviderDAO;
import com.rideradar.dao.SearchDAO;
import com.rideradar.model.RideProvider;
import com.rideradar.model.RideSearch;

/**
 * Unit tests verifying DAO operations and database fallback resilience.
 */
public class DatabaseOperationTest {

    @Test
    public void testProviderDAOReturnsActiveProviders() {
        ProviderDAO dao = new ProviderDAO();
        List<RideProvider> providers = dao.getActiveProviders();

        assertNotNull(providers);
        assertTrue("Provider list must contain at least 3 providers (Uber, Ola, Rapido)", providers.size() >= 3);
        
        boolean hasUber = false;
        boolean hasOla = false;
        boolean hasRapido = false;

        for (RideProvider p : providers) {
            if ("Uber".equalsIgnoreCase(p.getProviderName())) hasUber = true;
            if ("Ola".equalsIgnoreCase(p.getProviderName())) hasOla = true;
            if ("Rapido".equalsIgnoreCase(p.getProviderName())) hasRapido = true;
        }

        assertTrue("Uber must be in provider list", hasUber);
        assertTrue("Ola must be in provider list", hasOla);
        assertTrue("Rapido must be in provider list", hasRapido);
    }

    @Test
    public void testSearchDAORecentSearchesDoesNotThrow() {
        SearchDAO dao = new SearchDAO();
        List<RideSearch> searches = dao.getRecentSearches(null, 5);

        assertNotNull("Search list should not be null", searches);
    }
}
