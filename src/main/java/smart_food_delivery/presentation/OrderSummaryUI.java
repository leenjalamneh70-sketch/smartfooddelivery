
package smart_food_delivery.presentation;

import smart_food_delivery.service.PricingService;
import smart_food_delivery.service.PricingStrategy;
import smart_food_delivery.domain.Order;
import java.util.Locale;
/**
 * Displays an order's pricing summary.
 */
public class OrderSummaryUI {

    /**
     * Displays the order subtotal, delivery fee,
     * and final bill.
     *
     * @param order the order to display
     */
    public void displayOrderSummary(Order order) {

        if (order == null) {
            throw new IllegalArgumentException(
                "Order cannot be null");
        }

        System.out.println("===== ORDER SUMMARY =====");

        System.out.printf(
        	    Locale.US,
        	    "Order Total: %.2f%n",
        	    order.getTotal()
        	);

        	System.out.printf(
        	    Locale.US,
        	    "Delivery Fee: %.2f%n",
        	    order.getDeliveryFee()
        	);

        	System.out.printf(
        	    Locale.US,
        	    "Final Bill: %.2f%n",
        	    order.getFinalBill()
        	);

        System.out.println("=========================");
    }
    /**
     * Calculates the final bill and displays
     * the updated order summary.
     */
    public void calculateAndDisplay(
            Order order,
            PricingStrategy strategy,
            double distance) {

        PricingService pricingService = new PricingService();

        pricingService.calculateFinalBill(
            order, strategy, distance
        );

        displayOrderSummary(order);
    }
}
