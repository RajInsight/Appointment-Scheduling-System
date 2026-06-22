package com.healthcare.service;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Patient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private JavaMailSender mailSender;

    private Appointment appointment(String email) {
        Doctor doctor = new Doctor();
        doctor.setName("Dr. A");
        Patient patient = new Patient();
        patient.setEmail(email);
        Appointment appointment = new Appointment();
        appointment.setId(1L);
        appointment.setDoctor(doctor);
        appointment.setPatient(patient);
        appointment.setAppointmentDate(LocalDate.now());
        appointment.setAppointmentTime(LocalTime.of(10, 0));
        appointment.setFinalFee(new BigDecimal("100.00"));
        return appointment;
    }

    @Test
    void sendsEmailWhenPatientHasEmail() {
        NotificationService service = new NotificationService(mailSender, "no-reply@health.local");
        service.sendAppointmentBooked(appointment("john@example.com"));
        verify(mailSender, times(1)).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
    }

    @Test
    void skipsEmailWhenNoAddress() {
        NotificationService service = new NotificationService(mailSender, "no-reply@health.local");
        service.sendAppointmentReminder(appointment(null));
        verify(mailSender, never()).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
    }

    @Test
    void swallowsMailExceptions() {
        NotificationService service = new NotificationService(mailSender, "no-reply@health.local");
        doThrow(new MailSendException("smtp down")).when(mailSender)
                .send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
        assertThatCode(() -> service.sendAppointmentCancelled(appointment("john@example.com")))
                .doesNotThrowAnyException();
    }
}
