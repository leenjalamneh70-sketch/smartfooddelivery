package smart_food_delivery.presentation;

import java.io.PrintStream;
import java.util.List;

import smart_food_delivery.domain.MenuItem;
import smart_food_delivery.domain.Restaurant;
import smart_food_delivery.service.RestaurantService;

/**
 * Console view that displays open restaurants and
 * available menu items with their prices.
 */
public class RestaurantMenuUI {

    /** Service used to filter restaurants and menu items. */
    private final RestaurantService restaurantService;

    /** Stream the output is written to. */
    private final PrintStream out;

    /**
     * Creates a restaurant and menu view.
     *
     * @param restaurantService the service used to filter data
     * @param out the stream to print to
     */
    public RestaurantMenuUI(RestaurantService restaurantService,
                            PrintStream out) {
        this.restaurantService = restaurantService;
        this.out = out;
    }

    /**
     * Prints the open restaurants. Closed ones are hidden.
     *
     * @param restaurants all known restaurants
     */
    public void showRestaurants(List<Restaurant> restaurants) {
        List<Restaurant> open =
            restaurantService.getOpenRestaurants(restaurants);

        out.println("Available restaurants:");
        if (open.isEmpty()) {
            out.println("  (none)");
        }
        for (Restaurant r : open) {
            out.println("  - " + r.getName()
                + " (minimum order " + r.getMinimumOrder()
                + ", zone " + r.getDeliveryZone() + ")");
        }
    }

    /**
     * Prints the available menu items of a restaurant
     * with prices. Unavailable items are hidden.
     *
     * @param restaurant the restaurant whose menu is shown
     */
    public void showMenu(Restaurant restaurant) {
        List<MenuItem> items =
            restaurantService.getAvailableMenu(restaurant);

        out.println("Menu:");
        if (items.isEmpty()) {
            out.println("  (no available items)");
        }
        for (MenuItem item : items) {
            out.println("  - " + item.getName()
                + ": " + item.getPrice());
        }
    }
}