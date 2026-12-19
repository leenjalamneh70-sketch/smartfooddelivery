package smart_food_delivery.presentation;

import smart_food_delivery.domain.*;
import smart_food_delivery.domain.MenuItem;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

public final class DesktopApp {

    private static final Color INK = new Color(25, 48, 43),
            GREEN = new Color(18, 111, 83),
            BG = new Color(242, 246, 243),
            WHITE = Color.WHITE,
            MUTED = new Color(89, 105, 99),
            LINE = new Color(219, 229, 223);

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT);

    private final DesktopSession session = new DesktopSession();
    private final JFrame frame = new JFrame("Smart Food Delivery");

    private JPanel content;
    private JTabbedPane tabs;

    private final Map<MenuItem, Integer> cart = new LinkedHashMap<>();
    private Restaurant restaurant;
    private List<MenuItem> menu = Collections.emptyList();
    private List<Order> visibleOrders = Collections.emptyList();

    private DefaultTableModel menuModel, cartModel, orderModel, fleetModel;
    private JTable menuTable, cartTable, orderTable;
    private JLabel restaurantInfo, cartTotal;
    private JTextArea orderDetail, eventLog;
    private JTextField address, zone, email, scheduled;

    private JComboBox<String> orderType;
    private JCheckBox promotionToggle;
    private JLabel pricingStatus;

    private JSpinner distance;
    private JButton cancel, assign, advance, pay;
    private JComboBox<String> driverStrategy;

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {
                UIManager.setLookAndFeel(
                        UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            for (Object key : Collections.list(UIManager.getDefaults().keys())) {
                if (UIManager.get(key) instanceof FontUIResource) {
                    UIManager.put(key,
                            new FontUIResource("SansSerif", Font.PLAIN, 14));
                }
            }

            UIManager.put("TabbedPane.selected", WHITE);

            new DesktopApp().showLogin();
        });
    }

    private DesktopApp() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(920, 660));
        frame.setSize(1180, 780);
        frame.setLocationRelativeTo(null);
    }

    private JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(BG);
        return p;
    }

    private JPanel card(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(WHITE);

        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                new EmptyBorder(18, 20, 18, 20)));

        return p;
    }

    private JLabel label(String text, int size,
            boolean bold, Color color) {

        JLabel l = new JLabel(text);

        l.setFont(new Font("SansSerif",
                bold ? Font.BOLD : Font.PLAIN, size));

        l.setForeground(color);
        return l;
    }

    private JButton button(String text, boolean primary,
            Runnable action) {

        JButton b = new JButton(text);

        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setBackground(primary ? GREEN : WHITE);
        b.setForeground(primary ? WHITE : INK);
        b.setOpaque(true);
        b.setFocusPainted(false);

        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? GREEN : LINE),
                new EmptyBorder(10, 16, 10, 16)));

        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> safe(action));

        return b;
    }

    private void safe(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(frame,
                    e.getMessage() == null
                            ? "Unable to complete this action."
                            : e.getMessage(),
                    "Please check", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(frame, text,
                "Smart Food Delivery",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private String money(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private JPanel vertical() {
        JPanel p = panel(new FlowLayout(FlowLayout.LEFT));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    private JPanel header(String subtitle, boolean loggedIn) {

        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setBackground(INK);
        p.setBorder(new EmptyBorder(20, 26, 20, 26));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));

        brand.add(label("SMART FOOD  /  DELIVERY",
                22, true, WHITE));

        brand.add(Box.createVerticalStrut(5));

        brand.add(label(subtitle,
                13, false, new Color(193, 220, 205)));

        p.add(brand, BorderLayout.WEST);

        if (loggedIn) {
            p.add(button("Sign out", false, () -> {
                session.signOut();
                cart.clear();
                showLogin();
            }), BorderLayout.EAST);
        }

        return p;
    }

    private JPanel shell(String subtitle, boolean loggedIn) {

        JPanel root = panel(new BorderLayout());

        root.add(header(subtitle, loggedIn), BorderLayout.NORTH);

        content = panel(new BorderLayout(16, 16));
        content.setBorder(new EmptyBorder(22, 26, 22, 26));
        root.add(content);

        JLabel foot = label(
                "Local demonstration  •  Orders are kept during this session",
                12, false, MUTED);

        foot.setBorder(new EmptyBorder(0, 26, 12, 26));

        root.add(foot, BorderLayout.SOUTH);
        frame.setContentPane(root);

        return root;
    }

    private void showLogin() {

        LoginPanel login =
                new LoginPanel(session::signIn, this::showDashboard);

        frame.setContentPane(login);
        frame.getRootPane().setDefaultButton(login.getSubmitButton());
        frame.setVisible(true);
        frame.revalidate();
        frame.repaint();

        SwingUtilities.invokeLater(login::focusUsername);
    }

    private void field(JPanel p, String title, JComponent input) {

        JLabel l = label(title, 13, true, INK);

        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        p.add(l);
        p.add(Box.createVerticalStrut(5));
        p.add(input);
        p.add(Box.createVerticalStrut(12));
    }

    private void showDashboard() {

        shell(session.getUser().getUsername() + "  •  "
                + session.getUser().getRole().toUpperCase(Locale.ROOT),
                true);

        frame.getRootPane().setDefaultButton(null);

        orderModel = null;
        orderTable = null;
        orderDetail = null;
        fleetModel = null;
        eventLog = null;
        promotionToggle = null;
        pricingStatus = null;
        assign = null;
        advance = null;
        visibleOrders = Collections.emptyList();

        tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 15));

        if (!session.isManager()) {
            tabs.addTab("  Browse & order  ", shop());
        }

        tabs.addTab(session.isManager()
                ? "  Manage orders  " : "  My orders  ", tracking());

        if (session.isManager()) {
            tabs.addTab("  Fleet & activity  ", fleet());
            tabs.addTab("  Pricing & promotions  ", promotions());
        }

        tabs.addChangeListener(e -> refreshOrders());

        content.add(tabs);

        refreshOrders();
        frame.revalidate();
        frame.repaint();
    }

    private DefaultTableModel model(String... cols) {

        return new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    private JTable table(DefaultTableModel model) {

        JTable t = new JTable(model);

        t.setRowHeight(34);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 1));

        t.setSelectionBackground(new Color(214, 237, 224));
        t.setSelectionForeground(INK);
        t.setForeground(INK);
        t.setFillsViewportHeight(true);

        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        t.getTableHeader().setBackground(new Color(230, 238, 232));
        t.getTableHeader().setForeground(INK);

        return t;
    }

    private JScrollPane scroll(Component c) {

        JScrollPane s = new JScrollPane(c);
        s.setBorder(BorderFactory.createLineBorder(LINE));
        s.getViewport().setBackground(WHITE);

        return s;
    }

    private JPanel shop() {

        JPanel root = panel(new BorderLayout(14, 14));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel browse = card(new BorderLayout(0, 12));

        JPanel top = vertical();
        top.setOpaque(false);

        top.add(label("Choose a restaurant", 23, true, INK));
        top.add(Box.createVerticalStrut(10));

        List<Restaurant> open = session.restaurants();

        JComboBox<String> choices = new JComboBox<>(
                open.stream()
                        .map(Restaurant::getName)
                        .toArray(String[]::new));

        choices.setAlignmentX(Component.LEFT_ALIGNMENT);
        choices.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        top.add(choices);

        restaurantInfo = label(" ", 13, false, MUTED);

        top.add(Box.createVerticalStrut(8));
        top.add(restaurantInfo);

        browse.add(top, BorderLayout.NORTH);

        menuModel = model("Menu item", "Price");
        menuTable = table(menuModel);

        browse.add(scroll(menuTable));

        JSpinner quantity =
                new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));

        JPanel add = panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        add.setOpaque(false);

        add.add(label("Qty", 14, true, INK));
        add.add(quantity);

        add.add(button("Add to cart", true, () -> {

            int row = menuTable.getSelectedRow();

            if (row < 0) {
                throw new IllegalArgumentException("Select a menu item.");
            }

            try {
                quantity.commitEdit();
            } catch (java.text.ParseException e) {
                throw new IllegalArgumentException("Enter a valid quantity.");
            }

            MenuItem item = menu.get(row);

            int count = cart.getOrDefault(item, 0)
                    + (Integer) quantity.getValue();

            if (count > 99) {
                throw new IllegalArgumentException("Maximum 99 per item.");
            }

            cart.put(item, count);
            refreshCart();
        }));

        browse.add(add, BorderLayout.SOUTH);

        JPanel basket = card(new BorderLayout(0, 12));

        basket.add(label("Your cart", 23, true, INK), BorderLayout.NORTH);

        cartModel = model("Item", "Qty", "Subtotal");
        cartTable = table(cartModel);

        JPanel basketBody = panel(new BorderLayout(0, 10));
        basketBody.setOpaque(false);
        basketBody.add(scroll(cartTable));

        JPanel edits = panel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        edits.setOpaque(false);

        edits.add(button("− 1", false, () -> adjustCart(-1)));
        edits.add(button("+ 1", false, () -> adjustCart(1)));
        edits.add(button("Remove", false, () -> adjustCart(0)));

        basketBody.add(edits, BorderLayout.SOUTH);
        basket.add(basketBody);

        JPanel checkout = vertical();
        checkout.setOpaque(false);

        cartTotal = label("Subtotal  0.00", 21, true, GREEN);

        checkout.add(cartTotal);
        checkout.add(Box.createVerticalStrut(10));

        JButton next =
                button("Continue to checkout", true, this::checkout);

        next.setAlignmentX(Component.LEFT_ALIGNMENT);
        checkout.add(next);

        basket.add(checkout, BorderLayout.SOUTH);

        JPanel two = panel(new GridLayout(1, 2, 14, 0));

        two.add(browse);
        two.add(basket);
        root.add(two);

        choices.addActionListener(e -> {

            if (choices.getSelectedIndex() < 0) {
                return;
            }

            Restaurant selected = open.get(choices.getSelectedIndex());

            if (selected == restaurant) {
                return;
            }

            if (!cart.isEmpty()
                    && JOptionPane.showConfirmDialog(frame,
                            "Changing restaurants clears your cart. Continue?",
                            "Change restaurant",
                            JOptionPane.YES_NO_OPTION)
                    != JOptionPane.YES_OPTION) {

                choices.setSelectedIndex(open.indexOf(restaurant));
                return;
            }

            cart.clear();
            restaurant = selected;
            refreshMenu();
            refreshCart();
        });

        restaurant = open.isEmpty() ? null : open.get(0);

        cart.clear();
        refreshMenu();
        refreshCart();

        return root;
    }

    private void refreshMenu() {

        menuModel.setRowCount(0);
        menu = session.menu(restaurant);

        for (MenuItem item : menu) {
            menuModel.addRow(new Object[]{
                item.getName(), money(item.getPrice())
            });
        }

        restaurantInfo.setText(restaurant == null
                ? "No open restaurants"
                : "Zone: " + restaurant.getDeliveryZone()
                    + "  |  Minimum: " + money(restaurant.getMinimumOrder()));

        if (!menu.isEmpty()) {
            menuTable.setRowSelectionInterval(0, 0);
        }
    }

    private List<OrderItem> items() {

        List<OrderItem> items = new ArrayList<>();

        cart.forEach((k, v) -> items.add(new OrderItem(k, v)));

        return items;
    }

    private void refreshCart() {

        cartModel.setRowCount(0);
        double subtotal = 0;

        for (OrderItem item : items()) {

            subtotal += item.getSubtotal();

            cartModel.addRow(new Object[]{
                item.getItem().getName(),
                item.getQuantity(),
                money(item.getSubtotal())
            });
        }

        cartTotal.setText("Subtotal  " + money(subtotal));
    }

    private void adjustCart(int delta) {

        int row = cartTable.getSelectedRow();

        if (row < 0) {
            throw new IllegalArgumentException("Select a cart item.");
        }

        MenuItem item = new ArrayList<>(cart.keySet()).get(row);

        int count = delta == 0 ? 0 : cart.get(item) + delta;

        if (count > 99) {
            throw new IllegalArgumentException("Maximum 99 per item.");
        }

        if (count <= 0) {
            cart.remove(item);
        } else {
            cart.put(item, count);
        }

        refreshCart();

        if (cartModel.getRowCount() > 0) {

            int index = Math.min(row, cartModel.getRowCount() - 1);

            cartTable.setRowSelectionInterval(index, index);
        }
    }

    private void checkout() {

        if (cart.isEmpty()) {
            throw new IllegalArgumentException("Your cart is empty.");
        }

        JPanel f = vertical();

        address = new JTextField(30);
        zone = new JTextField(restaurant.getDeliveryZone());
        email = new JTextField();

        scheduled = new JTextField(
                LocalDateTime.now().plusHours(1).format(DATE));

        orderType = new JComboBox<>(
                new String[]{"Standard", "Express", "Scheduled"});

        distance = new JSpinner(
                new SpinnerNumberModel(2.0, 0.0, 1000.0, 0.5));

        field(f, "Delivery address", address);
        field(f, "Delivery zone", zone);
        field(f, "Email (optional; stored with order)", email);
        field(f, "Order type", orderType);
        field(f, "Scheduled time (yyyy-MM-dd HH:mm)", scheduled);

        scheduled.setEnabled(false);

        orderType.addActionListener(e ->
                scheduled.setEnabled(
                        "Scheduled".equals(orderType.getSelectedItem())));

        field(f, "Delivery distance (km, demo input)", distance);

        JLabel policyHint = label(
                "Pricing is calculated automatically at confirmation.",
                13, false, MUTED);

        policyHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        f.add(policyHint);

        while (JOptionPane.showConfirmDialog(frame, f, "Checkout",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {

            try {

                distance.commitEdit();

                String type = (String) orderType.getSelectedItem();

                LocalDateTime time = "Scheduled".equals(type)
                        ? LocalDateTime.parse(scheduled.getText().trim(), DATE)
                        : null;

                double km = ((Number) distance.getValue()).doubleValue();

                if (Math.abs(km * 100 - Math.round(km * 100)) > 0.000001) {
                    throw new IllegalArgumentException(
                            "Distance must have at most two decimal places.");
                }

                DesktopSession.PriceQuote quote = session.quote(
                        restaurant, items(), address.getText(),
                        zone.getText(), type, time, email.getText(), km);

                String summary =
                        "Pricing policy: " + quote.getPolicy()
                        + "\nFood subtotal: " + money(quote.getFoodTotal())
                        + "\nPricing adjustment: " + money(quote.getPricingAdjustment())
                        + "\nExpress fee: " + money(quote.getExpressFee())
                        + "\nDelivery fee: " + money(quote.getDeliveryFee())
                        + "\nFinal bill: " + money(quote.getFinalBill())
                        + "\nCash payment after delivery.";

                if (JOptionPane.showConfirmDialog(frame, summary,
                        "Confirm order", JOptionPane.OK_CANCEL_OPTION)
                        != JOptionPane.OK_OPTION) {
                    continue;
                }

                Order o = session.place(quote);

                cart.clear();
                refreshCart();
                refreshOrders();
                tabs.setSelectedIndex(1);

                message("Order #" + o.getId() + " placed successfully.");

                return;

            } catch (Exception e) {
                message("Please check your order: " + e.getMessage());
            }
        }
    }

    private JPanel tracking() {

        JPanel root = panel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel list = card(new BorderLayout(0, 12));

        list.add(label(session.isManager()
                ? "Order management" : "Your orders",
                23, true, INK), BorderLayout.NORTH);

        orderModel = model("Order", "Restaurant", "Type",
                "Status", "Final bill", "Payment");

        orderTable = table(orderModel);
        list.add(scroll(orderTable));

        JPanel controls = panel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        controls.setOpaque(false);

        controls.add(button("Refresh", false, this::refreshOrders));

        cancel = button("Cancel order", false, () -> {

            if (JOptionPane.showConfirmDialog(frame,
                    "Cancel this pending order?", "Cancel order",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {

                session.cancel(selectedOrder());
                refreshOrders();
            }
        });

        controls.add(cancel);

        pay = button("Record cash payment", true, () -> {

            Order o = selectedOrder();

            String amount = JOptionPane.showInputDialog(frame,
                    "Enter received cash amount:",
                    Double.toString(o.getFinalBill()));

            if (amount != null) {

                session.pay(o, Double.parseDouble(amount.trim()));

                refreshOrders();
                message("Cash payment recorded.");
            }
        });

        controls.add(pay);

        if (session.isManager()) {

            driverStrategy =
                    new JComboBox<>(new String[]{"Nearest", "Fastest"});

            assign = button("Assign driver", false, () -> {

                session.assign(selectedOrder(),
                        driverStrategy.getSelectedIndex() == 1);

                refreshOrders();
            });

            advance = button("Next status", true, () -> {

                session.advance(selectedOrder());
                refreshOrders();
            });

            JPanel managerControls =
                    panel(new FlowLayout(FlowLayout.LEFT, 6, 0));

            managerControls.setOpaque(false);
            managerControls.add(label("Driver selection", 13, true, INK));
            managerControls.add(driverStrategy);
            managerControls.add(assign);
            managerControls.add(advance);

            JPanel allControls = vertical();
            allControls.setOpaque(false);

            controls.setAlignmentX(Component.LEFT_ALIGNMENT);
            managerControls.setAlignmentX(Component.LEFT_ALIGNMENT);

            allControls.add(controls);
            allControls.add(Box.createVerticalStrut(6));
            allControls.add(managerControls);

            list.add(allControls, BorderLayout.SOUTH);
        }

        if (!session.isManager()) {
            list.add(controls, BorderLayout.SOUTH);
        }

        root.add(list);

        JPanel details = card(new BorderLayout(0, 10));

        details.add(label("Order details", 20, true, INK),
                BorderLayout.NORTH);

        orderDetail = new JTextArea(8, 45);

        orderDetail.setEditable(false);
        orderDetail.setFont(new Font("SansSerif", Font.PLAIN, 14));
        orderDetail.setForeground(INK);

        details.add(scroll(orderDetail));
        root.add(details, BorderLayout.SOUTH);

        orderTable.getSelectionModel().addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()) {
                showOrder();
            }
        });

        return root;
    }

    private JPanel fleet() {

        JPanel root = panel(new GridLayout(2, 1, 12, 12));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel a = card(new BorderLayout(0, 10));

        a.add(label("Delivery fleet", 22, true, INK),
                BorderLayout.NORTH);

        fleetModel = model("Driver", "Availability",
                "Distance (km)", "Estimated minutes");

        a.add(scroll(table(fleetModel)));

        root.add(a);

        JPanel b = card(new BorderLayout(0, 10));

        b.add(label("Order notifications", 22, true, INK),
                BorderLayout.NORTH);

        eventLog = new JTextArea();
        eventLog.setEditable(false);

        b.add(scroll(eventLog));
        root.add(b);

        return root;
    }

    private JPanel promotions() {

        JPanel root = panel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel settings = card(new BorderLayout(0, 16));

        settings.add(label("Pricing & promotions", 23, true, INK),
                BorderLayout.NORTH);

        JPanel controls = vertical();
        controls.setOpaque(false);

        pricingStatus = label(
                "Current policy: " + session.currentPricingPolicy(),
                20, true, GREEN);

        controls.add(pricingStatus);
        controls.add(Box.createVerticalStrut(18));

        promotionToggle = new JCheckBox(
                "Enable promotion (-10% on food subtotal)",
                session.isPromotionActive());

        promotionToggle.setOpaque(false);
        promotionToggle.setForeground(INK);
        promotionToggle.setAlignmentX(Component.LEFT_ALIGNMENT);

        promotionToggle.addActionListener(e -> safe(() -> {

            session.setPromotionActive(promotionToggle.isSelected());
            refreshPricing();
        }));

        controls.add(promotionToggle);
        controls.add(Box.createVerticalStrut(20));

        controls.add(label(
                "Automatic peak hours: 12:00–14:00 and 18:00–21:00",
                14, true, INK));

        controls.add(Box.createVerticalStrut(8));

        controls.add(label(
                "Active promotion takes priority over peak pricing.",
                14, false, MUTED));

        controls.add(Box.createVerticalStrut(8));

        controls.add(label(
                "Changes apply to new orders only. Express and delivery fees remain separate.",
                14, false, MUTED));

        controls.add(Box.createVerticalStrut(20));

        JButton refresh =
                button("Refresh current policy", false, this::refreshPricing);

        refresh.setAlignmentX(Component.LEFT_ALIGNMENT);
        controls.add(refresh);

        settings.add(controls, BorderLayout.CENTER);
        root.add(settings, BorderLayout.NORTH);

        return root;
    }

    private void refreshPricing() {

        if (session.isManager()
                && pricingStatus != null && promotionToggle != null) {

            pricingStatus.setText(
                    "Current policy: " + session.currentPricingPolicy());

            promotionToggle.setSelected(session.isPromotionActive());
        }
    }

    private Order selectedOrder() {

        int row = orderTable.getSelectedRow();

        if (row < 0 || row >= visibleOrders.size()) {
            throw new IllegalArgumentException("Select an order.");
        }

        return visibleOrders.get(row);
    }

    private void refreshOrders() {

        if (orderModel == null) {
            return;
        }

        Order before = null;

        int row = orderTable.getSelectedRow();

        if (row >= 0 && row < visibleOrders.size()) {
            before = visibleOrders.get(row);
        }

        visibleOrders = session.visibleOrders();

        orderModel.setRowCount(0);

        for (Order o : visibleOrders) {

            orderModel.addRow(new Object[]{
                "#" + o.getId(),
                o.getRestaurant().getName(),
                o.getClass().getSimpleName().replace("Order", ""),
                o.getStatus().toString().replace('_', ' '),
                money(o.getFinalBill()),
                o.getPaymentStatus()
            });
        }

        if (!visibleOrders.isEmpty()) {

            int index = visibleOrders.indexOf(before);

            if (index < 0) {
                index = visibleOrders.size() - 1;
            }

            orderTable.setRowSelectionInterval(index, index);
        }

        showOrder();
        refreshPricing();

        if (session.isManager() && fleetModel != null) {

            fleetModel.setRowCount(0);

            for (Driver d : session.drivers()) {

                fleetModel.addRow(new Object[]{
                    d.getName(),
                    d.isAvailable() ? "Available" : "Busy",
                    d.getDistance(),
                    d.getEstimatedMinutes()
                });
            }

            eventLog.setText(String.join("\n", session.events()));
            eventLog.setCaretPosition(eventLog.getDocument().getLength());
        }
    }

    private void showOrder() {

        if (orderDetail == null) {
            return;
        }

        int row = orderTable.getSelectedRow();

        Order o = row >= 0 && row < visibleOrders.size()
                ? visibleOrders.get(row) : null;

        boolean pending = o != null
                && o.getStatus() == OrderStatus.PENDING;

        boolean delivered = o != null
                && o.getStatus() == OrderStatus.DELIVERED;

        cancel.setEnabled(pending);

        pay.setEnabled(delivered
                && o.getPaymentStatus() != PaymentStatus.PAID);

        if (session.isManager() && assign != null) {

            boolean active = o != null && !delivered
                    && o.getStatus() != OrderStatus.CANCELLED;

            assign.setEnabled(active && o.getAssignedDriver() == null);

            advance.setEnabled(active
                    && (o.getStatus() != OrderStatus.READY
                            || o.getAssignedDriver() != null));
        }

        if (o == null) {
            orderDetail.setText("No order selected.");
            return;
        }

        StringBuilder s = new StringBuilder("Order #")
                .append(o.getId())
                .append("   |   ")
                .append(o.getStatus())
                .append("\n")
                .append("Address: ")
                .append(o.getDeliveryAddress())
                .append("   |   Zone: ")
                .append(o.getDeliveryZone())
                .append("\n")
                .append("Driver: ")
                .append(o.getAssignedDriver() == null
                        ? "Not assigned" : o.getAssignedDriver().getName())
                .append("   |   Distance: ")
                .append(o.getDeliveryDistance())
                .append(" km\n");

        if (o instanceof ScheduledOrder) {

            s.append("Scheduled: ")
                    .append(((ScheduledOrder) o)
                            .getScheduledTime().format(DATE))
                    .append("\n");
        }

        for (OrderItem i : o.getItems()) {

            s.append(i.getQuantity())
                    .append(" × ")
                    .append(i.getItem().getName())
                    .append("  ")
                    .append(money(i.getSubtotal()))
                    .append("\n");
        }

        s.append("Pricing policy: ")
                .append(session.orderPricingPolicy(o))
                .append("\n")
                .append("Food: ")
                .append(money(o.getTotal()))
                .append("  |  Pricing adjustment: ")
                .append(money(session.orderPricingAdjustment(o)))
                .append("  |  Express fee: ")
                .append(money(session.orderExpressFee(o)))
                .append("  |  Delivery fee: ")
                .append(money(session.orderDeliveryFee(o)))
                .append("  |  Final: ")
                .append(money(o.getFinalBill()))
                .append("\nPayment: ")
                .append(o.getPaymentStatus());

        orderDetail.setText(s.toString());
        orderDetail.setCaretPosition(0);
    }
}