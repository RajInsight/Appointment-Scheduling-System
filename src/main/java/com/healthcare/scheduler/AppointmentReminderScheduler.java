package com.healthcare.scheduler;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Emails reminders for active appointments occurring within the next 24 hours.
 * Runs every 30 minutes.
 */
@Component
public class AppointmentReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(AppointmentReminderScheduler.class);
    private static final List<AppointmentStatus> ACTIVE_STATUSES =
            List.of(AppointmentStatus.BOOKED, AppointmentStatus.RESCHEDULED);

    private final AppointmentRepository appointmentRepository;
    private final NotificationService notificationService;

    public AppointmentReminderScheduler(AppointmentRepository appointmentRepository,
                                        NotificationService notificationService) {
        this.appointmentRepository = appointmentRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "0 */30 * * * *")
    @Transactional(readOnly = true)
    public void sendUpcomingReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowEnd = now.plusHours(24);

        // Candidate dates span today and tomorrow; the exact 24h window is refined below.
        List<Appointment> candidates = appointmentRepository.findRemindable(
                ACTIVE_STATUSES, now.toLocalDate(), windowEnd.toLocalDate());

        int sent = 0;
        for (Appointment appointment : candidates) {
            LocalDateTime startsAt = appointment.startsAt();
            if (!startsAt.isBefore(now) && !startsAt.isAfter(windowEnd)) {
                notificationService.sendAppointmentReminder(appointment);
                sent++;
            }
        }
        if (sent > 0) {
            log.info("Sent {} appointment reminder(s) for the next 24 hours", sent);
        }
    }
}
