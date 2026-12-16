package smart_food_delivery;
import smart_food_delivery.presentation.RestaurantMenuUI;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import smart_food_delivery.domain.MenuItem;
import smart_food_delivery.domain.Restaurant;
import smart_food_delivery.service.RestaurantService;

class RestaurantMenuUITest {

    private RestaurantService restaurantService;
    private ByteArrayOutputStream output;
    private RestaurantMenuUI ui;

    @BeforeEach
    void setUp() {
        restaurantService = mock(RestaurantService.class);
        output = new ByteArrayOutputStream();

        ui = new RestaurantMenuUI(
                restaurantService,
                new PrintStream(output));
    }

    @Test
    void testShowRestaurantsWhenEmpty() {

        when(restaurantService.getOpenRestaurants(anyList()))
                .thenReturn(List.of());

        ui.showRestaurants(List.of());

        String result = output.toString();

        assertTrue(result.contains("Available restaurants:"));
        assertTrue(result.contains("(none)"));
    }

    @Test
    void testShowAvailableRestaurants() {

        Restaurant restaurant = mock(Restaurant.class);

        when(restaurant.getName())
                .thenReturn("Pizza House");

        List<Restaurant> restaurants = List.of(restaurant);

        when(restaurantService.getOpenRestaurants(restaurants))
                .thenReturn(restaurants);

        ui.showRestaurants(restaurants);

        String result = output.toString();

        assertTrue(result.contains("Available restaurants:"));
        assertTrue(result.contains("Pizza House"));
        assertTrue(result.contains("minimum order"));
        assertTrue(result.contains("zone"));
        assertFalse(result.contains("(none)"));
    }

    @Test
    void testShowMenuWhenEmpty() {

        Restaurant restaurant = mock(Restaurant.class);

        when(restaurantService.getAvailableMenu(restaurant))
                .thenReturn(List.of());

        ui.showMenu(restaurant);

        String result = output.toString();

        assertTrue(result.contains("Menu:"));
        assertTrue(result.contains("(no available items)"));
    }

    @Test
    void testShowAvailableMenuItems() {

        Restaurant restaurant = mock(Restaurant.class);
        MenuItem item = mock(MenuItem.class);

        when(item.getName()).thenReturn("Pizza");

        when(restaurantService.getAvailableMenu(restaurant))
                .thenReturn(List.of(item));

        ui.showMenu(restaurant);

        String result = output.toString();

        assertTrue(result.contains("Menu:"));
        assertTrue(result.contains("Pizza:"));
        assertFalse(result.contains("(no available items)"));
    }
}