# Smart Food Delivery – Desktop GUI

## Requirements

- Java JDK 21
- Eclipse IDE
- Maven
- Java Swing

## How to Run the Application

1. Import the project into Eclipse as an Existing Maven Project.
2. Make sure JDK 21 is installed and configured.
3. Allow Maven to download the required dependencies.
4. Open DesktopApp.java in the smart_food_delivery.presentation package.
5. Right-click DesktopApp.java and select Run As → Java Application.

The original LoginUI.java remains available as a console-based interface.

## Customer Features

- Login and logout.
- Browse available restaurants.
- View available menu items.
- Add, remove and modify cart items.
- Choose Standard, Express or Scheduled orders.
- View automatically calculated prices.
- Confirm and track orders.
- Cancel pending orders.
- Record cash payments after delivery.

## Manager Features

- View all customer orders.
- Assign drivers using the Nearest or Fastest strategy.
- Update order status.
- Monitor driver availability.
- View order notifications.
- Enable or disable promotions.

## Automatic Pricing Policy

The system automatically selects the appropriate pricing strategy.

### Normal Pricing

The original food price is applied when there is no active promotion and the current time is outside peak hours.

### Peak Hour Pricing

A 20% increase is applied to the food subtotal during the following periods:

- 12:00 PM to 2:00 PM
- 6:00 PM to 9:00 PM

The system determines peak hours using the local computer time.

### Promotional Pricing

A 10% discount is applied to the food subtotal when the manager enables a promotion.

An active promotion takes priority over peak-hour pricing.

The customer cannot manually select the pricing policy.

Express fees and delivery charges are calculated separately.

Pricing is determined at checkout, and confirmed orders retain their original prices.

## Order Types

- Standard Order: Regular delivery.
- Express Order: Urgent delivery with an additional fee of 10.
- Scheduled Order: Delivery scheduled for a future date and time.

Scheduled orders are managed manually by the manager.

## Order Workflow

1. The customer logs in.
2. The customer selects a restaurant and menu items.
3. The customer enters delivery information and selects an order type.
4. The system automatically calculates the final price.
5. The customer confirms the order.
6. The manager assigns an eligible driver.
7. The manager updates the order status.
8. The order is delivered.
9. Cash payment is recorded.

## Order Status

PENDING → CONFIRMED → PREPARING → READY → OUT_FOR_DELIVERY → DELIVERED

Pending orders can also be cancelled.

## Design Patterns

### Strategy Pattern

Used for interchangeable pricing and driver selection algorithms.

Pricing strategies:

- NormalPricing
- ExpressPricing
- PeakHourPricing
- PromotionalPricing

Driver selection strategies:

- NearestDriverStrategy
- FastestDriverStrategy

### Observer Pattern

Used to generate notifications when drivers are assigned and order statuses change.

## GUI Classes

- DesktopApp.java: Contains customer and manager interfaces.
- DesktopSession.java: Connects the GUI with the existing business logic and manages automatic pricing and user permissions.
- LoginPanel.java: Provides the graphical login interface.

## Testing

DesktopSessionSmoke.java provides a standalone test for the desktop workflow, including automatic pricing, role permissions, order creation, delivery and payment.

The original unit tests remain available.

Run the following Maven command to execute the configured test suite and generate the JaCoCo report:

mvn clean verify

## Project Limitations

- Restaurant and driver information is demonstration data.
- Orders and promotions are stored in memory during application execution.
- Delivery distance is entered manually.
- Email addresses can be stored with orders, but the GUI does not send actual emails.
- Existing domain classes, services and repository classes remain unchanged.