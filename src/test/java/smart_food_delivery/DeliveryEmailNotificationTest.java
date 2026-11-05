
package smart_food_delivery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import smart_food_delivery.domain.*;
import smart_food_delivery.service.*;

class DeliveryEmailNotificationTest {

    @Test
    void testThreeDeliveryEmails() {

        Restaurant restaurant =
                new Restaurant("Pizza House", true, 20, "City");

        MenuItem pizza = new MenuItem("Pizza", 30, true);
        restaurant.addMenuItem(pizza);

        OrderService orderService = new OrderService();

        Order order = orderService.placeOrder(
                restaurant,
                Arrays.asList(new OrderItem(pizza, 1)),
                "Main Street",
                "City"
        );

        order.setCustomerEmail("customer@example.com");

        NotificationService notifications =
                mock(NotificationService.class);

        EmailNotificationService emailService =
                mock(EmailNotificationService.class);

        DeliveryService service = new DeliveryService(
                new NearestDriverStrategy(),
                notifications,
                emailService
        );

        Driver driver = new Driver("Ali", true, 3, 10);

        assertTrue(service.assignDriver(
                order, Arrays.asList(driver)));

        service.updateOrderStatus(order, OrderStatus.CONFIRMED);
        service.updateOrderStatus(order, OrderStatus.PREPARING);
        service.updateOrderStatus(order, OrderStatus.READY);
        service.updateOrderStatus(order, OrderStatus.OUT_FOR_DELIVERY);
        service.updateOrderStatus(order, OrderStatus.DELIVERED);

        assertEquals(OrderStatus.DELIVERED, order.getStatus());

        verify(emailService).sendEmail(
                eq("customer@example.com"),
                eq("Driver Assigned - Order #" + order.getId()),
                anyString()
        );

        verify(emailService).sendEmail(
                eq("customer@example.com"),
                contains("Out for Delivery"),
                anyString()
        );

        verify(emailService).sendEmail(
                eq("customer@example.com"),
                contains("Delivered"),
                anyString()
        );

        verify(emailService, times(3))
                .sendEmail(anyString(), anyString(), anyString());
    }
}
