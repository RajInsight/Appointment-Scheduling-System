package com.healthcare.service;

import com.healthcare.config.BookingProperties;
import com.healthcare.constants.AppConstants;
import com.healthcare.dto.request.BookAppointmentRequest;
import com.healthcare.dto.request.RescheduleRequest;
import com.healthcare.dto.response.AppointmentResponse;
import com.healthcare.dto.response.PageResponse;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Patient;
import com.healthcare.entity.TimeSlot;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.exception.ForbiddenException;
import com.healthcare.exception.InvalidAppointmentException;
import com.healthcare.exception.PatientNotFoundException;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.exception.SlotNotAvailableException;
import com.healthcare.mapper.AppointmentMapper;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.DoctorLeaveRepository;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.TimeSlotRepository;
import com.healthcare.security.SecurityUtils;
import com.healthcare.security.UserPrincipal;
import com.healthcare.specification.AppointmentSpecification;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AppointmentService {

    private static final List<AppointmentStatus> ACTIVE_STATUSES =
            List.of(AppointmentStatus.BOOKED, AppointmentStatus.RESCHEDULED);

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final DoctorLeaveRepository doctorLeaveRepository;
    private final AppointmentMapper appointmentMapper;
    private final NotificationService notificationService;
    private final BookingProperties bookingProperties;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              DoctorRepository doctorRepository,
                              PatientRepository patientRepository,
                              TimeSlotRepository timeSlotRepository,
                              DoctorLeaveRepository doctorLeaveRepository,
                              AppointmentMapper appointmentMapper,
                              NotificationService notificationService,
                              BookingProperties bookingProperties) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.doctorLeaveRepository = doctorLeaveRepository;
        this.appointmentMapper = appointmentMapper;
        this.notificationService = notificationService;
        this.bookingProperties = bookingProperties;
    }

    // ----------------------------------------------------------------- booking

    @Transactional
    @CacheEvict(value = AppConstants.CACHE_DOCTOR_AVAILABILITY, allEntries = true)
    public AppointmentResponse book(BookAppointmentRequest request) {
        SecurityUtils.requirePatientAccess(request.patientId());

        Patient patient = patientRepository.findById(request.patientId())
                .orElseThrow(() -> new PatientNotFoundException(request.patientId()));
        Doctor doctor = doctorRepository.findWithAvailableDaysById(request.doctorId())
                .orElseThrow(() -> new DoctorNotFoundException(request.doctorId()));
        if (!doctor.isActive()) {
            throw new InvalidAppointmentException("Doctor is not currently accepting appointments");
        }

        TimeSlot slot = timeSlotRepository.findWithDoctorById(request.slotId())
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", request.slotId()));
        if (!slot.getDoctor().getId().equals(doctor.getId())) {
            throw new InvalidAppointmentException("Slot does not belong to the requested doctor");
        }

        validateBookable(doctor, slot.getSlotDate(), slot.getStartTime());
        if (!slot.hasCapacity()) {
            throw new SlotNotAvailableException("Selected slot is fully booked");
        }
        if (appointmentRepository.existsActiveForPatientDoctorDate(
                patient.getId(), doctor.getId(), slot.getSlotDate(), ACTIVE_STATUSES)) {
            throw new InvalidAppointmentException(
                    "Patient already has an active appointment with this doctor on " + slot.getSlotDate());
        }

        Appointment appointment = Appointment.builder()
                .doctor(doctor)
                .patient(patient)
                .slot(slot)
                .appointmentDate(slot.getSlotDate())
                .appointmentTime(slot.getStartTime())
                .status(AppointmentStatus.BOOKED)
                .symptoms(request.symptoms())
                .build();
        applyFees(appointment, doctor, patient, slot.getSlotDate());

        appointment = appointmentRepository.save(appointment);
        slot.setBookedCount(slot.getBookedCount() + 1);
        timeSlotRepository.save(slot);

        notificationService.sendAppointmentBooked(appointment);
        return appointmentMapper.toResponse(appointment);
    }

    // ---------------------------------------------------------- state changes

    @Transactional
    @CacheEvict(value = AppConstants.CACHE_DOCTOR_AVAILABILITY, allEntries = true)
    public AppointmentResponse cancel(Long appointmentId) {
        Appointment appointment = loadWithDetails(appointmentId);
        SecurityUtils.requirePatientAccess(appointment.getPatient().getId());
        ensureActive(appointment);

        LocalDateTime cutoff = appointment.startsAt().minusHours(bookingProperties.getCancellationCutoffHours());
        if (LocalDateTime.now().isAfter(cutoff)) {
            throw new InvalidAppointmentException(
                    "Cannot cancel within " + bookingProperties.getCancellationCutoffHours() + " hours of the appointment");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        releaseSlot(appointment);
        notificationService.sendAppointmentCancelled(appointment);
        return appointmentMapper.toResponse(appointment);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = AppConstants.CACHE_DOCTOR_AVAILABILITY, allEntries = true),
            @CacheEvict(value = AppConstants.CACHE_DOCTOR_STATS, allEntries = true)
    })
    public AppointmentResponse reschedule(Long appointmentId, RescheduleRequest request) {
        Appointment appointment = loadWithDetails(appointmentId);
        SecurityUtils.requirePatientAccess(appointment.getPatient().getId());
        ensureActive(appointment);

        TimeSlot newSlot = timeSlotRepository.findWithDoctorById(request.newSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", request.newSlotId()));
        if (!newSlot.getDoctor().getId().equals(appointment.getDoctor().getId())) {
            throw new InvalidAppointmentException("Cannot reschedule to a different doctor's slot");
        }
        validateBookable(appointment.getDoctor(), newSlot.getSlotDate(), newSlot.getStartTime());
        if (!newSlot.hasCapacity()) {
            throw new SlotNotAvailableException("Selected slot is fully booked");
        }

        releaseSlot(appointment);
        newSlot.setBookedCount(newSlot.getBookedCount() + 1);
        timeSlotRepository.save(newSlot);

        appointment.setSlot(newSlot);
        appointment.setAppointmentDate(newSlot.getSlotDate());
        appointment.setAppointmentTime(newSlot.getStartTime());
        appointment.setStatus(AppointmentStatus.RESCHEDULED);
        applyFees(appointment, appointment.getDoctor(), appointment.getPatient(), newSlot.getSlotDate());

        notificationService.sendAppointmentBooked(appointment);
        return appointmentMapper.toResponse(appointment);
    }

    @Transactional
    @CacheEvict(value = AppConstants.CACHE_DOCTOR_STATS, allEntries = true)
    public AppointmentResponse complete(Long appointmentId) {
        Appointment appointment = loadWithDetails(appointmentId);
        SecurityUtils.requireDoctorAccess(appointment.getDoctor().getId());
        ensureActive(appointment);
        appointment.setStatus(AppointmentStatus.COMPLETED);
        return appointmentMapper.toResponse(appointment);
    }

    @Transactional
    @CacheEvict(value = AppConstants.CACHE_DOCTOR_STATS, allEntries = true)
    public AppointmentResponse markNoShow(Long appointmentId) {
        Appointment appointment = loadWithDetails(appointmentId);
        SecurityUtils.requireDoctorAccess(appointment.getDoctor().getId());
        ensureActive(appointment);
        appointment.setStatus(AppointmentStatus.NO_SHOW);
        return appointmentMapper.toResponse(appointment);
    }

    // ------------------------------------------------------------------ reads

    @Transactional(readOnly = true)
    public AppointmentResponse getById(Long appointmentId) {
        Appointment appointment = loadWithDetails(appointmentId);
        requireParticipantAccess(appointment);
        return appointmentMapper.toResponse(appointment);
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> getForPatient(Long patientId, Pageable pageable) {
        SecurityUtils.requirePatientAccess(patientId);
        return PageResponse.from(appointmentRepository.findByPatientId(patientId, pageable)
                .map(appointmentMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> getUpcomingForPatient(Long patientId, Pageable pageable) {
        SecurityUtils.requirePatientAccess(patientId);
        return PageResponse.from(appointmentRepository
                .findByPatientIdAndStatusInAndAppointmentDateGreaterThanEqual(
                        patientId, ACTIVE_STATUSES, LocalDate.now(), pageable)
                .map(appointmentMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> getForDoctor(Long doctorId, Pageable pageable) {
        SecurityUtils.requireDoctorAccess(doctorId);
        return PageResponse.from(appointmentRepository.findByDoctorId(doctorId, pageable)
                .map(appointmentMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> search(Long doctorId, Long patientId, AppointmentStatus status,
                                                    LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        Scope scope = resolveScope(doctorId, patientId);
        return PageResponse.from(appointmentRepository
                .findAll(AppointmentSpecification.build(
                        scope.doctorId(), scope.patientId(), status, fromDate, toDate), pageable)
                .map(appointmentMapper::toResponse));
    }

    // --------------------------------------------------------------- helpers

    private void validateBookable(Doctor doctor, LocalDate date, java.time.LocalTime time) {
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            throw new InvalidAppointmentException("Cannot book an appointment in the past");
        }
        if (date.isEqual(today) && !time.isAfter(java.time.LocalTime.now())) {
            throw new InvalidAppointmentException("Cannot book a slot whose start time has already passed");
        }
        if (date.isAfter(today.plusDays(bookingProperties.getMaxAdvanceDays()))) {
            throw new InvalidAppointmentException(
                    "Appointments can only be booked up to " + bookingProperties.getMaxAdvanceDays() + " days in advance");
        }
        if (!doctor.getAvailableDays().isEmpty() && !doctor.getAvailableDays().contains(date.getDayOfWeek())) {
            throw new InvalidAppointmentException("Doctor is not available on " + date.getDayOfWeek());
        }
        if (doctorLeaveRepository.existsByDoctorIdAndLeaveDate(doctor.getId(), date)) {
            throw new InvalidAppointmentException("Doctor is on leave on " + date);
        }
    }

    private void applyFees(Appointment appointment, Doctor doctor, Patient patient, LocalDate date) {
        BigDecimal fee = doctor.getConsultationFee() == null ? BigDecimal.ZERO : doctor.getConsultationFee();
        BigDecimal discount = BigDecimal.ZERO;

        Optional<Appointment> lastCompleted = appointmentRepository
                .findFirstByPatientIdAndDoctorIdAndStatusOrderByAppointmentDateDescAppointmentTimeDesc(
                        patient.getId(), doctor.getId(), AppointmentStatus.COMPLETED);
        if (lastCompleted.isPresent()) {
            LocalDate window = lastCompleted.get().getAppointmentDate().plusDays(bookingProperties.getFollowUpWindowDays());
            if (!date.isAfter(window)) {
                discount = fee.multiply(bookingProperties.discountRate()).setScale(2, RoundingMode.HALF_UP);
            }
        }

        appointment.setConsultationFee(fee);
        appointment.setDiscount(discount);
        appointment.setFinalFee(fee.subtract(discount));
    }

    private void releaseSlot(Appointment appointment) {
        TimeSlot slot = appointment.getSlot();
        if (slot != null && slot.getBookedCount() > 0) {
            slot.setBookedCount(slot.getBookedCount() - 1);
            timeSlotRepository.save(slot);
        }
    }

    private void ensureActive(Appointment appointment) {
        if (!appointment.getStatus().isActive()) {
            throw new InvalidAppointmentException(
                    "Operation not allowed for an appointment in status " + appointment.getStatus());
        }
    }

    private Appointment loadWithDetails(Long appointmentId) {
        return appointmentRepository.findWithDetailsById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
    }

    private void requireParticipantAccess(Appointment appointment) {
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        boolean isAdmin = SecurityUtils.isAdmin();
        boolean isOwningPatient = appointment.getPatient().getId().equals(principal.getPatientId());
        boolean isOwningDoctor = appointment.getDoctor().getId().equals(principal.getDoctorId());
        if (!isAdmin && !isOwningPatient && !isOwningDoctor) {
            throw new ForbiddenException("You are not a participant of this appointment");
        }
    }

    /**
     * Narrows search criteria to what the caller is allowed to see: admins see
     * everything, doctors are pinned to their own id, patients to theirs.
     */
    private Scope resolveScope(Long requestedDoctorId, Long requestedPatientId) {
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        return switch (principal.getRole()) {
            case ADMIN -> new Scope(requestedDoctorId, requestedPatientId);
            case DOCTOR -> new Scope(principal.getDoctorId(), requestedPatientId);
            case PATIENT -> new Scope(requestedDoctorId, principal.getPatientId());
        };
    }

    private record Scope(Long doctorId, Long patientId) {
    }
}
