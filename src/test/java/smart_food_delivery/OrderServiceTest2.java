package smart_food_delivery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import smart_food_delivery.domain.*;
import smart_food_delivery.service.NotificationService;
import smart_food_delivery.service.OrderService;

/**
 * Extra tests for Sprint 2: placing orders, invalid orders,
 * delivery policies, cancelling, notifications and
 * orders placed by registered customers.
 */
class OrderServiceTest2 {

    private Restaurant restaurant;
    private MenuItem pizza;
    private MenuItem burger;
    private OrderService service;
    private User customer;

    @BeforeEach
    void setup() {
        restaurant = new Restaurant("Pizza House", true, 20, "City");
        pizza = new MenuItem("Pizza", 30, true);
        burger = new MenuItem("Burger", 15, true);
        restaurant.addMenuItem(pizza);
        restaurant.addMenuItem(burger);

        service = new OrderService();
        customer = new User("leen", "1234", "customer", "leen@mail.com");
    }

    private List<OrderItem> oneItem() {
        return Arrays.asList(new OrderItem(pizza, 1));
    }

    private Order place() {
        return service.placeOrder(
                restaurant, oneItem(), "Main Street", "City");
    }

    // ---------- US2.1 Place an order ----------

    @Test
    void testTotalOfSeveralItemsIsCorrect() {
        Order order = service.placeOrder(
                restaurant,
                Arrays.asList(new OrderItem(pizza, 2),
                              new OrderItem(burger, 3)),
                "Main Street", "City");

        assertEquals(105.0, order.getTotal(), 0.001);
        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    void testOrderKeepsDeliveryInformation() {
        Order order = place();

        assertEquals("Main Street", order.getDeliveryAddress());
        assertEquals("City", order.getDeliveryZone());
        assertSame(restaurant, order.getRestaurant());
        assertEquals(1, order.getItems().size());
    }

    @Test
    void testOrderIdsIncrease() {
        Order first = place();
        Order second = place();

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
        assertEquals(2, service.getOrders().size());
    }

    // ---------- US2.2 Prevent invalid orders ----------

    @Test
    void testNegativeQuantityRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                service.placeOrder(restaurant,
                        Arrays.asList(new OrderItem(pizza, -2)),
                        "Main Street", "City"));
    }

    @Test
    void testRejectedOrderIsNotStored() {
        assertThrows(IllegalArgumentException.class, () ->
                service.placeOrder(restaurant,
                        Collections.<OrderItem>emptyList(),
                        "Main Street", "City"));

        assertTrue(service.getOrders().isEmpty());
    }

    @Test
    void testOneUnavailableItemRejectsWholeOrder() {
        MenuItem soldOut = new MenuItem("Pasta", 25, false);
        restaurant.addMenuItem(soldOut);

        assertThrows(IllegalArgumentException.class, () ->
                service.placeOrder(restaurant,
                        Arrays.asList(new OrderItem(pizza, 1),
                                      new OrderItem(soldOut, 1)),
                        "Main Street", "City"));
    }

    // ---------- US2.3 Delivery policies ----------

    @Test
    void testOrderExactlyAtMinimumIsAccepted() {
        Restaurant exact = new Restaurant("Exact", true, 30, "City");
        exact.addMenuItem(pizza);

        Order order = service.placeOrder(
                exact, oneItem(), "Main Street", "City");

        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    void testZoneIsComparedIgnoringCaseAndSpaces() {
        Order order = service.placeOrder(
                restaurant, oneItem(), "Main Street", "  city ");

        assertNotNull(order);
    }

    // ---------- US2.4 Cancel an order ----------

    @Test
    void testCancelledOrderCannotBeCancelledAgain() {
        Order order = place();

        assertTrue(service.cancelOrder(order));
        assertFalse(service.cancelOrder(order));
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void testConfirmedOrderCannotBeCancelled() {
        Order order = place();
        OrderTestHelper.advanceTo(order, OrderStatus.CONFIRMED);

        assertFalse(service.cancelOrder(order));
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }

    @Test
    void testCancelReleasesAssignedDriver() {
        Order order = place();
        Driver driver = new Driver("Sam", false, 1, 5);
        order.setAssignedDriver(driver);

        assertTrue(service.cancelOrder(order));

        assertTrue(driver.isAvailable());
        assertNull(order.getAssignedDriver());
    }

    // ---------- Notifications (mocked) ----------

    @Test
    void testPlacingOrderSendsNotification() {
        NotificationService notifications =
                mock(NotificationService.class);
        OrderService notifying = new OrderService(notifications);

        notifying.placeOrder(restaurant, oneItem(), "Main Street", "City");

        verify(notifications).sendNotification(
                "Order #1 placed with status PENDING");
    }

    @Test
    void testCancellingOrderSendsNotification() {
        NotificationService notifications =
                mock(NotificationService.class);
        OrderService notifying = new OrderService(notifications);
        Order order = notifying.placeOrder(
                restaurant, oneItem(), "Main Street", "City");

        notifying.cancelOrder(order);

        verify(notifications).sendNotification(
                "Order #1 status changed to CANCELLED");
    }

    @Test
    void testRejectedOrderSendsNoNotification() {
        NotificationService notifications =
                mock(NotificationService.class);
        OrderService notifying = new OrderService(notifications);

        assertThrows(IllegalArgumentException.class, () ->
                notifying.placeOrder(restaurant,
                        Collections.<OrderItem>emptyList(),
                        "Main Street", "City"));

        verifyNoInteractions(notifications);
    }

    @Test
    void testFailedCancelSendsNoExtraNotification() {
        NotificationService notifications =
                mock(NotificationService.class);
        OrderService notifying = new OrderService(notifications);
        Order order = notifying.placeOrder(
                restaurant, oneItem(), "Main Street", "City");
        OrderTestHelper.advanceTo(order, OrderStatus.PREPARING);

        assertFalse(notifying.cancelOrder(order));

        verify(notifications, times(1)).sendNotification(anyString());
    }

    // ---------- Orders placed by a registered customer ----------

    @Test
    void testStandardOrderForCustomerStoresEmail() {
        StandardOrder order = service.placeStandardOrder(
                customer, restaurant, oneItem(),
                "Main Street", "City");

        assertEquals("leen@mail.com", order.getCustomerEmail());
        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    void testExpressOrderForCustomerStoresEmail() {
        ExpressOrder order = service.placeExpressOrder(
                customer, restaurant, oneItem(),
                "Main Street", "City", 10.0);

        assertEquals("leen@mail.com", order.getCustomerEmail());
        assertEquals(10.0, order.getExpressFee(), 0.001);
    }

    @Test
    void testScheduledOrderForCustomerStoresEmail() {
        Clock clock = Clock.fixed(
                Instant.parse("2030-01-01T10:00:00Z"),
                ZoneId.systemDefault());
        LocalDateTime future =
                LocalDateTime.now(clock).plusDays(1);

        ScheduledOrder order = service.placeScheduledOrder(
                customer, restaurant, oneItem(),
                "Main Street", "City", future, clock);

        assertEquals("leen@mail.com", order.getCustomerEmail());
        assertEquals(future, order.getScheduledTime());
    }

    @Test
    void testScheduledOrderForCustomerUsingSystemClock() {
        ScheduledOrder order = service.placeScheduledOrder(
                customer, restaurant, oneItem(),
                "Main Street", "City",
                LocalDateTime.now().plusDays(2));

        assertEquals("leen@mail.com", order.getCustomerEmail());
    }

    @Test
    void testScheduledOrderForCustomerWithPastTimeRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                service.placeScheduledOrder(
                        customer, restaurant, oneItem(),
                        "Main Street", "City",
                        LocalDateTime.now().minusDays(1)));
    }

    @Test
    void testNullCustomerRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                service.placeStandardOrder(
                        null, restaurant, oneItem(),
                        "Main Street", "City"));
        assertTrue(service.getOrders().isEmpty());
    }

    @Test
    void testManagerCannotPlaceOrder() {
        User manager = new User(
                "admin", "9999", "manager", "admin@mail.com");

        assertThrows(IllegalArgumentException.class, () ->
                service.placeStandardOrder(
                        manager, restaurant, oneItem(),
                        "Main Street", "City"));
        assertThrows(IllegalArgumentException.class, () ->
                service.placeExpressOrder(
                        manager, restaurant, oneItem(),
                        "Main Street", "City", 10.0));
        assertThrows(IllegalArgumentException.class, () ->
                service.placeScheduledOrder(
                        manager, restaurant, oneItem(),
                        "Main Street", "City",
                        LocalDateTime.now().plusDays(1)));
    }

    @Test
    void testCustomerWithoutEmailRejected() {
        User noEmail = new User("nabila", "5678", "customer");

        assertThrows(IllegalArgumentException.class, () ->
                service.placeStandardOrder(
                        noEmail, restaurant, oneItem(),
                        "Main Street", "City"));
    }

    @Test
    void testInvalidOrderFromCustomerStillRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                service.placeStandardOrder(
                        customer, restaurant,
                        Collections.<OrderItem>emptyList(),
                        "Main Street", "City"));
    }
}