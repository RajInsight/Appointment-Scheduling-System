package com.healthcare.service;

import com.healthcare.constants.AppConstants;
import com.healthcare.dto.response.DoctorStatisticsResponse;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.DoctorRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Read-only doctor statistics. Authorization is enforced by the controller
 * ({@code @PreAuthorize}) so it runs on every request, including cache hits.
 */
@Service
public class StatisticsService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;

    public StatisticsService(AppointmentRepository appointmentRepository, DoctorRepository doctorRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = AppConstants.CACHE_DOCTOR_STATS, key = "#doctorId")
    public DoctorStatisticsResponse getDoctorStatistics(Long doctorId) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new DoctorNotFoundException(doctorId);
        }
        return new DoctorStatisticsResponse(
                doctorId,
                appointmentRepository.countByDoctorId(doctorId),
                appointmentRepository.countByDoctorIdAndStatus(doctorId, AppointmentStatus.COMPLETED),
                appointmentRepository.countByDoctorIdAndStatus(doctorId, AppointmentStatus.CANCELLED),
                appointmentRepository.countByDoctorIdAndStatus(doctorId, AppointmentStatus.NO_SHOW),
                appointmentRepository.countByDoctorIdAndAppointmentDate(doctorId, LocalDate.now()),
                appointmentRepository.sumFinalFeeByDoctorAndStatus(doctorId, AppointmentStatus.COMPLETED));
    }
}
