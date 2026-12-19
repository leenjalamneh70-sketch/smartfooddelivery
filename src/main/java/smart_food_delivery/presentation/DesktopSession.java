package smart_food_delivery.presentation;

import smart_food_delivery.domain.*;
import smart_food_delivery.repository.UserRepository;
import smart_food_delivery.service.*;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

public final class DesktopSession {

    private final UserRepository users = new UserRepository();
    private final LoginService login = new LoginService(users);
    private final RestaurantService restaurantService = new RestaurantService();
    private final PricingService pricing = new PricingService();
    private final PaymentService payment = new PaymentService();
    private final List<String> events = new ArrayList<>();
    private final OrderService orders = new OrderService(events::add);
    private final Map<Order, String> owners = new IdentityHashMap<>();
    private final List<Restaurant> restaurants = new ArrayList<>();
    private final List<Driver> drivers = new ArrayList<>();

    private DriverSelectionStrategy selection = new NearestDriverStrategy();
    private final DeliveryService delivery = new DeliveryService(
            candidates -> selection.selectDriver(candidates),
            new ConsoleNotificationService());

    private User user;
    private final Clock clock;
    private boolean promotionActive;

    private final Map<Order, PricingPolicy> appliedPolicies =
            new IdentityHashMap<>();

    private enum PricingPolicy {
        NORMAL("Normal"),
        PEAK("Peak hour (+20%)"),
        PROMOTION("Promotion (-10%)");

        final String label;

        PricingPolicy(String label) {
            this.label = label;
        }
    }

    public static final class PriceQuote {

        private final DesktopSession session;
        private final User customer;
        private final Order preview;
        private final String type;
        private final PricingPolicy policy;
        private boolean confirmed;

        private PriceQuote(DesktopSession session, User customer,
                Order preview, String type, PricingPolicy policy) {
            this.session = session;
            this.customer = customer;
            this.preview = preview;
            this.type = type;
            this.policy = policy;
        }

        public String getPolicy() {
            return policy.label;
        }

        public double getFoodTotal() {
            return preview.getTotal();
        }

        public double getExpressFee() {
            return expressFee(preview);
        }

        public double getDeliveryFee() {
            return baseDeliveryFee(preview, policy);
        }

        public double getPricingAdjustment() {
            return priceAdjustment(preview, policy);
        }

        public double getFinalBill() {
            return preview.getFinalBill();
        }
    }

    public DesktopSession() {
        this(Clock.systemDefaultZone());
    }

    public DesktopSession(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "Clock is required");

        addRestaurant("Olive Kitchen", "City Center", 20,
                new Object[][] {
                    {"Grilled chicken bowl", 32.0},
                    {"Falafel wrap", 18.0},
                    {"Garden salad", 16.0},
                    {"Lemon mint", 10.0}
                });

        addRestaurant("Urban Pizza", "City Center", 25,
                new Object[][] {
                    {"Margherita pizza", 34.0},
                    {"Mushroom pizza", 39.0},
                    {"Garlic bread", 12.0},
                    {"Cola", 7.0}
                });

        addRestaurant("Sunrise Cafe", "North", 15,
                new Object[][] {
                    {"Turkey sandwich", 22.0},
                    {"Crispy potato wedges", 13.0},
                    {"Iced latte", 14.0},
                    {"Chocolate cake", 17.0}
                });

        restaurants.add(
                new Restaurant("Closed restaurant", false, 20, "North"));

        drivers.add(new BicycleDriver("Omar (Bicycle)", true, 0.8, 20));
        drivers.add(new MotorcycleDriver("Sara (Motorcycle)", true, 2.0, 12));
        drivers.add(new CarDriver("Ahmad (Car)", true, 3.0, 22));
        drivers.add(new ElectricVehicleDriver("Noor (Electric)", true, 4.0, 18, 80));

        delivery.addObserver(events::add);
    }

    private void addRestaurant(String name, String zone,
            double minimum, Object[][] items) {

        Restaurant r = new Restaurant(name, true, minimum, zone);

        for (Object[] item : items) {
            r.addMenuItem(new MenuItem(
                    (String) item[0], (Double) item[1], true));
        }

        restaurants.add(r);
    }

    public boolean signIn(String username, String password) {
        user = null;

        if (!login.login(username, password)) {
            return false;
        }

        user = users.findByUsername(username);
        return true;
    }

    public void signOut() {
        user = null;
    }

    public User getUser() {
        return user;
    }

    public boolean isManager() {
        return user != null
                && "manager".equalsIgnoreCase(user.getRole());
    }

    private void requireCustomer() {
        if (user == null
                || !"customer".equalsIgnoreCase(user.getRole())) {
            throw new IllegalStateException(
                    "Sign in with a customer account.");
        }
    }

    private void requireManager() {
        if (!isManager()) {
            throw new IllegalStateException(
                    "Manager access is required.");
        }
    }

    public List<Restaurant> restaurants() {
        return restaurantService.getOpenRestaurants(restaurants);
    }

    public List<MenuItem> menu(Restaurant restaurant) {
        return restaurantService.getAvailableMenu(restaurant);
    }

    public List<Driver> drivers() {
        requireManager();
        return new ArrayList<>(drivers);
    }

    public List<String> events() {
        requireManager();
        return new ArrayList<>(events);
    }

    public List<Order> visibleOrders() {

        List<Order> result = new ArrayList<>();

        if (user != null) {
            for (Order o : orders.getOrders()) {
                if (isManager()
                        || user.getUsername().equals(owners.get(o))) {
                    result.add(o);
                }
            }
        }

        return result;
    }

    private void requireVisible(Order o) {
        if (!visibleOrders().contains(o)) {
            throw new IllegalArgumentException(
                    "Select an accessible order.");
        }
    }

    private Order create(OrderService service, Restaurant r,
            List<OrderItem> items, String address, String zone,
            String type, LocalDateTime time, String email) {

        User customer = email == null || email.trim().isEmpty()
                ? null
                : new User(user.getUsername(), user.getPassword(),
                        user.getRole(), email.trim());

        switch (type) {

            case "Express":
                return customer == null
                        ? service.placeExpressOrder(
                                r, items, address, zone, 10)
                        : service.placeExpressOrder(
                                customer, r, items, address, zone, 10);

            case "Scheduled":
                return customer == null
                        ? service.placeScheduledOrder(
                                r, items, address, zone, time)
                        : service.placeScheduledOrder(
                                customer, r, items, address, zone, time);

            case "Standard":
                return customer == null
                        ? service.placeStandardOrder(
                                r, items, address, zone)
                        : service.placeStandardOrder(
                                customer, r, items, address, zone);

            default:
                throw new IllegalArgumentException("Unknown order type.");
        }
    }

    public boolean isPromotionActive() {
        requireManager();
        return promotionActive;
    }

    public void setPromotionActive(boolean active) {
        requireManager();

        if (promotionActive != active) {
            promotionActive = active;

            events.add("Promotion "
                    + (active ? "activated (-10%)" : "deactivated")
                    + " by " + user.getUsername());
        }
    }

    private PricingPolicy currentPolicy() {

        if (promotionActive) {
            return PricingPolicy.PROMOTION;
        }

        LocalTime now = LocalTime.now(clock);

        if (inWindow(now, 12, 14)
                || inWindow(now, 18, 21)) {
            return PricingPolicy.PEAK;
        }

        return PricingPolicy.NORMAL;
    }

    private static boolean inWindow(LocalTime now,
            int start, int end) {

        return !now.isBefore(LocalTime.of(start, 0))
                && now.isBefore(LocalTime.of(end, 0));
    }

    public String currentPricingPolicy() {
        if (user == null) {
            throw new IllegalStateException("Sign in first.");
        }

        return currentPolicy().label;
    }

    private PricingStrategy strategy(PricingPolicy policy, String type) {

        switch (policy) {

            case PEAK:
                return new PeakHourPricing();

            case PROMOTION:
                return new PromotionalPricing();

            case NORMAL:
                return "Express".equals(type)
                        ? new ExpressPricing()
                        : new NormalPricing();

            default:
                throw new IllegalStateException("Unknown pricing policy.");
        }
    }

    private static double expressFee(Order order) {
        return order instanceof ExpressOrder
                ? ((ExpressOrder) order).getExpressFee()
                : 0;
    }

    private static double baseDeliveryFee(Order order,
            PricingPolicy policy) {

        return order.getDeliveryFee()
                - (policy == PricingPolicy.NORMAL
                        ? 0 : expressFee(order));
    }

    private static double priceAdjustment(Order order,
            PricingPolicy policy) {

        return order.getFinalBill()
                - order.getTotal()
                - baseDeliveryFee(order, policy)
                - expressFee(order);
    }

    public PriceQuote quote(Restaurant r, List<OrderItem> items,
            String address, String zone, String type,
            LocalDateTime time, String email, double distance) {

        requireCustomer();

        if (!restaurants.contains(r)) {
            throw new IllegalArgumentException(
                    "Select an available restaurant.");
        }

        PricingPolicy policy = currentPolicy();

        Order sample = create(new OrderService(), r, items,
                address, zone, type, time, email);

        pricing.calculateFinalBill(
                sample, strategy(policy, type), distance);

        return new PriceQuote(this, user, sample, type, policy);
    }

    public Order place(PriceQuote quote) {

        requireCustomer();

        if (quote == null || quote.session != this
                || quote.customer != user || quote.confirmed) {
            throw new IllegalArgumentException(
                    "Please request a new checkout quote.");
        }

        Order sample = quote.preview;

        LocalDateTime time = sample instanceof ScheduledOrder
                ? ((ScheduledOrder) sample).getScheduledTime()
                : null;

        PriceQuote fresh = quote(
                sample.getRestaurant(), sample.getItems(),
                sample.getDeliveryAddress(), sample.getDeliveryZone(),
                quote.type, time, sample.getCustomerEmail(),
                sample.getDeliveryDistance());

        if (fresh.policy != quote.policy
                || Double.compare(fresh.getFinalBill(),
                        quote.getFinalBill()) != 0) {

            throw new IllegalStateException(
                    "Price changed. Please review the updated quote before confirming.");
        }

        Order o = create(orders, sample.getRestaurant(),
                sample.getItems(), sample.getDeliveryAddress(),
                sample.getDeliveryZone(), quote.type, time,
                sample.getCustomerEmail());

        pricing.calculateFinalBill(
                o, strategy(fresh.policy, quote.type),
                sample.getDeliveryDistance());

        owners.put(o, user.getUsername());
        appliedPolicies.put(o, fresh.policy);

        quote.confirmed = true;

        return o;
    }

    public String orderPricingPolicy(Order order) {
        requireVisible(order);
        return appliedPolicies.get(order).label;
    }

    public double orderPricingAdjustment(Order order) {
        requireVisible(order);
        return priceAdjustment(order, appliedPolicies.get(order));
    }

    public double orderDeliveryFee(Order order) {
        requireVisible(order);
        return baseDeliveryFee(order, appliedPolicies.get(order));
    }

    public double orderExpressFee(Order order) {
        requireVisible(order);
        return expressFee(order);
    }

    public void cancel(Order order) {

        requireVisible(order);

        if (!orders.cancelOrder(order)) {
            throw new IllegalStateException(
                    "Only pending orders can be cancelled.");
        }
    }

    public void assign(Order order, boolean fastest) {

        requireManager();
        requireVisible(order);

        selection = fastest
                ? new FastestDriverStrategy()
                : new NearestDriverStrategy();

        if (!delivery.assignDriver(order, drivers)) {
            throw new IllegalStateException(
                    "No eligible driver, or order already assigned/closed.");
        }
    }

    public void advance(Order order) {

        requireManager();
        requireVisible(order);

        OrderStatus next;

        switch (order.getStatus()) {

            case PENDING:
                next = OrderStatus.CONFIRMED;
                break;

            case CONFIRMED:
                next = OrderStatus.PREPARING;
                break;

            case PREPARING:
                next = OrderStatus.READY;
                break;

            case READY:
                next = OrderStatus.OUT_FOR_DELIVERY;
                break;

            case OUT_FOR_DELIVERY:
                next = OrderStatus.DELIVERED;
                break;

            default:
                throw new IllegalStateException(
                        "Order is already closed.");
        }

        delivery.updateOrderStatus(order, next);
    }

    public void pay(Order order, double amount) {

        requireVisible(order);

        if (!payment.processCashPayment(order, amount)) {
            throw new IllegalArgumentException(
                    "Cash payment requires delivery, an unpaid order and the exact final bill.");
        }
    }
}