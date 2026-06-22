package com.healthcare.service;

import com.healthcare.config.BookingProperties;
import com.healthcare.constants.AppConstants;
import com.healthcare.dto.request.GenerateSlotRequest;
import com.healthcare.dto.response.TimeSlotResponse;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.TimeSlot;
import com.healthcare.exception.BusinessException;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.exception.DuplicateResourceException;
import com.healthcare.mapper.TimeSlotMapper;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.TimeSlotRepository;
import com.healthcare.security.SecurityUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class SlotService {

    private final TimeSlotRepository timeSlotRepository;
    private final DoctorRepository doctorRepository;
    private final TimeSlotMapper timeSlotMapper;
    private final BookingProperties bookingProperties;

    public SlotService(TimeSlotRepository timeSlotRepository,
                       DoctorRepository doctorRepository,
                       TimeSlotMapper timeSlotMapper,
                       BookingProperties bookingProperties) {
        this.timeSlotRepository = timeSlotRepository;
        this.doctorRepository = doctorRepository;
        this.timeSlotMapper = timeSlotMapper;
        this.bookingProperties = bookingProperties;
    }

    @Transactional
    @CacheEvict(value = AppConstants.CACHE_DOCTOR_AVAILABILITY, allEntries = true)
    public List<TimeSlotResponse> generateSlots(GenerateSlotRequest request) {
        SecurityUtils.requireDoctorAccess(request.doctorId());
        Doctor doctor = doctorRepository.findById(request.doctorId())
                .orElseThrow(() -> new DoctorNotFoundException(request.doctorId()));

        if (request.date().isBefore(LocalDate.now())) {
            throw new BusinessException("Cannot generate slots for a past date");
        }
        if (timeSlotRepository.existsByDoctorIdAndSlotDate(doctor.getId(), request.date())) {
            throw new DuplicateResourceException("Slots already generated for this doctor on " + request.date());
        }

        int maxBookings = request.maxBookingsPerSlot() == null ? 1 : request.maxBookingsPerSlot();
        List<TimeSlot> slots = buildSlots(doctor, request.date(), maxBookings);
        return timeSlotRepository.saveAll(slots).stream()
                .map(timeSlotMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = AppConstants.CACHE_DOCTOR_AVAILABILITY, key = "#doctorId + '_' + #date")
    public List<TimeSlotResponse> getAvailability(Long doctorId, LocalDate date) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new DoctorNotFoundException(doctorId);
        }
        return timeSlotRepository.findByDoctorIdAndSlotDateOrderByStartTimeAsc(doctorId, date).stream()
                .map(timeSlotMapper::toResponse)
                .toList();
    }

    private List<TimeSlot> buildSlots(Doctor doctor, LocalDate date, int maxBookings) {
        LocalTime start = bookingProperties.startTime();
        LocalTime end = bookingProperties.endTime();
        int duration = bookingProperties.getSlotDurationMinutes();

        List<TimeSlot> slots = new ArrayList<>();
        for (LocalTime cursor = start; !cursor.plusMinutes(duration).isAfter(end); cursor = cursor.plusMinutes(duration)) {
            slots.add(TimeSlot.builder()
                    .doctor(doctor)
                    .slotDate(date)
                    .startTime(cursor)
                    .endTime(cursor.plusMinutes(duration))
                    .bookedCount(0)
                    .maxBookings(maxBookings)
                    .build());
        }
        return slots;
    }
}
