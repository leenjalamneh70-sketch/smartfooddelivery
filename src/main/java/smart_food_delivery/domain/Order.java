
package smart_food_delivery.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a customer food order in the
 * Smart Food Delivery Management System.
 *
 * Stores ordered items, delivery information,
 * order status, assigned driver, pricing details,
 * and payment status.
 *
 * This class is the parent class for StandardOrder,
 * ExpressOrder, and ScheduledOrder.
 */
public class Order {
	

    /** Unique identifier of the order. */
    private int id;

    /** Restaurant that prepares the order. */
    private Restaurant restaurant;

    /** Items included in the order. */
    private List<OrderItem> items;

    /** Address the order is delivered to. */
    private String deliveryAddress;

    /** Delivery zone of the order. */
    private String deliveryZone;

    /** Email address of the customer who placed the order. */
    private String customerEmail;
    
    /** Current lifecycle status of the order. */
    private OrderStatus status;

    /** Driver assigned to deliver the order, or null. */
    private Driver assignedDriver;

    /** Delivery distance in kilometers. */
    private double deliveryDistance;

    /** Delivery fee charged for the order. */
    private double deliveryFee;

    /** Final amount the customer has to pay. */
    private double finalBill;

    /** Current payment status of the order. */
    private PaymentStatus paymentStatus;

    /** Payment method used, or null if unpaid. */
    private String paymentMethod;

    /**
     * Creates a new pending order.
     *
     * @param id unique order identifier
     * @param restaurant selected restaurant
     * @param items ordered menu items
     * @param deliveryAddress customer delivery address
     * @param deliveryZone delivery area
     * @throws IllegalArgumentException if restaurant
     *         is null or items are null or empty
     */
    public Order(int id, Restaurant restaurant,
                 List<OrderItem> items,
                 String deliveryAddress, String deliveryZone) {

        if (restaurant == null || items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Invalid order data");
        }

        this.id = id;
        this.restaurant = restaurant;
        this.items = new ArrayList<>(items);
        this.deliveryAddress = deliveryAddress;
        this.deliveryZone = deliveryZone;

        this.status = OrderStatus.PENDING;
        this.paymentStatus = PaymentStatus.UNPAID;
        this.paymentMethod = null;

        this.deliveryDistance = 0;
        this.deliveryFee = 0;
        this.finalBill = getTotal();
    }

    /**
     * Prevents changes to delivery information
     * after the order has been delivered.
     *
     * Payment recording is handled separately
     * and remains possible after delivery.
     */
    private void ensureModifiable() {
        if (status == OrderStatus.DELIVERED) {
            throw new IllegalStateException(
                "Delivered orders cannot be modified");
        }
    }

    /**
     * Returns the unique order ID.
     *
     * @return the order ID
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the restaurant associated with the order.
     *
     * @return the restaurant
     */
    public Restaurant getRestaurant() {
        return restaurant;
    }

    /**
     * Returns a copy of the ordered items list.
     *
     * @return a new list containing the order items
     */
    public List<OrderItem> getItems() {
        return new ArrayList<>(items);
    }

    /**
     * Returns the customer delivery address.
     *
     * @return the delivery address
     */
    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    /**
     * Returns the delivery zone.
     *
     * @return the delivery zone
     */
    public String getDeliveryZone() {
        return deliveryZone;
    }

    /**
     * Returns the current order status.
     *
     * @return the order status
     */
    public OrderStatus getStatus() {
        return status;
    }

    /**
     * Updates the order status if the transition is allowed.
     *
     * Valid transitions: PENDING to CONFIRMED or CANCELLED,
     * CONFIRMED to PREPARING, PREPARING to READY, READY to
     * OUT_FOR_DELIVERY (only with an assigned driver), and
     * OUT_FOR_DELIVERY to DELIVERED.
     *
     * @param newStatus the new order status
     * @throws IllegalArgumentException if newStatus is null
     * @throws IllegalStateException if the order is delivered
     *         or cancelled, or the transition is not allowed
     */
    public void setStatus(OrderStatus newStatus) {

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Status cannot be null");
        }

        if (status == OrderStatus.DELIVERED
                || status == OrderStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Completed or cancelled orders cannot be modified");
        }

        boolean valid = false;

        switch (status) {

            case PENDING:
                valid = newStatus == OrderStatus.CONFIRMED
                        || newStatus == OrderStatus.CANCELLED;
                break;

            case CONFIRMED:
                valid = newStatus == OrderStatus.PREPARING;
                break;

            case PREPARING:
                valid = newStatus == OrderStatus.READY;
                break;

            case READY:
                valid = newStatus == OrderStatus.OUT_FOR_DELIVERY
                        && assignedDriver != null;
                break;

            case OUT_FOR_DELIVERY:
                valid = newStatus == OrderStatus.DELIVERED;
                break;

            default:
                valid = false;
        }

        if (!valid) {
            throw new IllegalStateException(
                    "Invalid order status transition");
        }

        this.status = newStatus;
    }
    /**
     * Returns the assigned driver.
     *
     * @return assigned driver, or null
     */
    public Driver getAssignedDriver() {
        return assignedDriver;
    }

    /**
     * Ensures that the order has not been delivered.
     */
    private void ensureOrderNotDelivered() {
        if (status == OrderStatus.DELIVERED) {
            throw new IllegalStateException(
                "Delivered orders cannot be modified");
        }
    }
    /**
     * Assigns a driver to the order.
     *
     * @param driver the driver to assign
     */
    public void setAssignedDriver(Driver driver) {
        ensureOrderNotDelivered();
        this.assignedDriver = driver;
    }

    /**
     * Calculates the subtotal of ordered items.
     *
     * @return subtotal before delivery fees
     */
    public double getTotal() {

        double total = 0;

        for (OrderItem item : items) {
            total += item.getSubtotal();
        }

        return total;
    }

    /**
     * Returns the delivery distance.
     *
     * @return distance in kilometers
     */
    public double getDeliveryDistance() {
        return deliveryDistance;
    }

    /**
     * Updates the delivery distance.
     *
     * @param distance delivery distance
     * @throws IllegalArgumentException if invalid
     */
    public void setDeliveryDistance(double distance) {
    	ensureOrderNotDelivered();
        if (Double.isNaN(distance) || Double.isInfinite(distance)
                || distance < 0) {
            throw new IllegalArgumentException("Invalid distance");
        }

        this.deliveryDistance = distance;
    }

    /**
     * Returns the delivery fee.
     *
     * @return delivery fee
     */
    public double getDeliveryFee() {
        return deliveryFee;
    }

    /**
     * Updates the delivery fee.
     *
     * @param deliveryFee new delivery fee
     * @throws IllegalArgumentException if invalid
     */
    public void setDeliveryFee(double deliveryFee) {
        ensureOrderNotDelivered();

        if (Double.isNaN(deliveryFee) || Double.isInfinite(deliveryFee)
                || deliveryFee < 0) {
            throw new IllegalArgumentException("Invalid delivery fee");
        }

        this.deliveryFee = deliveryFee;
    }

    /**
     * Returns the final bill amount.
     *
     * @return final bill
     */
    public double getFinalBill() {
        return finalBill;
    }

    /**
     * Updates the final bill amount.
     *
     * @param finalBill new final bill
     * @throws IllegalArgumentException if invalid
     */
    public void setFinalBill(double finalBill) {
        ensureOrderNotDelivered();

        if (Double.isNaN(finalBill) || Double.isInfinite(finalBill)
                || finalBill < 0) {
            throw new IllegalArgumentException("Invalid final bill");
        }

        this.finalBill = finalBill;
        
    }
    /**
     * Returns the current payment status.
     *
     * @return payment status
     */
    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    /**
     * Returns the payment method.
     *
     * @return payment method, or null
     */
    public String getPaymentMethod() {
        return paymentMethod;
    }


/**
 * Returns the customer's email address.
 */
public String getCustomerEmail() {
    return customerEmail;
}

/**
 * Sets the customer's email address.
 */
public void setCustomerEmail(String customerEmail) {
    ensureOrderNotDelivered();

    if (customerEmail == null
            || customerEmail.isBlank()
            || !customerEmail.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

        throw new IllegalArgumentException(
                "Invalid customer email address");
    }

    this.customerEmail = customerEmail.trim();
}

    /**
     * Marks the order as paid.
     *
     * Cash payment may be recorded after delivery.
     * PaymentService validates the payment before
     * calling this method.
     *
     * @param method the payment method
     * @throws IllegalArgumentException if method is invalid
     */
    public void markAsPaid(String method) {

        if (method == null || method.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid payment method");
        }

        this.paymentMethod = method;
        this.paymentStatus = PaymentStatus.PAID;
    }
    
}
