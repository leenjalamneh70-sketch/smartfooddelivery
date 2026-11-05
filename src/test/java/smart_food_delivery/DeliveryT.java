package smart_food_delivery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import smart_food_delivery.domain.*;
import smart_food_delivery.service.*;

/**
 * Extra tests for Sprint 3: driver assignment, driver selection
 * strategies, status notifications and customer email notifications.
 */
class DeliveryT {

    private Order order;
    private NotificationService notifications;
    private EmailNotificationService email;

    @BeforeEach
    void setup() {
        Restaurant restaurant =
                new Restaurant("Pizza House", true, 20, "City");
        MenuItem pizza = new MenuItem("Pizza", 30, true);
        restaurant.addMenuItem(pizza);

        order = new OrderService().placeOrder(
                restaurant,
                Arrays.asList(new OrderItem(pizza, 1)),
                "Main Street", "City");
        order.setCustomerEmail("customer@example.com");

        notifications = mock(NotificationService.class);
        email = mock(EmailNotificationService.class);
    }

    private DeliveryService nearestService() {
        return new DeliveryService(
                new NearestDriverStrategy(), notifications, email);
    }

    // ---------- US3.1 Assign a driver ----------

    @Test
    void testAssignedDriverBecomesBusyAndIsRecorded() {
        Driver driver = new Driver("Ali", true, 3, 10);

        assertTrue(nearestService().assignDriver(
                order, Arrays.asList(driver)));

        assertSame(driver, order.getAssignedDriver());
        assertFalse(driver.isAvailable());
    }

    @Test
    void testOnlyAvailableDriverIsChosen() {
        Driver busy = new Driver("Busy", false, 1, 1);
        Driver free = new Driver("Free", true, 9, 30);

        assertTrue(nearestService().assignDriver(
                order, Arrays.asList(busy, free)));

        assertSame(free, order.getAssignedDriver());
        assertFalse(free.isAvailable());
    }

    @Test
    void testAssignmentRejectedWhenNoDriverIsAvailable() {
        Driver busy1 = new Driver("A", false, 1, 1);
        Driver busy2 = new Driver("B", false, 2, 2);

        assertFalse(nearestService().assignDriver(
                order, Arrays.asList(busy1, busy2)));

        assertNull(order.getAssignedDriver());
        verifyNoInteractions(notifications);
        verifyNoInteractions(email);
    }

    // ---------- US3.2 Driver selection strategies ----------

    @Test
    void testNearestStrategyChoosesSmallestDistance() {
        Driver far = new Driver("Far", true, 9, 5);
        Driver near = new Driver("Near", true, 1, 50);

        assertSame(near, new NearestDriverStrategy()
                .selectDriver(Arrays.asList(far, near)));
    }

    @Test
    void testFastestStrategyChoosesSmallestTime() {
        Driver slow = new Driver("Slow", true, 1, 40);
        Driver quick = new Driver("Quick", true, 9, 6);

        assertSame(quick, new FastestDriverStrategy()
                .selectDriver(Arrays.asList(slow, quick)));
    }

    @Test
    void testStrategiesDifferForTheSameDrivers() {
        Driver near = new Driver("Near", true, 1, 40);
        Driver quick = new Driver("Quick", true, 9, 6);
        List<Driver> drivers = Arrays.asList(near, quick);

        assertSame(near, new NearestDriverStrategy().selectDriver(drivers));
        assertSame(quick, new FastestDriverStrategy().selectDriver(drivers));
    }

    @Test
    void testStrategiesIgnoreBusyAndNullDrivers() {
        Driver busy = new Driver("Busy", false, 1, 1);
        Driver free = new Driver("Free", true, 8, 20);
        List<Driver> drivers = Arrays.asList(null, busy, free);

        assertSame(free, new NearestDriverStrategy().selectDriver(drivers));
        assertSame(free, new FastestDriverStrategy().selectDriver(drivers));
    }

    @Test
    void testStrategiesReturnNullWhenNothingToChoose() {
        assertNull(new NearestDriverStrategy().selectDriver(null));
        assertNull(new FastestDriverStrategy().selectDriver(null));
        assertNull(new NearestDriverStrategy()
                .selectDriver(Collections.<Driver>emptyList()));
        assertNull(new FastestDriverStrategy()
                .selectDriver(Collections.<Driver>emptyList()));
    }

    @Test
    void testTieKeepsTheFirstDriver() {
        Driver first = new Driver("First", true, 4, 10);
        Driver second = new Driver("Second", true, 4, 10);
        List<Driver> drivers = Arrays.asList(first, second);

        assertSame(first, new NearestDriverStrategy().selectDriver(drivers));
        assertSame(first, new FastestDriverStrategy().selectDriver(drivers));
    }

    @Test
    void testOnlyEligibleDriversAreConsidered() {
        order.setDeliveryDistance(10);

        // The bicycle is the nearest driver but cannot travel 10 km.
        Driver bicycle = new BicycleDriver("Bike", true, 1, 5);
        Driver car = new CarDriver("Car", true, 20, 30);

        assertTrue(nearestService().assignDriver(
                order, Arrays.asList(bicycle, car)));

        assertSame(car, order.getAssignedDriver());
        assertTrue(bicycle.isAvailable());
    }

    @Test
    void testAssignmentRejectedWhenNoDriverIsEligible() {
        order.setDeliveryDistance(10);
        Driver bicycle = new BicycleDriver("Bike", true, 1, 5);

        assertFalse(nearestService().assignDriver(
                order, Arrays.asList(bicycle)));

        assertNull(order.getAssignedDriver());
        assertTrue(bicycle.isAvailable());
    }

    // ---------- US3.3 Status notifications (mocked service) ----------

    @Test
    void testEveryStatusChangeSendsANotification() {
        DeliveryService service = nearestService();
        service.assignDriver(order,
                Arrays.asList(new Driver("Ali", true, 3, 10)));

        service.updateOrderStatus(order, OrderStatus.CONFIRMED);
        service.updateOrderStatus(order, OrderStatus.PREPARING);
        service.updateOrderStatus(order, OrderStatus.READY);
        service.updateOrderStatus(order, OrderStatus.OUT_FOR_DELIVERY);
        service.updateOrderStatus(order, OrderStatus.DELIVERED);

        String id = "Order #" + order.getId() + " status changed to ";
        verify(notifications).sendNotification(id + "CONFIRMED");
        verify(notifications).sendNotification(id + "PREPARING");
        verify(notifications).sendNotification(id + "READY");
        verify(notifications).sendNotification(id + "OUT_FOR_DELIVERY");
        verify(notifications).sendNotification(id + "DELIVERED");
        // 5 status changes + 1 driver assignment
        verify(notifications, times(6)).sendNotification(anyString());
    }

    @Test
    void testInvalidTransitionSendsNoNotification() {
        DeliveryService service = nearestService();

        assertThrows(IllegalStateException.class, () ->
                service.updateOrderStatus(order, OrderStatus.DELIVERED));

        verifyNoInteractions(notifications);
        verifyNoInteractions(email);
    }

    // ---------- US3.4 Customer notifications ----------

    @Test
    void testNoEmailForStatusesThatAreNotCustomerEvents() {
        DeliveryService service = nearestService();

        service.updateOrderStatus(order, OrderStatus.CONFIRMED);
        service.updateOrderStatus(order, OrderStatus.PREPARING);
        service.updateOrderStatus(order, OrderStatus.READY);

        verifyNoInteractions(email);
    }

    /** @Test
    void testNoEmailWhenCustomerHasNoEmailAddress() {
        Restaurant restaurant =
                new Restaurant("Burger House", true, 10, "City");
        MenuItem burger = new MenuItem("Burger", 20, true);
        restaurant.addMenuItem(burger);
        Order noEmailOrder = new OrderService().placeOrder(
                restaurant, Arrays.asList(new OrderItem(burger, 1)),
                "Main Street", "City");

        Driver driver = new Driver("Ali", true, 3, 10);

        assertTrue(nearestService().assignDriver(
                noEmailOrder, Arrays.asList(driver)));

        verify(notifications).sendNotification(
                "Driver Ali assigned to order #" + noEmailOrder.getId());
        verifyNoInteractions(email);
    }**/

    /**@Test
    void testEmailFailureDoesNotStopTheDelivery() {
        doThrow(new IllegalStateException("mail server down"))
                .when(email)
                .sendEmail(anyString(), anyString(), anyString());

        DeliveryService service = nearestService();
        Driver driver = new Driver("Ali", true, 3, 10);

        assertTrue(service.assignDriver(order, Arrays.asList(driver)));

        service.updateOrderStatus(order, OrderStatus.CONFIRMED);
        service.updateOrderStatus(order, OrderStatus.PREPARING);
        service.updateOrderStatus(order, OrderStatus.READY);
        service.updateOrderStatus(order, OrderStatus.OUT_FOR_DELIVERY);
        service.updateOrderStatus(order, OrderStatus.DELIVERED);

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertTrue(driver.isAvailable());
    }**/

    @Test
    void testDriverEmailMentionsTheDriverName() {
        nearestService().assignDriver(order,
                Arrays.asList(new Driver("Ali", true, 3, 10)));

        verify(email).sendEmail(
                eq("customer@example.com"),
                eq("Driver Assigned - Order #" + order.getId()),
                contains("Ali"));
    }

    @Test
    void testDeliveryServiceWorksWithoutAnEmailService() {
        DeliveryService withoutEmail = new DeliveryService(
                new NearestDriverStrategy(), notifications);

        assertTrue(withoutEmail.assignDriver(order,
                Arrays.asList(new Driver("Ali", true, 3, 10))));

        verifyNoInteractions(email);
    }
}