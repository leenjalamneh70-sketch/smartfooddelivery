
package smart_food_delivery.service;

/**
 * Receives notifications about restaurant orders.
 */
public class RestaurantOrderObserver implements OrderObserver {

    private final NotificationService restaurantNotificationService;

    public RestaurantOrderObserver(
            NotificationService restaurantNotificationService) {

        if (restaurantNotificationService == null) {
            throw new IllegalArgumentException(
                    "Restaurant notification service cannot be null");
        }

        this.restaurantNotificationService =
                restaurantNotificationService;
    }

    @Override
    public void update(String message) {
        restaurantNotificationService.sendNotification(
                "Restaurant notification: " + message);
    }
}
