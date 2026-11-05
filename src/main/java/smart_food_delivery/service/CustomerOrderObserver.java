
package smart_food_delivery.service;

/**
 * Receives customer-specific order notifications.
 */
public class CustomerOrderObserver implements OrderObserver {

    private final NotificationService customerNotificationService;

    public CustomerOrderObserver(
            NotificationService customerNotificationService) {

        if (customerNotificationService == null) {
            throw new IllegalArgumentException(
                    "Customer notification service cannot be null");
        }

        this.customerNotificationService = customerNotificationService;
    }

    @Override
    public void update(String message) {
        customerNotificationService.sendNotification(
                "Customer notification: " + message);
    }
}
