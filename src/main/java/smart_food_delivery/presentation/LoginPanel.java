package smart_food_delivery.presentation;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.function.BiFunction;

/** Branded login screen; authentication is delegated to the existing desktop session. */
public final class LoginPanel extends JPanel {
    private static final Color CREAM = new Color(250, 248, 243);
    private static final Color FOREST = new Color(22, 68, 52);
    private static final Color INK = new Color(25, 48, 43);
    private static final Color MUTED = new Color(93, 106, 101);
    private static final Color LINE = new Color(205, 217, 207);
    private static final Color ERROR = new Color(165, 48, 41);
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JCheckBox showPassword = new JCheckBox("Show password");
    private final JLabel error = new JLabel(" ");
    private final JButton submit = new SignInButton();

    public LoginPanel(BiFunction<String, String, Boolean> authenticate, Runnable onSuccess) {
        super(new GridLayout(1, 2, 0, 0));
        setBackground(CREAM);
        setBorder(new EmptyBorder(18, 18, 18, 18));
        add(new PhotoPanel());
        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(342, 510));
        form.add(Box.createVerticalGlue());
        addAligned(form, text("Welcome back.", 39, Font.BOLD, INK));
        form.add(Box.createVerticalStrut(9));
        addAligned(form, text("Sign in to your account to continue.", 15, Font.PLAIN, MUTED));
        form.add(Box.createVerticalStrut(33));
        addField(form, "Username", username);
        form.add(Box.createVerticalStrut(17));
        addField(form, "Password", password);
        form.add(Box.createVerticalStrut(11));
        showPassword.setOpaque(false);
        showPassword.setForeground(MUTED);
        showPassword.setFont(new Font("SansSerif", Font.PLAIN, 13));
        showPassword.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        final char echo = password.getEchoChar();
        showPassword.addActionListener(e -> password.setEchoChar(showPassword.isSelected() ? (char) 0 : echo));
        addAligned(form, showPassword);
        form.add(Box.createVerticalStrut(12));
        error.setForeground(ERROR);
        error.setFont(new Font("SansSerif", Font.PLAIN, 13));
        error.setPreferredSize(new Dimension(342, 20));
        error.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        error.getAccessibleContext().setAccessibleName("Login error");
        addAligned(form, error);
        form.add(Box.createVerticalStrut(10));
        submit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        submit.setPreferredSize(new Dimension(342, 52));
        addAligned(form, submit);
        form.add(Box.createVerticalGlue());
        right.add(form);
        add(right);

        submit.addActionListener(e -> {
            String name = username.getText().trim();
            char[] chars = password.getPassword();
            try {
                if (name.isEmpty() || chars.length == 0) {
                    error.setText("Enter your username and password.");
                    if (name.isEmpty()) username.requestFocusInWindow(); else password.requestFocusInWindow();
                    return;
                }
                if (authenticate.apply(name, new String(chars))) {
                    error.setText(" ");
                    onSuccess.run();
                } else {
                    error.setText("Incorrect username or password.");
                    password.requestFocusInWindow();
                }
            } catch (RuntimeException ex) {
                error.setText("Unable to sign in. Please try again.");
            } finally {
                Arrays.fill(chars, '\0');
                password.setText("");
                showPassword.setSelected(false);
                password.setEchoChar(echo);
            }
        });
        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> submit.doClick());
    }

    public JButton getSubmitButton() { return submit; }
    public void focusUsername() { username.requestFocusInWindow(); }

    private static JLabel text(String value, int size, int style, Color color) {
        JLabel label = new JLabel(value);
        label.setFont(new Font("SansSerif", style, size));
        label.setForeground(color);
        return label;
    }
    private static void addAligned(JPanel form, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(component);
    }
    private static void addField(JPanel form, String title, JTextComponent input) {
        JLabel label = text(title, 14, Font.BOLD, INK);
        label.setLabelFor(input);
        addAligned(form, label);
        form.add(Box.createVerticalStrut(7));
        input.setFont(new Font("SansSerif", Font.PLAIN, 16));
        input.setForeground(INK);
        input.setCaretColor(FOREST);
        input.setBackground(Color.WHITE);
        input.setSelectionColor(new Color(217, 234, 220));
        input.setSelectedTextColor(INK);
        input.setOpaque(false);
        input.setBorder(new FieldBorder());
        input.setPreferredSize(new Dimension(342, 51));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 51));
        input.getAccessibleContext().setAccessibleName(title);
        input.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { input.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { input.repaint(); }
        });
        // A rounded white background sits behind the transparent text component.
        JPanel surface = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D gg = (Graphics2D) g.create();
                gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                gg.setColor(Color.WHITE);
                gg.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                gg.dispose();
            }
        };
        surface.setOpaque(false);
        surface.add(input);
        surface.setPreferredSize(new Dimension(342, 51));
        surface.setMaximumSize(new Dimension(Integer.MAX_VALUE, 51));
        addAligned(form, surface);
    }
    private static final class FieldBorder extends AbstractBorder {
        @Override public Insets getBorderInsets(Component c) { return new Insets(12, 15, 12, 15); }
        @Override public Insets getBorderInsets(Component c, Insets i) {
            i.top=12; i.left=15; i.bottom=12; i.right=15; return i;
        }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D gg = (Graphics2D) g.create();
            gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            gg.setColor(c.hasFocus() ? FOREST : LINE);
            gg.setStroke(new BasicStroke(c.hasFocus() ? 2f : 1f));
            gg.drawRoundRect(x+1,y+1,w-3,h-3,15,15);
            gg.dispose();
        }
    }
    private static final class SignInButton extends JButton {
        SignInButton() {
            super("Sign in");
            setFont(new Font("SansSerif", Font.BOLD, 16));
            setForeground(Color.WHITE);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(10, 15, 10, 15));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D gg = (Graphics2D) g.create();
            gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            gg.setColor(getModel().isPressed() ? new Color(13, 49, 37) :
                getModel().isRollover() ? new Color(30, 89, 65) : FOREST);
            gg.fillRoundRect(0,0,getWidth(),getHeight(),16,16);
            if (hasFocus()) {
                gg.setColor(new Color(187, 220, 184));
                gg.setStroke(new BasicStroke(2f));
                gg.drawRoundRect(4,4,getWidth()-9,getHeight()-9,10,10);
            }
            gg.dispose();
            super.paintComponent(g);
        }
    }
    private static final class PhotoPanel extends JPanel {
        private final BufferedImage photo;
        PhotoPanel() {
            BufferedImage loaded = null;
            try (InputStream input = LoginPanel.class.getResourceAsStream("/login-food.png")) {
                if (input != null) loaded = ImageIO.read(input);
            } catch (IOException ignored) { }
            photo = loaded;
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D gg = (Graphics2D) g.create();
            gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            int w=getWidth(), h=getHeight();
            if (w<=0 || h<=0) { gg.dispose(); return; }
            gg.clip(new RoundRectangle2D.Double(0,0,w,h,28,28));
            gg.setColor(FOREST);
            gg.fillRect(0,0,w,h);
            if (photo != null) {
                double scale=Math.max((double)w/photo.getWidth(), (double)h/photo.getHeight());
                int iw=(int)Math.ceil(photo.getWidth()*scale), ih=(int)Math.ceil(photo.getHeight()*scale);
                gg.drawImage(photo,(w-iw)/2,(h-ih)/2,iw,ih,null);
                gg.setPaint(new GradientPaint(0,0,new Color(6,26,18,196),0,Math.min(h/2,245),new Color(6,26,18,0)));
                gg.fillRect(0,0,w,Math.min(h/2,245));
            }
            gg.setColor(Color.WHITE);
            gg.setFont(new Font("SansSerif", Font.BOLD, 30));
            gg.drawString("Smart Food", 30, 53);
            gg.setFont(new Font("SansSerif", Font.PLAIN, 23));
            gg.drawString("Delivery", 30, 83);
            gg.dispose();
        }
    }
}