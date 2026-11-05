
package smart_food_delivery;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;


import smart_food_delivery.domain.Order;
import smart_food_delivery.presentation.OrderSummaryUI;

class OrderSummaryUITest {

    @Test
    void testOrderSummaryDisplaysCorrectValues() {

        Order order = org.mockito.Mockito.mock(Order.class);

        org.mockito.Mockito.when(order.getTotal())
                .thenReturn(100.0);

        org.mockito.Mockito.when(order.getDeliveryFee())
                .thenReturn(10.0);

        org.mockito.Mockito.when(order.getFinalBill())
                .thenReturn(110.0);

        OrderSummaryUI ui = new OrderSummaryUI();

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        PrintStream originalOut = System.out;

        try {
            System.setOut(new PrintStream(output));

            ui.displayOrderSummary(order);

        } finally {
            System.setOut(originalOut);
        }

        String result = output.toString();

        assertTrue(result.contains("Order Total: 100.00"));
        assertTrue(result.contains("Delivery Fee: 10.00"));
        assertTrue(result.contains("Final Bill: 110.00"));
    }

@Test
void testCalculateAndDisplay() {

    Order order = org.mockito.Mockito.mock(Order.class);

    org.mockito.Mockito.when(order.getTotal())
            .thenReturn(100.0);

    org.mockito.Mockito.when(order.getStatus())
            .thenReturn(
                smart_food_delivery.domain.OrderStatus.PENDING
            );

    org.mockito.Mockito.when(order.getPaymentStatus())
            .thenReturn(
                smart_food_delivery.domain.PaymentStatus.UNPAID
            );

    org.mockito.Mockito.when(order.getDeliveryFee())
            .thenReturn(10.0);

    org.mockito.Mockito.when(order.getFinalBill())
            .thenReturn(110.0);

    OrderSummaryUI ui = new OrderSummaryUI();

    ByteArrayOutputStream output =
            new ByteArrayOutputStream();

    PrintStream originalOut = System.out;

    try {
        System.setOut(new PrintStream(output));

        ui.calculateAndDisplay(
            order,
            new smart_food_delivery.service.NormalPricing(),
            5.0
        );

    } finally {
        System.setOut(originalOut);
    }

    String result = output.toString();

    assertTrue(result.contains("Order Total: 100.00"));
    assertTrue(result.contains("Delivery Fee: 10.00"));
    assertTrue(result.contains("Final Bill: 110.00"));

    org.mockito.Mockito.verify(order)
            .setDeliveryFee(10.0);

    org.mockito.Mockito.verify(order)
            .setFinalBill(110.0);
}

}
