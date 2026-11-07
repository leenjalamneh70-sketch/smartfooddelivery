package smart_food_delivery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import smart_food_delivery.domain.Driver;
import smart_food_delivery.domain.MenuItem;
import smart_food_delivery.domain.Order;
import smart_food_delivery.domain.OrderItem;
import smart_food_delivery.domain.OrderStatus;
import smart_food_delivery.domain.Restaurant;
import smart_food_delivery.service.DeliveryService;
import smart_food_delivery.service.NearestDriverStrategy;
import smart_food_delivery.service.NotificationService;
import smart_food_delivery.service.OrderService;

class DriverOrderObserverTest {

    @Test
    void assignedDriverReceivesOnlyItsOwnOrderNotifications() {
        Restaurant restaurant = new Restaurant("Pizza House", true, 20, "City");
        MenuItem pizza = new MenuItem("Pizza", 30, true);
        restaurant.addMenuItem(pizza);

        OrderService orderService = new OrderService();
        Order first = orderService.placeOrder(
                restaurant, Arrays.asList(new OrderItem(pizza, 1)),
                "Main Street", "City");
        Order second = orderService.placeOrder(
                restaurant, Arrays.asList(new OrderItem(pizza, 1)),
                "Second Street", "City");

        NotificationService notifications = mock(NotificationService.class);
        DeliveryService service = new DeliveryService(
                new NearestDriverStrategy(), notifications);
        Driver driver = new Driver("Sara", true, 2, 10);

        PrintStream original = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(output)) {
            System.setOut(capture);
            assertTrue(service.assignDriver(first, Arrays.asList(driver)));
            service.updateOrderStatus(first, OrderStatus.CONFIRMED);
            service.updateOrderStatus(second, OrderStatus.CONFIRMED);
        } finally {
            System.setOut(original);
        }

        String log = new String(output.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(log.contains("Driver notification: Driver Sara assigned to order #"
                + first.getId()));
        assertTrue(log.contains("Driver notification: Order #" + first.getId()
                + " status changed to CONFIRMED"));
        assertFalse(log.contains("Driver notification: Order #" + second.getId()));
        verify(notifications).sendNotification(
                "Driver Sara assigned to order #" + first.getId());
    }
}
