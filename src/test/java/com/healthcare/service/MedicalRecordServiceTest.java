package com.healthcare.service;

import com.healthcare.dto.request.MedicalRecordRequest;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.MedicalRecord;
import com.healthcare.entity.Patient;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.exception.MedicalRecordException;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.mapper.MedicalRecordMapperImpl;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.MedicalRecordRepository;
import com.healthcare.support.SecurityTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MedicalRecordServiceTest {

    @Mock private MedicalRecordRepository medicalRecordRepository;
    @Mock private AppointmentRepository appointmentRepository;

    private MedicalRecordService service;

    @BeforeEach
    void setUp() {
        service = new MedicalRecordService(medicalRecordRepository, appointmentRepository, new MedicalRecordMapperImpl());
        SecurityTestUtils.setAdmin();
    }

    @AfterEach
    void tearDown() {
        SecurityTestUtils.clear();
    }

    private Appointment completedAppointment() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        doctor.setName("Dr. A");
        Patient patient = new Patient();
        patient.setId(2L);
        patient.setName("John");
        Appointment appointment = new Appointment();
        appointment.setId(3L);
        appointment.setDoctor(doctor);
        appointment.setPatient(patient);
        appointment.setStatus(AppointmentStatus.COMPLETED);
        return appointment;
    }

    @Test
    void create_succeedsForCompletedAppointment() {
        Appointment appointment = completedAppointment();
        when(appointmentRepository.findWithDetailsById(3L)).thenReturn(Optional.of(appointment));
        when(medicalRecordRepository.existsByAppointmentId(3L)).thenReturn(false);
        when(medicalRecordRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = service.create(new MedicalRecordRequest(3L, "Flu", "Rest", "Hydrate"));

        assertThat(response.diagnosis()).isEqualTo("Flu");
        assertThat(response.doctorId()).isEqualTo(1L);
        assertThat(response.patientId()).isEqualTo(2L);
    }

    @Test
    void create_throwsWhenAppointmentNotCompleted() {
        Appointment appointment = completedAppointment();
        appointment.setStatus(AppointmentStatus.BOOKED);
        when(appointmentRepository.findWithDetailsById(3L)).thenReturn(Optional.of(appointment));
        assertThatThrownBy(() -> service.create(new MedicalRecordRequest(3L, "x", null, null)))
                .isInstanceOf(MedicalRecordException.class)
                .hasMessageContaining("COMPLETED");
    }

    @Test
    void create_throwsWhenRecordAlreadyExists() {
        Appointment appointment = completedAppointment();
        when(appointmentRepository.findWithDetailsById(3L)).thenReturn(Optional.of(appointment));
        when(medicalRecordRepository.existsByAppointmentId(3L)).thenReturn(true);
        assertThatThrownBy(() -> service.create(new MedicalRecordRequest(3L, "x", null, null)))
                .isInstanceOf(MedicalRecordException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void create_throwsWhenAppointmentMissing() {
        when(appointmentRepository.findWithDetailsById(3L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new MedicalRecordRequest(3L, "x", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getById_returnsRecordForAdmin() {
        MedicalRecord record = MedicalRecord.builder()
                .doctor(completedAppointment().getDoctor())
                .patient(completedAppointment().getPatient())
                .appointment(completedAppointment())
                .diagnosis("Flu")
                .build();
        record.setId(8L);
        when(medicalRecordRepository.findById(8L)).thenReturn(Optional.of(record));
        assertThat(service.getById(8L).diagnosis()).isEqualTo("Flu");
    }
}
