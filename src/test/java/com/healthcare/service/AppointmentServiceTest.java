package com.healthcare.service;

import com.healthcare.config.BookingProperties;
import com.healthcare.dto.request.BookAppointmentRequest;
import com.healthcare.dto.request.RescheduleRequest;
import com.healthcare.dto.response.AppointmentResponse;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Patient;
import com.healthcare.entity.TimeSlot;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.exception.InvalidAppointmentException;
import com.healthcare.exception.PatientNotFoundException;
import com.healthcare.exception.SlotNotAvailableException;
import com.healthcare.mapper.AppointmentMapper;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.DoctorLeaveRepository;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.TimeSlotRepository;
import com.healthcare.support.SecurityTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AppointmentServiceTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private TimeSlotRepository timeSlotRepository;
    @Mock private DoctorLeaveRepository doctorLeaveRepository;
    @Mock private AppointmentMapper appointmentMapper;
    @Mock private NotificationService notificationService;

    private AppointmentService service;

    private final BookingProperties bookingProperties = new BookingProperties();
    private final LocalDate futureDate = LocalDate.now().plusDays(3);

    @BeforeEach
    void setUp() {
        service = new AppointmentService(appointmentRepository, doctorRepository, patientRepository,
                timeSlotRepository, doctorLeaveRepository, appointmentMapper, notificationService, bookingProperties);
        SecurityTestUtils.setAdmin();
        when(appointmentMapper.toResponse(any())).thenReturn(
                new AppointmentResponse(99L, 1L, "Doc", 2L, "Pat", 3L, futureDate, LocalTime.of(10, 0),
                        AppointmentStatus.BOOKED, null, null, null, null, null, null));
        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        SecurityTestUtils.clear();
    }

    private Doctor doctor(boolean active) {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        doctor.setName("Dr. House");
        doctor.setActive(active);
        doctor.setConsultationFee(new BigDecimal("100.00"));
        doctor.setAvailableDays(EnumSet.allOf(DayOfWeek.class));
        return doctor;
    }

    private Patient patient() {
        Patient patient = new Patient();
        patient.setId(2L);
        patient.setName("John");
        patient.setEmail("john@example.com");
        return patient;
    }

    private TimeSlot slot(Doctor doctor, int booked, int max) {
        TimeSlot slot = new TimeSlot();
        slot.setId(3L);
        slot.setDoctor(doctor);
        slot.setSlotDate(futureDate);
        slot.setStartTime(LocalTime.of(10, 0));
        slot.setEndTime(LocalTime.of(10, 30));
        slot.setBookedCount(booked);
        slot.setMaxBookings(max);
        return slot;
    }

    private void stubHappyPath(Doctor doctor, Patient patient, TimeSlot slot) {
        when(patientRepository.findById(2L)).thenReturn(Optional.of(patient));
        when(doctorRepository.findWithAvailableDaysById(1L)).thenReturn(Optional.of(doctor));
        when(timeSlotRepository.findWithDoctorById(3L)).thenReturn(Optional.of(slot));
        when(appointmentRepository.existsActiveForPatientDoctorDate(anyLong(), anyLong(), any(), any()))
                .thenReturn(false);
        when(appointmentRepository
                .findFirstByPatientIdAndDoctorIdAndStatusOrderByAppointmentDateDescAppointmentTimeDesc(
                        anyLong(), anyLong(), eq(AppointmentStatus.COMPLETED)))
                .thenReturn(Optional.empty());
    }

    @Test
    void book_succeeds_withoutDiscount_andIncrementsSlot() {
        Doctor doctor = doctor(true);
        TimeSlot slot = slot(doctor, 0, 1);
        stubHappyPath(doctor, patient(), slot);

        service.book(new BookAppointmentRequest(1L, 2L, 3L, "cough"));

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        Appointment saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
        assertThat(saved.getConsultationFee()).isEqualByComparingTo("100.00");
        assertThat(saved.getDiscount()).isEqualByComparingTo("0");
        assertThat(saved.getFinalFee()).isEqualByComparingTo("100.00");
        assertThat(slot.getBookedCount()).isEqualTo(1);
        verify(timeSlotRepository).save(slot);
        verify(notificationService).sendAppointmentBooked(saved);
    }

    @Test
    void book_appliesFollowUpDiscount_whenWithinWindow() {
        Doctor doctor = doctor(true);
        TimeSlot slot = slot(doctor, 0, 1);
        stubHappyPath(doctor, patient(), slot);
        Appointment last = new Appointment();
        last.setAppointmentDate(futureDate.minusDays(2)); // within 7-day follow-up window
        when(appointmentRepository
                .findFirstByPatientIdAndDoctorIdAndStatusOrderByAppointmentDateDescAppointmentTimeDesc(
                        anyLong(), anyLong(), eq(AppointmentStatus.COMPLETED)))
                .thenReturn(Optional.of(last));

        service.book(new BookAppointmentRequest(1L, 2L, 3L, null));

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        assertThat(captor.getValue().getDiscount()).isEqualByComparingTo("20.00");
        assertThat(captor.getValue().getFinalFee()).isEqualByComparingTo("80.00");
    }

    @Test
    void book_throwsWhenPatientMissing() {
        when(patientRepository.findById(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(PatientNotFoundException.class);
    }

    @Test
    void book_throwsWhenDoctorMissing() {
        when(patientRepository.findById(2L)).thenReturn(Optional.of(patient()));
        when(doctorRepository.findWithAvailableDaysById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(DoctorNotFoundException.class);
    }

    @Test
    void book_throwsWhenDoctorInactive() {
        Doctor doctor = doctor(false);
        stubHappyPath(doctor, patient(), slot(doctor, 0, 1));
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("not currently accepting");
    }

    @Test
    void book_throwsWhenSlotBelongsToAnotherDoctor() {
        Doctor doctor = doctor(true);
        Doctor other = doctor(true);
        other.setId(999L);
        TimeSlot slot = slot(other, 0, 1);
        when(patientRepository.findById(2L)).thenReturn(Optional.of(patient()));
        when(doctorRepository.findWithAvailableDaysById(1L)).thenReturn(Optional.of(doctor));
        when(timeSlotRepository.findWithDoctorById(3L)).thenReturn(Optional.of(slot));
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void book_throwsWhenSlotFull() {
        Doctor doctor = doctor(true);
        stubHappyPath(doctor, patient(), slot(doctor, 1, 1));
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(SlotNotAvailableException.class);
    }

    @Test
    void book_throwsWhenDuplicateActiveBooking() {
        Doctor doctor = doctor(true);
        stubHappyPath(doctor, patient(), slot(doctor, 0, 1));
        when(appointmentRepository.existsActiveForPatientDoctorDate(anyLong(), anyLong(), any(), any()))
                .thenReturn(true);
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("already has an active");
    }

    @Test
    void book_throwsWhenDoctorNotAvailableOnDay() {
        Doctor doctor = doctor(true);
        doctor.setAvailableDays(EnumSet.complementOf(EnumSet.of(futureDate.getDayOfWeek())));
        stubHappyPath(doctor, patient(), slot(doctor, 0, 1));
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void book_throwsWhenDoctorOnLeave() {
        Doctor doctor = doctor(true);
        stubHappyPath(doctor, patient(), slot(doctor, 0, 1));
        when(doctorLeaveRepository.existsByDoctorIdAndLeaveDate(1L, futureDate)).thenReturn(true);
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("on leave");
    }

    @Test
    void book_throwsWhenBeyondAdvanceWindow() {
        Doctor doctor = doctor(true);
        TimeSlot slot = slot(doctor, 0, 1);
        slot.setSlotDate(LocalDate.now().plusDays(60));
        stubHappyPath(doctor, patient(), slot);
        assertThatThrownBy(() -> service.book(new BookAppointmentRequest(1L, 2L, 3L, null)))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("days in advance");
    }

    @Test
    void cancel_succeeds_andReleasesSlot() {
        Doctor doctor = doctor(true);
        TimeSlot slot = slot(doctor, 1, 1);
        Appointment appointment = bookedAppointment(doctor, slot, futureDate, LocalTime.of(10, 0));
        when(appointmentRepository.findWithDetailsById(5L)).thenReturn(Optional.of(appointment));

        service.cancel(5L);

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(slot.getBookedCount()).isEqualTo(0);
        verify(notificationService).sendAppointmentCancelled(appointment);
    }

    @Test
    void cancel_throwsWithinCutoffWindow() {
        Doctor doctor = doctor(true);
        TimeSlot slot = slot(doctor, 1, 1);
        // Appointment 1 hour from now -> within the 4h cancellation cutoff.
        LocalDate today = LocalDate.now();
        Appointment appointment = bookedAppointment(doctor, slot, today, LocalTime.now().plusHours(1));
        when(appointmentRepository.findWithDetailsById(5L)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.cancel(5L))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("Cannot cancel");
    }

    @Test
    void cancel_throwsWhenNotActive() {
        Doctor doctor = doctor(true);
        Appointment appointment = bookedAppointment(doctor, slot(doctor, 1, 1), futureDate, LocalTime.of(10, 0));
        appointment.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findWithDetailsById(5L)).thenReturn(Optional.of(appointment));
        assertThatThrownBy(() -> service.cancel(5L)).isInstanceOf(InvalidAppointmentException.class);
        verify(notificationService, never()).sendAppointmentCancelled(any());
    }

    @Test
    void reschedule_movesBookingToNewSlot() {
        Doctor doctor = doctor(true);
        TimeSlot oldSlot = slot(doctor, 1, 1);
        Appointment appointment = bookedAppointment(doctor, oldSlot, futureDate, LocalTime.of(10, 0));
        TimeSlot newSlot = slot(doctor, 0, 1);
        newSlot.setId(7L);
        newSlot.setStartTime(LocalTime.of(11, 0));
        when(appointmentRepository.findWithDetailsById(5L)).thenReturn(Optional.of(appointment));
        when(timeSlotRepository.findWithDoctorById(7L)).thenReturn(Optional.of(newSlot));
        when(appointmentRepository
                .findFirstByPatientIdAndDoctorIdAndStatusOrderByAppointmentDateDescAppointmentTimeDesc(
                        anyLong(), anyLong(), eq(AppointmentStatus.COMPLETED)))
                .thenReturn(Optional.empty());

        service.reschedule(5L, new RescheduleRequest(7L));

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.RESCHEDULED);
        assertThat(appointment.getSlot()).isEqualTo(newSlot);
        assertThat(appointment.getAppointmentTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(oldSlot.getBookedCount()).isEqualTo(0);
        assertThat(newSlot.getBookedCount()).isEqualTo(1);
    }

    @Test
    void complete_setsCompletedStatus() {
        Doctor doctor = doctor(true);
        Appointment appointment = bookedAppointment(doctor, slot(doctor, 1, 1), futureDate, LocalTime.of(10, 0));
        when(appointmentRepository.findWithDetailsById(5L)).thenReturn(Optional.of(appointment));
        service.complete(5L);
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
    }

    @Test
    void markNoShow_setsNoShowStatus() {
        Doctor doctor = doctor(true);
        Appointment appointment = bookedAppointment(doctor, slot(doctor, 1, 1), futureDate, LocalTime.of(10, 0));
        when(appointmentRepository.findWithDetailsById(5L)).thenReturn(Optional.of(appointment));
        service.markNoShow(5L);
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.NO_SHOW);
    }

    @Test
    void getForPatient_delegatesToRepository() {
        when(appointmentRepository.findByPatientId(eq(2L), any()))
                .thenReturn(org.springframework.data.domain.Page.empty());
        var result = service.getForPatient(2L, org.springframework.data.domain.PageRequest.of(0, 20));
        assertThat(result.totalElements()).isZero();
    }

    private Appointment bookedAppointment(Doctor doctor, TimeSlot slot, LocalDate date, LocalTime time) {
        Appointment appointment = new Appointment();
        appointment.setId(5L);
        appointment.setDoctor(doctor);
        appointment.setPatient(patient());
        appointment.setSlot(slot);
        appointment.setAppointmentDate(date);
        appointment.setAppointmentTime(time);
        appointment.setStatus(AppointmentStatus.BOOKED);
        return appointment;
    }
}
