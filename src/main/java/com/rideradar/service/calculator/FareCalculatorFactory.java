package com.rideradar.service.calculator;

import java.util.HashMap;
import java.util.Map;

/**
 * Factory class for FareCalculator implementations.
 * Demonstrates the Factory Design Pattern.
 */
public class FareCalculatorFactory {

    private static final Map<String, FareCalculator> calculators = new HashMap<>();

    static {
        calculators.put("uber", new UberFareCalculator());
        calculators.put("ola", new OlaFareCalculator());
        calculators.put("rapido", new RapidoFareCalculator());
    }

    public static FareCalculator getCalculator(String providerName) {
        if (providerName == null) {
            return calculators.get("uber");
        }
        FareCalculator calc = calculators.get(providerName.trim().toLowerCase());
        if (calc == null) {
            throw new IllegalArgumentException("Unknown fare calculator provider: " + providerName + ". Supported: Uber, Ola, Rapido");
        }
        return calc;
    }
}
