
package smart_food_delivery.service;

public class PromotionalPricing implements PricingStrategy {

    private static final double DEFAULT_DISCOUNT_RATE = 0.10;

    private final DiscountStrategy discountStrategy;

    public PromotionalPricing() {
        this(new PercentageDiscountStrategy(
                DEFAULT_DISCOUNT_RATE));
    }

    public PromotionalPricing(
            DiscountStrategy discountStrategy) {

        if (discountStrategy == null) {
            throw new IllegalArgumentException(
                    "Discount strategy cannot be null");
        }

        this.discountStrategy = discountStrategy;
    }

    @Override
    public double calculatePrice(double orderTotal) {

        return discountStrategy.applyDiscount(orderTotal);
    }
}
