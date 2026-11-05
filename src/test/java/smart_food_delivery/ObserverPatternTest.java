
package smart_food_delivery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import smart_food_delivery.domain.Driver;
import smart_food_delivery.domain.Order;
import smart_food_delivery.domain.OrderStatus;
import smart_food_delivery.domain.Restaurant;

import smart_food_delivery.service.CustomerOrderObserver;
import smart_food_delivery.service.RestaurantOrderObserver;
import smart_food_delivery.service.DeliveryService;
import smart_food_delivery.service.DriverSelectionStrategy;
import smart_food_delivery.service.NotificationService;
import smart_food_delivery.service.OrderObserver;

class ObserverPatternTest {

    private DeliveryService deliveryService;
    private NotificationService notificationService;
    private OrderObserver observer1;
    private OrderObserver observer2;
    private Order order;

    @BeforeEach
    void setup() {

        DriverSelectionStrategy strategy =
            mock(DriverSelectionStrategy.class);

        notificationService =
            mock(NotificationService.class);

        observer1 = mock(OrderObserver.class);
        observer2 = mock(OrderObserver.class);

        order = mock(Order.class);

        when(order.getStatus())
            .thenReturn(OrderStatus.PENDING);

        when(order.getId())
            .thenReturn(1);

        deliveryService = new DeliveryService(
            strategy,
            notificationService
        );
    }

    @Test
    void testObserverReceivesNotification() {

        deliveryService.addObserver(observer1);

        deliveryService.updateOrderStatus(
            order,
            OrderStatus.CONFIRMED
        );

        verify(observer1).update(
            "Order #1 status changed to CONFIRMED"
        );

        verify(notificationService).sendNotification(
            "Order #1 status changed to CONFIRMED"
        );
    }

    @Test
    void testMultipleObserversReceiveNotification() {

        deliveryService.addObserver(observer1);
        deliveryService.addObserver(observer2);

        deliveryService.updateOrderStatus(
            order,
            OrderStatus.CONFIRMED
        );

        verify(observer1).update(
            "Order #1 status changed to CONFIRMED"
        );

        verify(observer2).update(
            "Order #1 status changed to CONFIRMED"
        );
    }

    @Test
    void testRemovedObserverDoesNotReceiveNotification() {

        deliveryService.addObserver(observer1);
        deliveryService.addObserver(observer2);

        deliveryService.removeObserver(observer1);

        deliveryService.updateOrderStatus(
            order,
            OrderStatus.CONFIRMED
        );

        verifyNoInteractions(observer1);

        verify(observer2).update(
            "Order #1 status changed to CONFIRMED"
        );
    }

    @Test
    void testDuplicateObserverReceivesOnlyOneNotification() {

        deliveryService.addObserver(observer1);
        deliveryService.addObserver(observer1);

        deliveryService.updateOrderStatus(
            order,
            OrderStatus.CONFIRMED
        );

        verify(observer1, times(1)).update(
            "Order #1 status changed to CONFIRMED"
        );
    }

    @Test
    void testNullObserverRejected() {

        assertThrows(IllegalArgumentException.class, () ->
            deliveryService.addObserver(null)
        );
    }

    @Test
    void testNoObserversStillUsesNotificationService() {

        deliveryService.updateOrderStatus(
            order,
            OrderStatus.CONFIRMED
        );

        verify(notificationService).sendNotification(
            "Order #1 status changed to CONFIRMED"
        );
    }

    @Test
    void testInvalidStatusDoesNotNotifyObservers() {

        deliveryService.addObserver(observer1);

        assertThrows(IllegalStateException.class, () ->
            deliveryService.updateOrderStatus(
                order,
                OrderStatus.DELIVERED
            )
        );

        verifyNoInteractions(observer1);
        verifyNoInteractions(notificationService);
    }

    @Test
    void testObserverReceivesDriverAssignmentNotification() {

        Driver driver = mock(Driver.class);

        when(driver.canDeliver(anyDouble(), anyInt()))
            .thenReturn(true);

        when(driver.getName())
            .thenReturn("Ahmad");

        when(order.getDeliveryDistance())
            .thenReturn(5.0);

        when(order.getItems())
            .thenReturn(Collections.emptyList());

        DriverSelectionStrategy strategy =
            mock(DriverSelectionStrategy.class);

        when(strategy.selectDriver(anyList()))
            .thenReturn(driver);

        DeliveryService service = new DeliveryService(
            strategy,
            notificationService
        );

        service.addObserver(observer1);

        boolean assigned = service.assignDriver(
            order,
            Arrays.asList(driver)
        );

        assertTrue(assigned);

        verify(observer1).update(
            "Driver Ahmad assigned to order #1"
        );

        verify(notificationService).sendNotification(
            "Driver Ahmad assigned to order #1"
        );

        verify(driver).setAvailable(false);
    }
    @Test
    void customerObserverReceivesStatusChanges() {
        NotificationService customerChannel = mock(NotificationService.class);
        CustomerOrderObserver customer = new CustomerOrderObserver(customerChannel);
        deliveryService.addCustomerObserver(order, customer);

        deliveryService.updateOrderStatus(order, OrderStatus.CONFIRMED);

        verify(customerChannel).sendNotification(
                "Customer notification: Order #1 status changed to CONFIRMED");
    }

    @Test
    void customerObserverDoesNotReceiveOtherOrdersEvents() {
        Order secondOrder = mock(Order.class);
        when(secondOrder.getStatus()).thenReturn(OrderStatus.PENDING);
        when(secondOrder.getId()).thenReturn(2);

        NotificationService customer1 = mock(NotificationService.class);
        NotificationService customer2 = mock(NotificationService.class);
        deliveryService.addCustomerObserver(order, new CustomerOrderObserver(customer1));
        deliveryService.addCustomerObserver(secondOrder, new CustomerOrderObserver(customer2));

        deliveryService.updateOrderStatus(order, OrderStatus.CONFIRMED);

        verify(customer1).sendNotification(
                "Customer notification: Order #1 status changed to CONFIRMED");
        verifyNoInteractions(customer2);

        deliveryService.updateOrderStatus(secondOrder, OrderStatus.CONFIRMED);
        verify(customer2).sendNotification(
                "Customer notification: Order #2 status changed to CONFIRMED");
        verifyNoMoreInteractions(customer1);
    }

    @Test
    void customerObserverCanBeRemovedAndCannotBeRegisteredTwice() {
        NotificationService customerChannel = mock(NotificationService.class);
        CustomerOrderObserver customer = new CustomerOrderObserver(customerChannel);
        deliveryService.addCustomerObserver(order, customer);
        deliveryService.addCustomerObserver(order, customer);

        deliveryService.updateOrderStatus(order, OrderStatus.CONFIRMED);
        verify(customerChannel, times(1)).sendNotification(anyString());

        deliveryService.removeCustomerObserver(order, customer);
        deliveryService.updateOrderStatus(order, OrderStatus.CONFIRMED);
        verify(customerChannel, times(1)).sendNotification(anyString());
    }

    @Test
    void customerObserverIsNotifiedWhenDriverIsAssigned() {
        NotificationService customerChannel = mock(NotificationService.class);
        Driver driver = mock(Driver.class);
        when(driver.canDeliver(anyDouble(), anyInt())).thenReturn(true);
        when(driver.getName()).thenReturn("Ali");
        when(order.getDeliveryDistance()).thenReturn(5.0);
        when(order.getItems()).thenReturn(Collections.emptyList());

        DriverSelectionStrategy assignStrategy = mock(DriverSelectionStrategy.class);
        when(assignStrategy.selectDriver(anyList())).thenReturn(driver);
        DeliveryService service = new DeliveryService(assignStrategy, notificationService);
        service.addCustomerObserver(order, new CustomerOrderObserver(customerChannel));

        assertTrue(service.assignDriver(order, Arrays.asList(driver)));
        verify(customerChannel).sendNotification(
                "Customer notification: Driver Ali assigned to order #1");
    }

    @Test
    void invalidCustomerObserverRegistrationIsRejected() {
        OrderObserver observer = mock(OrderObserver.class);
        assertThrows(IllegalArgumentException.class,
                () -> deliveryService.addCustomerObserver(null, observer));
        assertThrows(IllegalArgumentException.class,
                () -> deliveryService.addCustomerObserver(order, null));
        assertThrows(IllegalArgumentException.class,
                () -> new CustomerOrderObserver(null));
    }


    @Test
    void restaurantObserverReceivesOnlyItsOwnRestaurantUpdates() {
        Restaurant pizza = mock(Restaurant.class);
        Restaurant burger = mock(Restaurant.class);
        when(order.getRestaurant()).thenReturn(pizza);

        Order otherOrder = mock(Order.class);
        when(otherOrder.getStatus()).thenReturn(OrderStatus.PENDING);
        when(otherOrder.getId()).thenReturn(2);
        when(otherOrder.getRestaurant()).thenReturn(burger);

        NotificationService pizzaChannel = mock(NotificationService.class);
        NotificationService burgerChannel = mock(NotificationService.class);
        deliveryService.addRestaurantObserver(pizza, new RestaurantOrderObserver(pizzaChannel));
        deliveryService.addRestaurantObserver(burger, new RestaurantOrderObserver(burgerChannel));

        deliveryService.updateOrderStatus(order, OrderStatus.CONFIRMED);
        verify(pizzaChannel).sendNotification(
                "Restaurant notification: Order #1 status changed to CONFIRMED");
        verifyNoInteractions(burgerChannel);

        deliveryService.updateOrderStatus(otherOrder, OrderStatus.CONFIRMED);
        verify(burgerChannel).sendNotification(
                "Restaurant notification: Order #2 status changed to CONFIRMED");
        verifyNoMoreInteractions(pizzaChannel);
    }

    @Test
    void restaurantObserverReceivesAllOrdersFromTheSameRestaurant() {
        Restaurant pizza = mock(Restaurant.class);
        when(order.getRestaurant()).thenReturn(pizza);

        Order second = mock(Order.class);
        when(second.getStatus()).thenReturn(OrderStatus.PENDING);
        when(second.getId()).thenReturn(2);
        when(second.getRestaurant()).thenReturn(pizza);

        NotificationService channel = mock(NotificationService.class);
        deliveryService.addRestaurantObserver(pizza, new RestaurantOrderObserver(channel));

        deliveryService.updateOrderStatus(order, OrderStatus.CONFIRMED);
        deliveryService.updateOrderStatus(second, OrderStatus.CONFIRMED);

        verify(channel).sendNotification(
                "Restaurant notification: Order #1 status changed to CONFIRMED");
        verify(channel).sendNotification(
                "Restaurant notification: Order #2 status changed to CONFIRMED");
    }

    @Test
    void restaurantObserverIsNotRegisteredTwiceAndCanBeRemoved() {
        Restaurant pizza = mock(Restaurant.class);
        when(order.getRestaurant()).thenReturn(pizza);
        NotificationService channel = mock(NotificationService.class);
        RestaurantOrderObserver restaurantObserver = new RestaurantOrderObserver(channel);

        deliveryService.addRestaurantObserver(pizza, restaurantObserver);
        deliveryService.addRestaurantObserver(pizza, restaurantObserver);
        deliveryService.updateOrderStatus(order, OrderStatus.CONFIRMED);
        verify(channel, times(1)).sendNotification(anyString());

        deliveryService.removeRestaurantObserver(pizza, restaurantObserver);
        deliveryService.updateOrderStatus(order, OrderStatus.CONFIRMED);
        verifyNoMoreInteractions(channel);
    }

    @Test
    void restaurantObserverReceivesDriverAssignment() {
        Restaurant pizza = mock(Restaurant.class);
        when(order.getRestaurant()).thenReturn(pizza);
        when(order.getDeliveryDistance()).thenReturn(5.0);
        when(order.getItems()).thenReturn(Collections.emptyList());

        Driver driver = mock(Driver.class);
        when(driver.canDeliver(anyDouble(), anyInt())).thenReturn(true);
        when(driver.getName()).thenReturn("Ali");
        DriverSelectionStrategy selection = mock(DriverSelectionStrategy.class);
        when(selection.selectDriver(anyList())).thenReturn(driver);
        DeliveryService service = new DeliveryService(selection, notificationService);

        NotificationService channel = mock(NotificationService.class);
        service.addRestaurantObserver(pizza, new RestaurantOrderObserver(channel));
        assertTrue(service.assignDriver(order, Arrays.asList(driver)));
        verify(channel).sendNotification(
                "Restaurant notification: Driver Ali assigned to order #1");
    }

    @Test
    void restaurantObserverRejectsInvalidRegistrationAndInvalidStateDoesNotNotify() {
        Restaurant pizza = mock(Restaurant.class);
        OrderObserver observer = mock(OrderObserver.class);
        assertThrows(IllegalArgumentException.class,
                () -> deliveryService.addRestaurantObserver(null, observer));
        assertThrows(IllegalArgumentException.class,
                () -> deliveryService.addRestaurantObserver(pizza, null));
        assertThrows(IllegalArgumentException.class,
                () -> new RestaurantOrderObserver(null));

        when(order.getRestaurant()).thenReturn(pizza);
        NotificationService channel = mock(NotificationService.class);
        deliveryService.addRestaurantObserver(pizza, new RestaurantOrderObserver(channel));
        assertThrows(IllegalStateException.class,
                () -> deliveryService.updateOrderStatus(order, OrderStatus.DELIVERED));
        verifyNoInteractions(channel);
    }

}
