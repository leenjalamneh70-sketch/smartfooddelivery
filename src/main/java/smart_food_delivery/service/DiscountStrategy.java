
package smart_food_delivery.service;

/**
 * Defines how a discount is applied
 * to an order subtotal.
 */
public interface DiscountStrategy {

    double applyDiscount(double orderTotal);

}
