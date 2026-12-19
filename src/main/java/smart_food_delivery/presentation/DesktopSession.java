package smart_food_delivery.presentation;

import smart_food_delivery.domain.*;
import smart_food_delivery.repository.UserRepository;
import smart_food_delivery.service.*;
import java.time.LocalDateTime;
import java.util.*;

/** Coordinates the desktop session; business rules remain in the existing services. */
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
            candidates -> selection.selectDriver(candidates), new ConsoleNotificationService());
    private User user;

    public DesktopSession() {
        // Sample catalog and fleet for the local academic demonstration.
        addRestaurant("Olive Kitchen", "City Center", 20, new Object[][]{
            {"Grilled chicken bowl", 32.0}, {"Falafel wrap", 18.0}, {"Garden salad", 16.0}, {"Lemon mint", 10.0}});
        addRestaurant("Urban Pizza", "City Center", 25, new Object[][]{
            {"Margherita pizza", 34.0}, {"Mushroom pizza", 39.0}, {"Garlic bread", 12.0}, {"Cola", 7.0}});
        addRestaurant("Sunrise Cafe", "North", 15, new Object[][]{
            {"Turkey sandwich", 22.0}, {"Crispy potato wedges", 13.0}, {"Iced latte", 14.0}, {"Chocolate cake", 17.0}});
        restaurants.add(new Restaurant("Closed restaurant", false, 20, "North"));
        drivers.add(new BicycleDriver("Omar (Bicycle)", true, 0.8, 20));
        drivers.add(new MotorcycleDriver("Sara (Motorcycle)", true, 2.0, 12));
        drivers.add(new CarDriver("Ahmad (Car)", true, 3.0, 22));
        drivers.add(new ElectricVehicleDriver("Noor (Electric)", true, 4.0, 18, 80));
        delivery.addObserver(events::add);
    }
    private void addRestaurant(String name, String zone, double minimum, Object[][] items) {
        Restaurant r = new Restaurant(name, true, minimum, zone);
        for (Object[] item : items) r.addMenuItem(new MenuItem((String)item[0], (Double)item[1], true));
        restaurants.add(r);
    }
    public boolean signIn(String username, String password) {
        user = null;
        if (!login.login(username, password)) return false;
        user = users.findByUsername(username);
        return true;
    }
    public void signOut() { user = null; }
    public User getUser() { return user; }
    public boolean isManager() { return user != null && "manager".equalsIgnoreCase(user.getRole()); }
    private void requireCustomer() {
        if (user == null || !"customer".equalsIgnoreCase(user.getRole()))
            throw new IllegalStateException("Sign in with a customer account.");
    }
    private void requireManager() {
        if (!isManager()) throw new IllegalStateException("Manager access is required.");
    }
    public List<Restaurant> restaurants() { return restaurantService.getOpenRestaurants(restaurants); }
    public List<MenuItem> menu(Restaurant restaurant) { return restaurantService.getAvailableMenu(restaurant); }
    public List<Driver> drivers() { requireManager(); return new ArrayList<>(drivers); }
    public List<String> events() { requireManager(); return new ArrayList<>(events); }
    public List<Order> visibleOrders() {
        List<Order> result = new ArrayList<>();
        if (user != null) for (Order o : orders.getOrders())
            if (isManager() || user.getUsername().equals(owners.get(o))) result.add(o);
        return result;
    }
    private void requireVisible(Order o) {
        if (!visibleOrders().contains(o)) throw new IllegalArgumentException("Select an accessible order.");
    }
    private Order create(OrderService service, Restaurant r, List<OrderItem> items, String address,
            String zone, String type, LocalDateTime time, String email) {
        User customer = email == null || email.trim().isEmpty() ? null :
            new User(user.getUsername(), user.getPassword(), user.getRole(), email.trim());
        switch (type) {
            case "Express": return customer == null ? service.placeExpressOrder(r, items, address, zone, 10)
                    : service.placeExpressOrder(customer, r, items, address, zone, 10);
            case "Scheduled": return customer == null ? service.placeScheduledOrder(r, items, address, zone, time)
                    : service.placeScheduledOrder(customer, r, items, address, zone, time);
            case "Standard": return customer == null ? service.placeStandardOrder(r, items, address, zone)
                    : service.placeStandardOrder(customer, r, items, address, zone);
            default: throw new IllegalArgumentException("Unknown order type.");
        }
    }
    private PricingStrategy strategy(String policy, String type) {
        switch (policy) {
            case "Peak hour (+20%)": return new PeakHourPricing();
            case "Promotion (-10%)": return new PromotionalPricing();
            case "Normal": return "Express".equals(type) ? new ExpressPricing() : new NormalPricing();
            default: throw new IllegalArgumentException("Unknown pricing policy.");
        }
    }
    public Order quote(Restaurant r, List<OrderItem> items, String address, String zone, String type,
            LocalDateTime time, String email, String policy, double distance) {
        requireCustomer();
        Order sample = create(new OrderService(), r, items, address, zone, type, time, email);
        pricing.calculateFinalBill(sample, strategy(policy, type), distance);
        return sample;
    }
    public Order place(Restaurant r, List<OrderItem> items, String address, String zone, String type,
            LocalDateTime time, String email, String policy, double distance) {
        quote(r, items, address, zone, type, time, email, policy, distance);
        Order o = create(orders, r, items, address, zone, type, time, email);
        pricing.calculateFinalBill(o, strategy(policy, type), distance);
        owners.put(o, user.getUsername());
        return o;
    }
    public void cancel(Order order) {
        requireVisible(order);
        if (!orders.cancelOrder(order)) throw new IllegalStateException("Only pending orders can be cancelled.");
    }
    public void assign(Order order, boolean fastest) {
        requireManager(); requireVisible(order);
        selection = fastest ? new FastestDriverStrategy() : new NearestDriverStrategy();
        if (!delivery.assignDriver(order, drivers)) throw new IllegalStateException("No eligible driver, or order already assigned/closed.");
    }
    public void advance(Order order) {
        requireManager(); requireVisible(order);
        OrderStatus next;
        switch (order.getStatus()) {
            case PENDING: next = OrderStatus.CONFIRMED; break;
            case CONFIRMED: next = OrderStatus.PREPARING; break;
            case PREPARING: next = OrderStatus.READY; break;
            case READY: next = OrderStatus.OUT_FOR_DELIVERY; break;
            case OUT_FOR_DELIVERY: next = OrderStatus.DELIVERED; break;
            default: throw new IllegalStateException("Order is already closed.");
        }
        delivery.updateOrderStatus(order, next);
    }
    public void pay(Order order, double amount) {
        requireVisible(order);
        if (!payment.processCashPayment(order, amount))
            throw new IllegalArgumentException("Cash payment requires delivery, an unpaid order and the exact final bill.");
    }
}