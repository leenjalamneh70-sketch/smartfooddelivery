
package smart_food_delivery.domain;

/**
 * Represents a user in the Smart Food Delivery
 * Management System.
 *
 * Stores username, password, role, and email.
 */
public class User {

    private String password;
    private String username;
    private String role;
    private String email;

    /**
     * Original constructor kept for compatibility
     * with existing login tests.
     */
    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.email = null;
    }

    /**
     * Creates a user with a saved email address.
     */
    public User(String username, String password,
                String role, String email) {

        this(username, password, role);

        if (email == null || email.isBlank()
                || !email.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException(
                "Invalid user email address");
        }

        this.email = email.trim();
    }

    public String getPassword() {
        return password;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public String getEmail() {
        return email;
    }
}

