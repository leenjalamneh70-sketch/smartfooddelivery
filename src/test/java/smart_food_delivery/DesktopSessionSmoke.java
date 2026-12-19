package smart_food_delivery;

import smart_food_delivery.presentation.DesktopSession;
import smart_food_delivery.domain.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

public class DesktopSessionSmoke {

    private static void check(boolean result, String message) {
        if (!result) {
            throw new AssertionError(message);
        }
    }

    private static void rejects(Runnable action) {

        boolean rejected = false;

        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            rejected = true;
        }

        check(rejected, "Expected invalid action to be rejected");
    }

    private static String[] account(String role, int index)
            throws IOException {

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        DesktopSessionSmoke.class
                                .getResourceAsStream("/users.txt"),
                        StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {

                String[] f = line.split(",");

                if (f.length == 3
                        && role.equals(f[2].trim())
                        && index-- == 0) {

                    return new String[]{
                        f[0].trim(), f[1].trim()
                    };
                }
            }
        }

        throw new IllegalStateException("Required demo account missing");
    }

    private static final class TestClock extends Clock {

        private LocalTime time;

        TestClock(LocalTime time) {
            this.time = time;
        }

        void setTime(int hour, int minute) {
            time = LocalTime.of(hour, minute);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }

        @Override
        public Instant instant() {
            return LocalDate.of(2026, 1, 1)
                    .atTime(time).toInstant(ZoneOffset.UTC);
        }
    }

    private static DesktopSession.PriceQuote preview(
            DesktopSession s, Restaurant r, List<OrderItem> items,
            String type, LocalDateTime time, String email) {

        return s.quote(r, items, "Main street",
                r.getDeliveryZone(), type, time, email, 2);
    }

    private static void close(double actual, double expected,
            String message) {

        check(Math.abs(actual - expected) < .001,
                message + " (expected " + expected
                        + ", got " + actual + ")");
    }

    public static void main(String[] args) throws Exception {

        TestClock clock = new TestClock(LocalTime.of(10, 0));
        DesktopSession s = new DesktopSession(clock);

        String[] customer = account("customer", 0);
        String[] other = account("customer", 1);
        String[] manager = account("manager", 0);

        check(!s.signIn("not-an-account", "wrong"),
                "Invalid credentials accepted");

        check(s.signIn(customer[0], customer[1]),
                "Customer login failed");

        check(s.restaurants().size() == 3,
                "Closed restaurant displayed");

        Restaurant r = s.restaurants().get(0);

        List<OrderItem> items = Arrays.asList(
                new OrderItem(s.menu(r).get(0), 1));

        rejects(() -> s.quote(r, items, "",
                r.getDeliveryZone(), "Standard", null, "", 2));

        rejects(() -> s.quote(r, items, "Main street",
                "wrong zone", "Standard", null, "", 2));

        rejects(() -> s.quote(r, items, "Main street",
                r.getDeliveryZone(), "Standard", null, "", -1));

        rejects(() -> s.quote(r, items, "Main street",
                r.getDeliveryZone(), "Scheduled",
                LocalDateTime.now().minusHours(1), "", 2));

        rejects(() -> s.setPromotionActive(true));
        rejects(() -> s.isPromotionActive());

        DesktopSession.PriceQuote quote =
                preview(s, r, items, "Express", null, "demo@example.org");

        close(quote.getFinalBill(), 46, "Normal express quote");
        close(quote.getExpressFee(), 10, "Express charge");
        close(quote.getDeliveryFee(), 4, "Base delivery charge");
        close(quote.getPricingAdjustment(), 0, "Normal pricing adjustment");

        check(quote.getPolicy().equals("Normal"), "Normal policy");

        check(s.visibleOrders().isEmpty(), "Quote created a real order");

        clock.setTime(12, 0);

        rejects(() -> s.place(quote));

        check(s.visibleOrders().isEmpty(), "Stale quote created order");

        close(preview(s, r, items, "Express", null, "").getFinalBill(),
                52.4, "Peak express");

        close(preview(s, r, items, "Standard", null, "").getFinalBill(),
                42.4, "Peak standard");

        clock.setTime(14, 0);

        check(s.currentPricingPolicy().equals("Normal"),
                "Lunch peak end");

        clock.setTime(18, 0);

        check(s.currentPricingPolicy().startsWith("Peak"),
                "Evening peak start");

        clock.setTime(20, 59);

        check(s.currentPricingPolicy().startsWith("Peak"),
                "Evening peak end minus one minute");

        clock.setTime(21, 0);

        check(s.currentPricingPolicy().equals("Normal"),
                "Evening peak end");

        DesktopSession.PriceQuote validQuote =
                preview(s, r, items, "Express", null, "demo@example.org");

        Order o = s.place(validQuote);

        check(o.getCustomerEmail().equals("demo@example.org"),
                "Email not stored");

        close(o.getFinalBill(), validQuote.getFinalBill(),
                "Checkout quote differs from order");

        rejects(() -> s.place(validQuote));
        rejects(() -> s.pay(o, o.getFinalBill()));
        rejects(() -> s.advance(o));

        s.signOut();

        check(s.signIn(manager[0], manager[1]), "Manager login failed");

        s.setPromotionActive(true);

        check(s.isPromotionActive(), "Manager can enable promotion");

        clock.setTime(12, 30);

        s.signOut();

        check(s.signIn(customer[0], customer[1]), "Customer re-login failed");

        DesktopSession.PriceQuote promotional =
                preview(s, r, items, "Express", null, "");

        check(promotional.getPolicy().startsWith("Promotion"),
                "Promotion takes priority over peak");

        close(promotional.getFinalBill(), 42.8, "Promotion express");
        close(promotional.getPricingAdjustment(), -3.2, "Promotion discount");
        close(promotional.getDeliveryFee(), 4, "Delivery fee unchanged");
        close(promotional.getExpressFee(), 10, "Express fee unchanged");

        Order scheduled = s.place(preview(s, r, items, "Scheduled",
                LocalDateTime.now().plusHours(2), ""));

        check(scheduled instanceof ScheduledOrder,
                "Scheduled order not created");

        close(scheduled.getFinalBill(), 32.8, "Promotion calculation");

        close(o.getFinalBill(), 46, "Existing order unchanged by promotion");

        check(s.orderPricingPolicy(o).equals("Normal"),
                "Existing order policy retained");

        s.cancel(scheduled);

        check(scheduled.getStatus() == OrderStatus.CANCELLED,
                "Cancellation failed");

        rejects(() -> s.cancel(scheduled));

        s.signOut();

        check(s.visibleOrders().isEmpty(), "Signed out user sees orders");

        check(s.signIn(other[0], other[1]), "Second customer login failed");

        check(s.visibleOrders().isEmpty(),
                "Another customer sees private orders");

        rejects(() -> s.cancel(o));

        s.signOut();

        check(s.signIn(manager[0], manager[1]), "Manager login failed");

        check(s.visibleOrders().size() == 2,
                "Manager cannot see orders");

        s.setPromotionActive(false);

        check(!s.isPromotionActive(), "Manager can disable promotion");

        check(s.currentPricingPolicy().startsWith("Peak"),
                "Peak restored when promotion stops");

        close(scheduled.getFinalBill(), 32.8,
                "Existing discounted order not repriced");

        s.advance(o);
        s.advance(o);
        s.advance(o);

        check(o.getStatus() == OrderStatus.READY,
                "Order did not reach READY");

        rejects(() -> s.advance(o));

        s.assign(o, true);

        Driver d = o.getAssignedDriver();

        check(d != null && !d.isAvailable(),
                "Driver not assigned/reserved");

        s.advance(o);
        s.advance(o);

        check(o.getStatus() == OrderStatus.DELIVERED && d.isAvailable(),
                "Delivery completion failed");

        rejects(() -> s.pay(o, 1));

        s.pay(o, o.getFinalBill());

        check(o.getPaymentStatus() == PaymentStatus.PAID,
                "Cash payment failed");

        rejects(() -> s.pay(o, o.getFinalBill()));

        check(!s.events().isEmpty(), "Notifications missing");

        s.signOut();

        check(s.signIn(customer[0], customer[1]), "Customer re-login failed");

        check(s.visibleOrders().size() == 2
                && o.getPaymentStatus() == PaymentStatus.PAID,
                "Customer order history missing");

        System.out.println("PASS: desktop workflow and automatic pricing.");
    }
}