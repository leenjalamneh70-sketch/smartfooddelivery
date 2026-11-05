package smart_food_delivery;

import smart_food_delivery.domain.Driver;
import smart_food_delivery.domain.Order;
import smart_food_delivery.domain.OrderStatus;

/**
 * Test helper that moves an order through the valid
 * lifecycle steps up to a target status.
 */
final class OrderTestHelper {

    private OrderTestHelper() {
    }

    /**
     * Advances an order step by step to the target status.
     * A temporary driver is used so READY can move to
     * OUT_FOR_DELIVERY, and the original driver is restored.
     *
     * @param order the order to advance
     * @param target the status to reach
     */
    static void advanceTo(Order order, OrderStatus target) {

        Driver original = order.getAssignedDriver();

        if (original == null) {
            order.setAssignedDriver(new Driver("Helper", true, 1, 5));
        }

        OrderStatus[] flow = {
            OrderStatus.CONFIRMED, OrderStatus.PREPARING,
            OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY,
            OrderStatus.DELIVERED
        };

        for (OrderStatus step : flow) {
            if (step.ordinal() > order.getStatus().ordinal()
                    && step.ordinal() <= target.ordinal()) {
                order.setStatus(step);
            }
        }

        if (order.getStatus() != OrderStatus.DELIVERED) {
            order.setAssignedDriver(original);
        }
    }
}