package com.healthcare.repository;

import com.healthcare.AbstractPostgresTest;
import com.healthcare.config.AuditConfig;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Patient;
import com.healthcare.entity.enums.AppointmentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AuditConfig.class)
class AppointmentRepositoryTest extends AbstractPostgresTest {

    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private TestEntityManager entityManager;

    private Doctor doctor;
    private Patient patient;

    @BeforeEach
    void seed() {
        doctor = entityManager.persist(Doctor.builder()
                .name("Dr. House").specialization("Diagnostics").active(true)
                .consultationFee(new BigDecimal("100.00")).build());
        patient = entityManager.persist(Patient.builder().name("John").build());
    }

    private Appointment appointment(LocalDate date, AppointmentStatus status, BigDecimal finalFee) {
        return Appointment.builder()
                .doctor(doctor).patient(patient)
                .appointmentDate(date).appointmentTime(LocalTime.of(10, 0))
                .status(status).consultationFee(new BigDecimal("100.00"))
                .discount(BigDecimal.ZERO).finalFee(finalFee)
                .build();
    }

    @Test
    void existsActiveForPatientDoctorDate_detectsActiveBooking() {
        LocalDate date = LocalDate.now().plusDays(2);
        appointmentRepository.save(appointment(date, AppointmentStatus.BOOKED, new BigDecimal("100.00")));
        entityManager.flush();

        boolean exists = appointmentRepository.existsActiveForPatientDoctorDate(
                patient.getId(), doctor.getId(), date,
                List.of(AppointmentStatus.BOOKED, AppointmentStatus.RESCHEDULED));
        assertThat(exists).isTrue();
    }

    @Test
    void countsAndRevenueByStatus() {
        appointmentRepository.save(appointment(LocalDate.now().plusDays(1), AppointmentStatus.COMPLETED, new BigDecimal("80.00")));
        appointmentRepository.save(appointment(LocalDate.now().plusDays(2), AppointmentStatus.COMPLETED, new BigDecimal("100.00")));
        appointmentRepository.save(appointment(LocalDate.now().plusDays(3), AppointmentStatus.CANCELLED, new BigDecimal("0.00")));
        entityManager.flush();

        assertThat(appointmentRepository.countByDoctorId(doctor.getId())).isEqualTo(3);
        assertThat(appointmentRepository.countByDoctorIdAndStatus(doctor.getId(), AppointmentStatus.COMPLETED)).isEqualTo(2);
        assertThat(appointmentRepository.sumFinalFeeByDoctorAndStatus(doctor.getId(), AppointmentStatus.COMPLETED))
                .isEqualByComparingTo("180.00");
    }

    @Test
    void findsLastCompletedAppointment() {
        appointmentRepository.save(appointment(LocalDate.now().minusDays(10), AppointmentStatus.COMPLETED, new BigDecimal("100.00")));
        appointmentRepository.save(appointment(LocalDate.now().minusDays(2), AppointmentStatus.COMPLETED, new BigDecimal("100.00")));
        entityManager.flush();

        var last = appointmentRepository
                .findFirstByPatientIdAndDoctorIdAndStatusOrderByAppointmentDateDescAppointmentTimeDesc(
                        patient.getId(), doctor.getId(), AppointmentStatus.COMPLETED);
        assertThat(last).isPresent();
        assertThat(last.get().getAppointmentDate()).isEqualTo(LocalDate.now().minusDays(2));
    }
}
