package com.healthcare.service;

import com.healthcare.constants.AppConstants;
import com.healthcare.dto.request.ConsultationFeeUpdateRequest;
import com.healthcare.dto.request.DoctorLeaveRequest;
import com.healthcare.dto.request.DoctorRequest;
import com.healthcare.dto.response.DoctorLeaveResponse;
import com.healthcare.dto.response.DoctorResponse;
import com.healthcare.dto.response.PageResponse;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.DoctorLeave;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.mapper.DoctorMapper;
import com.healthcare.repository.DoctorLeaveRepository;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.specification.DoctorSpecification;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DoctorLeaveRepository doctorLeaveRepository;
    private final DoctorMapper doctorMapper;

    public DoctorService(DoctorRepository doctorRepository,
                         DoctorLeaveRepository doctorLeaveRepository,
                         DoctorMapper doctorMapper) {
        this.doctorRepository = doctorRepository;
        this.doctorLeaveRepository = doctorLeaveRepository;
        this.doctorMapper = doctorMapper;
    }

    @Transactional
    public DoctorResponse create(DoctorRequest request) {
        Doctor doctor = doctorMapper.toEntity(request);
        doctor.setActive(request.active() == null || request.active());
        doctor.setAvailableDays(request.availableDays() == null ? new HashSet<>() : new HashSet<>(request.availableDays()));
        return doctorMapper.toResponse(doctorRepository.save(doctor));
    }

    @Transactional(readOnly = true)
    public DoctorResponse getById(Long id) {
        return doctorMapper.toResponse(loadWithAvailableDays(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<DoctorResponse> search(String name, String specialization,
                                               Integer minExperience, Boolean active, Pageable pageable) {
        return PageResponse.from(doctorRepository
                .findAll(DoctorSpecification.build(name, specialization, minExperience, active), pageable)
                .map(doctorMapper::toResponse));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = AppConstants.CACHE_DOCTOR_STATS, key = "#id"),
            @CacheEvict(value = AppConstants.CACHE_DOCTOR_AVAILABILITY, allEntries = true)
    })
    public DoctorResponse update(Long id, DoctorRequest request) {
        Doctor doctor = loadWithAvailableDays(id);
        doctorMapper.updateEntity(request, doctor);
        if (request.active() != null) {
            doctor.setActive(request.active());
        }
        if (request.availableDays() != null) {
            doctor.setAvailableDays(new HashSet<>(request.availableDays()));
        }
        return doctorMapper.toResponse(doctorRepository.save(doctor));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = AppConstants.CACHE_DOCTOR_STATS, key = "#id"),
            @CacheEvict(value = AppConstants.CACHE_DOCTOR_AVAILABILITY, allEntries = true)
    })
    public void delete(Long id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new DoctorNotFoundException(id));
        doctorRepository.delete(doctor);
    }

    @Transactional
    public DoctorResponse updateConsultationFee(Long id, ConsultationFeeUpdateRequest request) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new DoctorNotFoundException(id));
        doctor.setConsultationFee(request.consultationFee());
        return doctorMapper.toResponse(doctorRepository.save(doctor));
    }

    @Transactional
    @CacheEvict(value = AppConstants.CACHE_DOCTOR_AVAILABILITY, allEntries = true)
    public DoctorLeaveResponse addLeave(Long id, DoctorLeaveRequest request) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new DoctorNotFoundException(id));
        DoctorLeave leave = DoctorLeave.builder()
                .doctor(doctor)
                .leaveDate(request.leaveDate())
                .reason(request.reason())
                .build();
        return doctorMapper.toLeaveResponse(doctorLeaveRepository.save(leave));
    }

    private Doctor loadWithAvailableDays(Long id) {
        return doctorRepository.findWithAvailableDaysById(id)
                .orElseThrow(() -> new DoctorNotFoundException(id));
    }
}
