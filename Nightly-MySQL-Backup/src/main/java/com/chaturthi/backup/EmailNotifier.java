package com.chaturthi.backup;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.Properties;

public final class EmailNotifier {
    private EmailNotifier() {}
    public static void send(AppConfig c, String subject, String body) throws MessagingException {
        String password = System.getenv("MAIL_PASSWORD");
        if (password == null || password.isBlank()) {
            throw new MessagingException("MAIL_PASSWORD environment variable is not set; email not sent.");
        }
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", c.smtpHost());
        props.put("mail.smtp.port", String.valueOf(c.smtpPort()));
        Session session = Session.getInstance(props, new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(c.mailUsername(), password);
            }
        });
        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(c.mailFrom()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(c.mailTo()));
        message.setSubject(subject);
        message.setText(body);
        Transport.send(message);
    }
}
