
package smart_food_delivery.service;

public class PerKilometerDeliveryPricing
        implements DeliveryPricingStrategy {

    private static final double DEFAULT_COST_PER_KM = 2.0;
    private final double costPerKm;

    public PerKilometerDeliveryPricing() {
        this(DEFAULT_COST_PER_KM);
    }

    public PerKilometerDeliveryPricing(double costPerKm) {
        if (Double.isNaN(costPerKm)
                || Double.isInfinite(costPerKm)
                || costPerKm < 0) {
            throw new IllegalArgumentException(
                "Invalid cost per kilometer");
        }

        this.costPerKm = costPerKm;
    }

    @Override
    public double calculateDeliveryCost(double distance) {

        if (Double.isNaN(distance)
                || Double.isInfinite(distance)
                || distance < 0) {
            throw new IllegalArgumentException(
                "Invalid delivery distance");
        }

        return distance * costPerKm;
    }
}
