
package smart_food_delivery;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import smart_food_delivery.domain.*;

class OrderTypesTest {

    private Restaurant restaurant;
    private List<OrderItem> items;

    private final Clock fixedClock = Clock.fixed(
        Instant.parse("2026-11-04T12:00:00Z"),
        ZoneId.of("UTC")
    );

    @BeforeEach
    void setUp() {
        restaurant = new Restaurant(
            "Pizza House", true, 0, "Jenin"
        );

        MenuItem menuItem = mock(MenuItem.class);
        when(menuItem.getPrice()).thenReturn(20.0);

        items = List.of(new OrderItem(menuItem, 2));
    }

    @Test
    void testStandardOrderCreation() {
        StandardOrder order = new StandardOrder(
            1, restaurant, items, "Main Street", "Jenin"
        );

        assertNotNull(order);
        assertInstanceOf(Order.class, order);
        assertEquals(40.0, order.getTotal(), 0.001);
    }


@Test
void testStandardOrderHasNoExpressFee() {
    Order order = new StandardOrder(
        2, restaurant, items, "Main Street", "Jenin"
    );

    assertInstanceOf(StandardOrder.class, order);
    assertFalse(order instanceof ExpressOrder);
}


    @Test
    void testExpressOrderCreation() {
        ExpressOrder order = new ExpressOrder(
            3, restaurant, items, "Main Street", "Jenin", 10.0
        );

        assertNotNull(order);
        assertInstanceOf(Order.class, order);
        assertEquals(10.0, order.getExpressFee(), 0.001);
        assertEquals(40.0, order.getTotal(), 0.001);
    }

    @Test
    void testExpressOrderRejectsZeroFee() {
        assertThrows(IllegalArgumentException.class, () ->
            new ExpressOrder(
                4, restaurant, items,
                "Main Street", "Jenin", 0
            )
        );
    }

    @Test
    void testExpressOrderRejectsNegativeFee() {
        assertThrows(IllegalArgumentException.class, () ->
            new ExpressOrder(
                5, restaurant, items,
                "Main Street", "Jenin", -5
            )
        );
    }

    @Test
    void testExpressOrderRejectsInvalidFee() {
        double[] invalidFees = {
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY
        };

        for (double fee : invalidFees) {
            assertThrows(IllegalArgumentException.class, () ->
                new ExpressOrder(
                    6, restaurant, items,
                    "Main Street", "Jenin", fee
                )
            );
        }
    }

    @Test
    void testScheduledOrderAcceptsFutureTime() {
        LocalDateTime future = LocalDateTime.now(fixedClock)
                .plusHours(3);

        ScheduledOrder order = new ScheduledOrder(
            7, restaurant, items,
            "Main Street", "Jenin",
            future, fixedClock
        );

        assertEquals(future, order.getScheduledTime());
        assertInstanceOf(Order.class, order);
    }

    @Test
    void testScheduledOrderRejectsPastTime() {
        LocalDateTime past = LocalDateTime.now(fixedClock)
                .minusHours(1);

        assertThrows(IllegalArgumentException.class, () ->
            new ScheduledOrder(
                8, restaurant, items,
                "Main Street", "Jenin",
                past, fixedClock
            )
        );
    }

    @Test
    void testScheduledOrderRejectsCurrentTime() {
        LocalDateTime now = LocalDateTime.now(fixedClock);

        assertThrows(IllegalArgumentException.class, () ->
            new ScheduledOrder(
                9, restaurant, items,
                "Main Street", "Jenin",
                now, fixedClock
            )
        );
    }

    @Test
    void testScheduledOrderRejectsNullTime() {
        assertThrows(IllegalArgumentException.class, () ->
            new ScheduledOrder(
                10, restaurant, items,
                "Main Street", "Jenin",
                null, fixedClock
            )
        );
    }

    @Test
    void testScheduledOrderRejectsNullClock() {
        LocalDateTime future = LocalDateTime.now(fixedClock)
                .plusDays(1);

        assertThrows(IllegalArgumentException.class, () ->
            new ScheduledOrder(
                11, restaurant, items,
                "Main Street", "Jenin",
                future, null
            )
        );
    }
}
