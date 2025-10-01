package application.services;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

import jakarta.mail.*;
import jakarta.mail.internet.*;

/**
 * AlertService: Sends SMS via Twilio, Email via Gmail, and logs alerts.
 */
public class AlertService {

    // Twilio credentials
    private static final String TWILIO_ACCOUNT_SID = "YOUR_TWILIO_ACCOUNT_SID";
    private static final String TWILIO_AUTH_TOKEN = "YOUR_TWILIO_AUTH_TOKEN";
    private static final String TWILIO_FROM_NUMBER = "+1XXXXXXXXXX"; // Your Twilio number

    // Gmail SMTP credentials
    private static final String GMAIL_FROM_EMAIL = "youremail@gmail.com";
    private static final String GMAIL_APP_PASSWORD = "your-app-password"; // App Password

    private static final String ALERT_DIR = "data";
    private static final String ALERT_LOG_FILE = ALERT_DIR + "/alerts.txt";
    private static final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static {
        // Initialize Twilio once
        Twilio.init(TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN);

        // Ensure data directory exists
        File folder = new File(ALERT_DIR);
        if (!folder.exists()) folder.mkdirs();
    }

    /**
     * Send SMS via Twilio
     */
    public static void sendSMS(String toNumber, String messageBody) {
        try {
            Message message = Message.creator(
                    new PhoneNumber(toNumber),
                    new PhoneNumber(TWILIO_FROM_NUMBER),
                    messageBody
            ).create();

            System.out.println("✅ SMS sent to " + toNumber + " | SID: " + message.getSid());
        } catch (Exception e) {
            System.err.println("❌ Failed to send SMS: " + e.getMessage());
        }
    }

    /**
     * Send email via Gmail SMTP
     */
    public static void sendEmail(String toEmail, String subject, String body) {
        Properties props = new Properties();
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(props,
            new Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(GMAIL_FROM_EMAIL, GMAIL_APP_PASSWORD);
                }
            });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(GMAIL_FROM_EMAIL));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject);
            message.setText(body);

            Transport.send(message);
            System.out.println("✅ Email sent to " + toEmail);
        } catch (AuthenticationFailedException e) {
            System.err.println("❌ Email authentication failed: check Gmail/App Password");
        } catch (MessagingException e) {
            e.printStackTrace();
        }
    }

    /**
     * Log alert into file
     */
    public static void logAlert(String sensor, double value, String recommendation) {
        String timestamp = dtf.format(LocalDateTime.now());
        String logEntry = String.format("%s | Sensor: %s | Value: %.2f | Recommendation: %s%n",
                                        timestamp, sensor, value, recommendation);

        try (FileWriter writer = new FileWriter(ALERT_LOG_FILE, true)) {
            writer.write(logEntry);
            System.out.println("📝 Alert logged: " + logEntry.trim());
        } catch (IOException e) {
            System.err.println("❌ Failed to log alert: " + e.getMessage());
        }
    }

    /**
     * Send alert: SMS + Email + log
     */
    public static void sendAlert(String sensor, double value, String recommendation,
                                 String phoneNumber, String email) {
        String message = String.format("%s reading alert: %.2f. Action: %s",
                                       sensor, value, recommendation);

        sendSMS(phoneNumber, message);
        sendEmail(email, sensor + " Alert!", message);
        logAlert(sensor, value, recommendation);
    }

    /**
     * Optional test
     */
    public static void main(String[] args) {
        sendAlert("Temperature", 28.5, "Maintain 22–25°C",
                  "+123456789", "recipient@example.com");
    }
}
