
package smart_food_delivery.service;

public class DeliveryCostService {

    private final DeliveryPricingStrategy strategy;

    public DeliveryCostService() {
        this(new PerKilometerDeliveryPricing());
    }

    public DeliveryCostService(
            DeliveryPricingStrategy strategy) {

        if (strategy == null) {
            throw new IllegalArgumentException(
                "Delivery pricing strategy cannot be null");
        }

        this.strategy = strategy;
    }

    public double calculateDeliveryCost(double distance) {

        if (Double.isNaN(distance)
                || Double.isInfinite(distance)
                || distance < 0) {
            throw new IllegalArgumentException(
                "Invalid delivery distance");
        }

        return strategy.calculateDeliveryCost(distance);
    }
}
