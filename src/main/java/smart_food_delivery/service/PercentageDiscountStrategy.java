
package smart_food_delivery.service;

public class PercentageDiscountStrategy
        implements DiscountStrategy {

    private final double discountRate;

    public PercentageDiscountStrategy(double discountRate) {

        if (Double.isNaN(discountRate)
                || Double.isInfinite(discountRate)
                || discountRate < 0.0
                || discountRate > 1.0) {

            throw new IllegalArgumentException(
                    "Invalid discount rate");
        }

        this.discountRate = discountRate;
    }

    @Override
    public double applyDiscount(double orderTotal) {

        return orderTotal * (1.0 - discountRate);
    }
}
