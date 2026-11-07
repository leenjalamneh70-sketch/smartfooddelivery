
package smart_food_delivery.service;


import java.util.Map;
import java.util.IdentityHashMap;
import java.util.ArrayList;
import java.util.List;

import smart_food_delivery.domain.*;

/**
 * Manages driver assignment and order delivery status
 * in the Smart Food Delivery Management System.
 *
 * Uses a driver selection strategy to choose an eligible
 * driver based on delivery distance and order size.
 *
 * Implements the Observer Pattern by allowing observers
 * to register and receive notifications when a driver
 * is assigned or an order status changes.
 *
 * Maintains the existing NotificationService to preserve
 * compatibility with the original notification system.
 */
public class DeliveryService {

    private DriverSelectionStrategy strategy;
    private NotificationService notificationService;
    private final EmailNotificationService emailNotificationService;
    // Registered observers for order-related events.
    private final List<OrderObserver> observers = new ArrayList<>();

    private final Map<Order, List<OrderObserver>> customerObservers =
        new IdentityHashMap<>();

    private final Map<Restaurant, List<OrderObserver>> restaurantObservers =
        new IdentityHashMap<>();

    // A driver observer belongs to the specific order assigned to that driver.
    private final Map<Order, OrderObserver> assignedDriverObservers =
        new IdentityHashMap<>();



    /**
     * Creates a delivery service with a driver selection
     * strategy and a notification service.
     *
     * @param strategy strategy used to select drivers
     * @param notificationService service used for notifications
     * @throws IllegalArgumentException if a dependency is null
     */

/**
 * Original constructor kept for compatibility
 * with existing tests and system components.
 */
public DeliveryService(
        DriverSelectionStrategy strategy,
        NotificationService notificationService) {

    this(strategy, notificationService, null);
}

/**
 * Creates a delivery service with optional
 * real email notifications.
 */
public DeliveryService(
        DriverSelectionStrategy strategy,
        NotificationService notificationService,
        EmailNotificationService emailNotificationService) {

    if (strategy == null || notificationService == null) {
        throw new IllegalArgumentException(
                "Services cannot be null");
    }

    this.strategy = strategy;
    this.notificationService = notificationService;
    this.emailNotificationService = emailNotificationService;
}


    /**
     * Registers an observer for order-related events.
     *
     * The same observer cannot be registered twice.
     *
     * @param observer observer to register
     * @throws IllegalArgumentException if observer is null
     */
    public void addObserver(OrderObserver observer) {

        if (observer == null) {
            throw new IllegalArgumentException(
                "Observer cannot be null");
        }

        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /**
     * Removes an observer from the registered list.
     *
     * @param observer observer to remove
     */
    public void removeObserver(OrderObserver observer) {

        observers.remove(observer);
    }

    /**
     * Sends an event notification to all registered
     * observers.
     *
     * A copy of the list is used to prevent modification
     * problems during notification.
     *
     * @param message notification message
     */


private void notifyObservers(Order order, String message) {

    // Global observers
    for (OrderObserver observer : new ArrayList<>(observers)) {
        observer.update(message);
    }

    // Customer observers
    List<OrderObserver> customers = customerObservers.get(order);

    if (customers != null) {
        for (OrderObserver observer : new ArrayList<>(customers)) {
            observer.update(message);
        }
    }

    // Notify only the observer of this order's assigned driver.
    OrderObserver assignedDriverObserver = assignedDriverObservers.get(order);
    if (assignedDriverObserver != null) {
        assignedDriverObserver.update(message);
    }

    // Restaurant observers
    if (order != null && order.getRestaurant() != null) {

        List<OrderObserver> restaurants =
                restaurantObservers.get(order.getRestaurant());

        if (restaurants != null) {
            for (OrderObserver observer : new ArrayList<>(restaurants)) {
                observer.update(message);
            }
        }
    }
}



/**
 * Sends a real email notification to the customer
 * when email notifications are enabled.
 */
private void sendCustomerEmail(
        Order order, String subject, String message) {

    if (emailNotificationService == null) {
        return;
    }

    if (order.getCustomerEmail() == null
            || order.getCustomerEmail().isBlank()) {
        throw new IllegalStateException(
                "Customer email is missing for order #"
                        + order.getId());
    }

    emailNotificationService.sendEmail(
            order.getCustomerEmail(),
            subject,
            message);
}


/**
 * Attempts to send an email without interrupting
 * the delivery workflow if sending fails.
 */
private void sendCustomerEmailSafely(
        Order order, String subject, String message) {

    try {
        sendCustomerEmail(order, subject, message);

    } catch (IllegalStateException e) {
        System.err.println(
                "Email notification failed for order #"
                + order.getId() + ": " + e.getMessage());
    }
}

    /**
     * Assigns an eligible driver to an order.
     *
     * Calculates the total quantity of ordered items
     * and checks driver eligibility.
     *
     * Only eligible drivers are passed to the selection
     * strategy.
     *
     * After successful assignment, the driver becomes
     * unavailable and all observers are notified.
     *
     * @param order order requiring a delivery driver
     * @param drivers available driver candidates
     * @return true if a driver was assigned, otherwise false
     */
    public boolean assignDriver(Order order, List<Driver> drivers) {

        if (order == null || drivers == null
                || order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.DELIVERED
                || order.getAssignedDriver() != null) {
            return false;
        }

        double distance = order.getDeliveryDistance();

        // Calculate the total quantity of ordered items.
        int orderSize = 0;

        for (OrderItem item : order.getItems()) {
            orderSize += item.getQuantity();
        }

        List<Driver> eligibleDrivers = new ArrayList<>();

        for (Driver driver : drivers) {

            if (driver != null
                    && driver.canDeliver(distance, orderSize)) {

                eligibleDrivers.add(driver);
            }
        }

        if (eligibleDrivers.isEmpty()) {
            return false;
        }

        Driver driver = strategy.selectDriver(eligibleDrivers);

        if (driver == null
                || !eligibleDrivers.contains(driver)
                || !driver.canDeliver(distance, orderSize)) {
            return false;
        }
        if (emailNotificationService != null
                && (order.getCustomerEmail() == null
                    || order.getCustomerEmail().isBlank())) {

            throw new IllegalStateException(
                    "Customer email is missing for order #"
                            + order.getId());
        }

        order.setAssignedDriver(driver);
        driver.setAvailable(false);

        // Subscribe the assigned driver before publishing the assignment event.
        assignedDriverObservers.put(order, new DriverOrderObserver());

        // Notify the existing notification service
        // and all registered observers.
        String message = "Driver " + driver.getName()
                + " assigned to order #" + order.getId();


notificationService.sendNotification(message);
notifyObservers(order, message);

sendCustomerEmail(
        order,
        "Driver Assigned - Order #" + order.getId(),
        "Hello,\n\n"
        + "A delivery driver has been assigned to your order #"
        + order.getId() + ".\n"
        + "Driver: " + driver.getName() + "\n\n"
        + "Thank you for using Smart Food Delivery!"
);

return true;

    }

    /**
     * Updates the status of an order according to
     * the allowed delivery workflow.
     *
     * Valid transitions:
     *
     * PENDING -> CONFIRMED
     * CONFIRMED -> PREPARING
     * PREPARING -> READY
     * READY -> OUT_FOR_DELIVERY
     * OUT_FOR_DELIVERY -> DELIVERED
     *
     * An order must have an assigned driver before
     * moving to OUT_FOR_DELIVERY.
     *
     * A notification is sent after every successful
     * status change.
     *
     * When an order is delivered, the assigned driver
     * becomes available again.
     *
     * @param order order to update
     * @param newStatus requested order status
     * @throws IllegalArgumentException if an argument is null
     * @throws IllegalStateException if the transition is invalid
     */
    public void updateOrderStatus(
            Order order,
            OrderStatus newStatus) {

        if (order == null || newStatus == null) {
            throw new IllegalArgumentException(
                "Invalid order or status");
        }

        OrderStatus current = order.getStatus();

        if (current == OrderStatus.CANCELLED
                || current == OrderStatus.DELIVERED) {

            throw new IllegalStateException(
                "Order cannot be modified");
        }

        boolean valid = false;

        switch (current) {

            case PENDING:
                valid = newStatus == OrderStatus.CONFIRMED;
                break;

            case CONFIRMED:
                valid = newStatus == OrderStatus.PREPARING;
                break;

            case PREPARING:
                valid = newStatus == OrderStatus.READY;
                break;

            case READY:
                valid = newStatus == OrderStatus.OUT_FOR_DELIVERY
                        && order.getAssignedDriver() != null;
                break;

            case OUT_FOR_DELIVERY:
                valid = newStatus == OrderStatus.DELIVERED;
                break;

            default:
                valid = false;
        }

        if (!valid) {
            throw new IllegalStateException(
                "Invalid status transition");
        }

if (emailNotificationService != null
        && (newStatus == OrderStatus.OUT_FOR_DELIVERY
            || newStatus == OrderStatus.DELIVERED)
        && (order.getCustomerEmail() == null
            || order.getCustomerEmail().isBlank())) {

    throw new IllegalStateException(
            "Customer email is missing for order #"
                    + order.getId());
}


        order.setStatus(newStatus);

        // Notify the existing notification service
        // and all registered observers.
        String message = "Order #" + order.getId()
                + " status changed to " + newStatus;

        notificationService.sendNotification(message);
        notifyObservers(order, message);

if (newStatus == OrderStatus.OUT_FOR_DELIVERY) {

    sendCustomerEmail(
            order,
            "Out for Delivery - Order #" + order.getId(),
            "Hello,\n\n"
            + "Your order #" + order.getId()
            + " is now out for delivery.\n"
            + "Your driver is on the way!\n\n"
            + "Thank you for using Smart Food Delivery!"
    );

} else if (newStatus == OrderStatus.DELIVERED) {

    sendCustomerEmail(
            order,
            "Order Delivered - Order #" + order.getId(),
            "Hello,\n\n"
            + "Your order #" + order.getId()
            + " has been delivered successfully.\n\n"
            + "Thank you for using Smart Food Delivery!"
    );
}


        // Make the driver available after delivery.
        if (newStatus == OrderStatus.DELIVERED) {

            if (order.getAssignedDriver() != null) {
                order.getAssignedDriver().setAvailable(true);
            }
            // No more delivery updates are expected for a completed order.
            assignedDriverObservers.remove(order);
        }
    }

public void addCustomerObserver(
        Order order, OrderObserver observer) {

    if (order == null || observer == null) {
        throw new IllegalArgumentException(
                "Order and customer observer cannot be null");
    }

    List<OrderObserver> subscribers = customerObservers.get(order);

    if (subscribers == null) {
        subscribers = new ArrayList<>();
        customerObservers.put(order, subscribers);
    }

    if (!subscribers.contains(observer)) {
        subscribers.add(observer);
    }
}

public void removeCustomerObserver(
        Order order, OrderObserver observer) {

    List<OrderObserver> subscribers = customerObservers.get(order);

    if (subscribers != null) {
        subscribers.remove(observer);

        if (subscribers.isEmpty()) {
            customerObservers.remove(order);
        }
    }
}

public void addRestaurantObserver(
        Restaurant restaurant, OrderObserver observer) {

    if (restaurant == null || observer == null) {
        throw new IllegalArgumentException(
                "Restaurant and observer cannot be null");
    }

    List<OrderObserver> subscribers =
            restaurantObservers.get(restaurant);

    if (subscribers == null) {
        subscribers = new ArrayList<>();
        restaurantObservers.put(restaurant, subscribers);
    }

    if (!subscribers.contains(observer)) {
        subscribers.add(observer);
    }
}

public void removeRestaurantObserver(
        Restaurant restaurant, OrderObserver observer) {

    List<OrderObserver> subscribers =
            restaurantObservers.get(restaurant);

    if (subscribers != null) {
        subscribers.remove(observer);

        if (subscribers.isEmpty()) {
            restaurantObservers.remove(restaurant);
        }
    }
}

}
