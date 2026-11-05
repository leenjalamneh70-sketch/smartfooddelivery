
package smart_food_delivery;

import org.junit.jupiter.api.Test;

import smart_food_delivery.service.EmailNotificationService;

public class EmailNotificationIT {

    @Test
    void sendRealEmail() {

        String customerEmail = System.getenv("GMAIL_ADDRESS");

        EmailNotificationService emailService =
                new EmailNotificationService();

        emailService.sendEmail(
                customerEmail,
                "Smart Food Delivery - Test",
                "Hello!\n\n"
                + "This is a real test email from "
                + "Smart Food Delivery."
        );
    }
}
