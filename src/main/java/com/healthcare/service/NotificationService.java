package com.healthcare.service;

import com.healthcare.entity.Appointment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Sends transactional emails. Failures are swallowed (logged) so that a mail
 * outage never rolls back or blocks a successful booking.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public NotificationService(JavaMailSender mailSender,
                               @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendAppointmentBooked(Appointment appointment) {
        send(appointment, "Appointment Confirmed",
                "Your appointment with Dr. %s on %s at %s is confirmed. Final fee: %s.");
    }

    public void sendAppointmentCancelled(Appointment appointment) {
        send(appointment, "Appointment Cancelled",
                "Your appointment with Dr. %s on %s at %s has been cancelled.");
    }

    public void sendAppointmentReminder(Appointment appointment) {
        send(appointment, "Appointment Reminder",
                "Reminder: you have an appointment with Dr. %s on %s at %s.");
    }

    private void send(Appointment appointment, String subject, String template) {
        String to = appointment.getPatient().getEmail();
        if (!StringUtils.hasText(to)) {
            log.debug("Skipping '{}' email for appointment {}: patient has no email", subject, appointment.getId());
            return;
        }
        String body = template.formatted(
                appointment.getDoctor().getName(),
                appointment.getAppointmentDate(),
                appointment.getAppointmentTime(),
                appointment.getFinalFee());
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Sent '{}' email to {} for appointment {}", subject, to, appointment.getId());
        } catch (MailException ex) {
            log.warn("Failed to send '{}' email for appointment {}: {}", subject, appointment.getId(), ex.getMessage());
        }
    }
}
