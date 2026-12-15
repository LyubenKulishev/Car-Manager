package cars;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Year;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Validation rules for a car, shared by the Swing dialog and the web API.
 * They mirror the constraints of the "cars" table.
 */
public final class CarValidator {

    public static final List<String> FUEL_TYPES =
            Collections.unmodifiableList(Arrays.asList("Petrol", "Diesel", "Hybrid", "Electric", "LPG"));

    private static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");

    private CarValidator() {
    }

    /**
     * Converts the raw text values into a Car.
     *
     * @throws IllegalArgumentException with a user-friendly message if something is invalid
     */
    public static Car parse(int id, String brand, String model, String year, String color,
                            String fuelType, String mileage, String price) {
        brand = trim(brand);
        model = trim(model);
        color = trim(color);

        if (brand.isEmpty() || model.isEmpty()) {
            throw new IllegalArgumentException("Brand and model are required.");
        }
        if (brand.length() > 50 || model.length() > 50) {
            throw new IllegalArgumentException("Brand and model can be at most 50 characters.");
        }

        int yearValue = parseInt(year, "Production year");
        int maxYear = Year.now().getValue() + 1;
        if (yearValue < 1886 || yearValue > maxYear) {
            throw new IllegalArgumentException("Production year must be between 1886 and " + maxYear + ".");
        }

        if (color.length() > 30) {
            throw new IllegalArgumentException("Color can be at most 30 characters.");
        }

        if (!FUEL_TYPES.contains(fuelType)) {
            throw new IllegalArgumentException("Fuel type must be one of: " + String.join(", ", FUEL_TYPES) + ".");
        }

        int mileageValue = parseInt(mileage, "Mileage");
        if (mileageValue < 0) {
            throw new IllegalArgumentException("Mileage cannot be negative.");
        }

        BigDecimal priceValue;
        try {
            priceValue = new BigDecimal(trim(price).replace(',', '.')).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Price must be a number, e.g. 15999.90");
        }
        if (priceValue.signum() < 0 || priceValue.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Price must be between 0 and 99999999.99.");
        }

        return new Car(id, brand, model, yearValue, color.isEmpty() ? null : color,
                fuelType, mileageValue, priceValue);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static int parseInt(String text, String fieldName) {
        try {
            return Integer.parseInt(trim(text));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
    }
}
