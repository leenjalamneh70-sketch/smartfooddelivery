
package smart_food_delivery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import smart_food_delivery.domain.MenuItem;
import smart_food_delivery.domain.Order;
import smart_food_delivery.domain.OrderItem;
import smart_food_delivery.domain.Restaurant;
import smart_food_delivery.service.*;

class DeliveryPricingStrategyTest {

    @Test
    void defaultRulePreservesExistingDeliveryFee() {
        DeliveryCostService service = new DeliveryCostService();
        assertEquals(10.0, service.calculateDeliveryCost(5.0), 0.001);
        assertEquals(0.0, service.calculateDeliveryCost(0.0), 0.001);
    }

    @Test
    void configurableDistanceRateIsApplied() {
        DeliveryCostService service = new DeliveryCostService(
                new PerKilometerDeliveryPricing(3.0));

        assertEquals(15.0, service.calculateDeliveryCost(5.0), 0.001);
    }

    @Test
    void injectedStrategyIsCalled() {
        DeliveryPricingStrategy strategy =
                mock(DeliveryPricingStrategy.class);

        when(strategy.calculateDeliveryCost(5.0))
                .thenReturn(12.0);

        DeliveryCostService service =
                new DeliveryCostService(strategy);

        assertEquals(12.0, service.calculateDeliveryCost(5.0), 0.001);
        verify(strategy).calculateDeliveryCost(5.0);
    }

    @Test
    void badDistancesAreRejected() {
        DeliveryCostService service = new DeliveryCostService();

        assertThrows(IllegalArgumentException.class,
                () -> service.calculateDeliveryCost(-1));

        assertThrows(IllegalArgumentException.class,
                () -> service.calculateDeliveryCost(Double.NaN));

        assertThrows(IllegalArgumentException.class,
                () -> service.calculateDeliveryCost(
                        Double.POSITIVE_INFINITY));
    }

    @Test
    void nullStrategyIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new DeliveryCostService(null));
    }

    @Test
    void finalBillUsesSelectedDeliveryPricingStrategy() {
        Restaurant restaurant =
                new Restaurant("Pizza House", true, 20, "City");

        MenuItem pizza = new MenuItem("Pizza", 50, true);
        restaurant.addMenuItem(pizza);

        Order order = new OrderService().placeOrder(
                restaurant,
                Arrays.asList(new OrderItem(pizza, 2)),
                "Main Street",
                "City");

        PricingService service = new PricingService(
                new DeliveryCostService(
                        new PerKilometerDeliveryPricing(3.0)));

        assertEquals(115.0,
                service.calculateFinalBill(
                        order, new NormalPricing(), 5.0),
                0.001);

        assertEquals(15.0, order.getDeliveryFee(), 0.001);
    }
}
