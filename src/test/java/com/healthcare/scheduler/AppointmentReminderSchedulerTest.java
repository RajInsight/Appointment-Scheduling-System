package com.healthcare.scheduler;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentReminderSchedulerTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private NotificationService notificationService;

    private Appointment at(LocalDateTime when) {
        Appointment appointment = new Appointment();
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointment.setAppointmentDate(when.toLocalDate());
        appointment.setAppointmentTime(when.toLocalTime());
        return appointment;
    }

    @Test
    void remindsOnlyAppointmentsWithinNext24Hours() {
        Appointment inWindow = at(LocalDateTime.now().plusHours(2));
        Appointment past = at(LocalDateTime.now().minusHours(2));
        Appointment beyondWindow = at(LocalDateTime.now().plusHours(48));
        when(appointmentRepository.findRemindable(any(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(inWindow, past, beyondWindow));

        new AppointmentReminderScheduler(appointmentRepository, notificationService).sendUpcomingReminders();

        verify(notificationService, times(1)).sendAppointmentReminder(inWindow);
        verify(notificationService, times(1)).sendAppointmentReminder(any());
    }
}
