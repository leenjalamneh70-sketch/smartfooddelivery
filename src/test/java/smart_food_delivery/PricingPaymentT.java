package smart_food_delivery;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import smart_food_delivery.domain.*;
import smart_food_delivery.service.*;

/**
 * Extra tests for Sprint 4: order lifecycle rules, delivery cost,
 * pricing strategies and cash payment.
 */
class PricingPaymentT {

    private Restaurant restaurant;
    private MenuItem pizza;
    private OrderService orderService;
    private PricingService pricingService;
    private PaymentService paymentService;

    @BeforeEach
    void setup() {
        restaurant = new Restaurant("Pizza House", true, 20, "City");
        pizza = new MenuItem("Pizza", 30, true);
        restaurant.addMenuItem(pizza);

        orderService = new OrderService();
        pricingService = new PricingService();
        paymentService = new PaymentService();
    }

    /** Creates a pending standard order whose food total is 60. */
    private Order newOrder() {
        return orderService.placeOrder(
                restaurant,
                Arrays.asList(new OrderItem(pizza, 2)),
                "Main Street", "City");
    }

    private ExpressOrder newExpressOrder(double fee) {
        return orderService.placeExpressOrder(
                restaurant,
                Arrays.asList(new OrderItem(pizza, 2)),
                "Main Street", "City", fee);
    }

    // ---------- US4.1 Order lifecycle ----------

    @Test
    void testSkippingStepsFromPendingIsRejected() {
        OrderStatus[] invalidTargets = {
            OrderStatus.PREPARING, OrderStatus.READY,
            OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED
        };

        for (OrderStatus target : invalidTargets) {
            Order order = newOrder();
            assertThrows(IllegalStateException.class,
                    () -> order.setStatus(target));
            assertEquals(OrderStatus.PENDING, order.getStatus());
        }
    }

    @Test
    void testGoingBackwardIsRejected() {
        Order order = newOrder();
        OrderTestHelper.advanceTo(order, OrderStatus.CONFIRMED);

        assertThrows(IllegalStateException.class,
                () -> order.setStatus(OrderStatus.PENDING));
        assertThrows(IllegalStateException.class,
                () -> order.setStatus(OrderStatus.READY));
        assertThrows(IllegalStateException.class,
                () -> order.setStatus(OrderStatus.CANCELLED));
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }

    @Test
    void testNullStatusRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> newOrder().setStatus(null));
    }

    @Test
    void testDeliveredOrderCannotBeModified() {
        Order order = newOrder();
        OrderTestHelper.advanceTo(order, OrderStatus.DELIVERED);

        assertThrows(IllegalStateException.class,
                () -> order.setStatus(OrderStatus.CONFIRMED));
        assertThrows(IllegalStateException.class,
                () -> order.setDeliveryDistance(3));
        assertThrows(IllegalStateException.class,
                () -> order.setDeliveryFee(3));
        assertThrows(IllegalStateException.class,
                () -> order.setFinalBill(3));
        assertThrows(IllegalStateException.class,
                () -> order.setAssignedDriver(
                        new Driver("Late", true, 1, 1)));
        assertThrows(IllegalStateException.class,
                () -> order.setCustomerEmail("late@example.com"));

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    @Test
    void testCancelledOrderCannotChangeStatus() {
        Order order = newOrder();
        assertTrue(orderService.cancelOrder(order));

        assertThrows(IllegalStateException.class,
                () -> order.setStatus(OrderStatus.CONFIRMED));
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    // ---------- US4.2 Delivery cost ----------

    @Test
    void testDeliveryCostDependsOnDistance() {
        DeliveryCostService cost = new DeliveryCostService();

        assertEquals(0.0, cost.calculateDeliveryCost(0), 0.001);
        assertEquals(5.0, cost.calculateDeliveryCost(2.5), 0.001);
        assertEquals(20.0, cost.calculateDeliveryCost(10), 0.001);
    }

    @Test
    void testInvalidDistanceRejectedByDeliveryCostService() {
        DeliveryCostService cost = new DeliveryCostService();

        assertThrows(IllegalArgumentException.class,
                () -> cost.calculateDeliveryCost(-1));
        assertThrows(IllegalArgumentException.class,
                () -> cost.calculateDeliveryCost(Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> cost.calculateDeliveryCost(
                        Double.POSITIVE_INFINITY));
    }

    @Test
    void testDeliveryFeeIsIncludedInFinalBill() {
        Order order = newOrder();

        double bill = pricingService.calculateFinalBill(
                order, new NormalPricing(), 5);

        assertEquals(60.0, order.getTotal(), 0.001);
        assertEquals(10.0, order.getDeliveryFee(), 0.001);
        assertEquals(5.0, order.getDeliveryDistance(), 0.001);
        assertEquals(70.0, bill, 0.001);
        assertEquals(70.0, order.getFinalBill(), 0.001);
    }

    @Test
    void testZeroDistanceMeansNoDeliveryFee() {
        Order order = newOrder();

        double bill = pricingService.calculateFinalBill(
                order, new NormalPricing(), 0);

        assertEquals(0.0, order.getDeliveryFee(), 0.001);
        assertEquals(60.0, bill, 0.001);
    }

    @Test
    void testNegativeDistanceDoesNotChangeTheOrder() {
        Order order = newOrder();

        assertThrows(IllegalArgumentException.class, () ->
                pricingService.calculateFinalBill(
                        order, new NormalPricing(), -3));

        assertEquals(0.0, order.getDeliveryFee(), 0.001);
        assertEquals(60.0, order.getFinalBill(), 0.001);
    }

    // ---------- US4.3 Pricing strategies ----------

    @Test
    void testEachStrategyCalculatesItsOwnPrice() {
        assertEquals(100.0,
                new NormalPricing().calculatePrice(100), 0.001);
        assertEquals(120.0,
                new PeakHourPricing().calculatePrice(100), 0.001);
        assertEquals(90.0,
                new PromotionalPricing().calculatePrice(100), 0.001);
        assertEquals(110.0,
                new ExpressPricing().calculatePrice(100), 0.001);
    }

    @Test
    void testPeakHourPricingIncreasesTheFinalBill() {
        Order order = newOrder();

        double bill = pricingService.calculateFinalBill(
                order, new PeakHourPricing(), 5);

        // 60 * 1.20 = 72, plus delivery fee 10
        assertEquals(82.0, bill, 0.001);
    }

    @Test
    void testPromotionalPricingAppliesTheDiscount() {
        Order order = newOrder();

        double bill = pricingService.calculateFinalBill(
                order, new PromotionalPricing(), 5);

        // 60 * 0.90 = 54, plus delivery fee 10
        assertEquals(64.0, bill, 0.001);
        assertEquals(10.0, order.getDeliveryFee(), 0.001);
    }

    @Test
    void testExpressPricingWithExpressOrder() {
        ExpressOrder order = newExpressOrder(10.0);

        double bill = pricingService.calculateFinalBill(
                order, new ExpressPricing(), 5);

        // 60 + 10 (express pricing) + 10 (delivery), no double charge
        assertEquals(80.0, bill, 0.001);
        assertEquals(10.0, order.getDeliveryFee(), 0.001);
    }

    @Test
    void testExpressPricingRequiresAnExpressOrder() {
        Order order = newOrder();

        assertThrows(IllegalArgumentException.class, () ->
                pricingService.calculateFinalBill(
                        order, new ExpressPricing(), 5));
    }

    @Test
    void testExpressFeeAddedToDeliveryWithOtherStrategies() {
        ExpressOrder order = newExpressOrder(8.0);

        double bill = pricingService.calculateFinalBill(
                order, new NormalPricing(), 5);

        // 60 + delivery 10 + express fee 8
        assertEquals(78.0, bill, 0.001);
        assertEquals(18.0, order.getDeliveryFee(), 0.001);
    }

    @Test
    void testPriceCanBeRecalculatedWithAnotherStrategyBeforeDelivery() {
        Order order = newOrder();

        pricingService.calculateFinalBill(
                order, new NormalPricing(), 5);
        double bill = pricingService.calculateFinalBill(
                order, new PromotionalPricing(), 5);

        assertEquals(64.0, bill, 0.001);
        assertEquals(64.0, order.getFinalBill(), 0.001);
    }

    // ---------- US4.4 Cash payment ----------

    private Order deliveredOrderWithBill() {
        Order order = newOrder();
        pricingService.calculateFinalBill(
                order, new NormalPricing(), 5);
        OrderTestHelper.advanceTo(order, OrderStatus.DELIVERED);
        return order;
    }

    @Test
    void testCashPaymentOfTheExactBillIsAccepted() {
        Order order = deliveredOrderWithBill();

        assertTrue(paymentService.processCashPayment(order, 70.0));

        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
        assertEquals("Cash", order.getPaymentMethod());
    }

    @Test
    void testPaymentWithinTheToleranceIsAccepted() {
        Order order = deliveredOrderWithBill();

        assertTrue(paymentService.processCashPayment(order, 70.0005));
    }

    @Test
    void testUnderAndOverPaymentAreRejected() {
        Order order = deliveredOrderWithBill();

        assertFalse(paymentService.processCashPayment(order, 69.99));
        assertFalse(paymentService.processCashPayment(order, 70.01));
        assertFalse(paymentService.processCashPayment(order, 0));

        assertEquals(PaymentStatus.UNPAID, order.getPaymentStatus());
        assertNull(order.getPaymentMethod());
    }

    @Test
    void testCancelledOrderCannotBePaid() {
        Order order = newOrder();
        assertTrue(orderService.cancelOrder(order));

        assertFalse(paymentService.processCashPayment(
                order, order.getFinalBill()));
        assertEquals(PaymentStatus.UNPAID, order.getPaymentStatus());
    }

    @Test
    void testPaidOrderStaysPaidAfterASecondAttempt() {
        Order order = deliveredOrderWithBill();

        assertTrue(paymentService.processCashPayment(order, 70.0));
        assertFalse(paymentService.processCashPayment(order, 70.0));

        assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
    }

    @Test
    void testPaidOrderCannotBeRepriced() {
        Order order = deliveredOrderWithBill();
        assertTrue(paymentService.processCashPayment(order, 70.0));

        assertThrows(IllegalStateException.class, () ->
                pricingService.calculateFinalBill(
                        order, new PromotionalPricing(), 5));
    }
}