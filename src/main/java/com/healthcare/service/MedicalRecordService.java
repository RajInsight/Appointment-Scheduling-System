package com.healthcare.service;

import com.healthcare.dto.request.MedicalRecordRequest;
import com.healthcare.dto.response.MedicalRecordResponse;
import com.healthcare.dto.response.PageResponse;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.MedicalRecord;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.exception.ForbiddenException;
import com.healthcare.exception.MedicalRecordException;
import com.healthcare.exception.ResourceNotFoundException;
import com.healthcare.mapper.MedicalRecordMapper;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.MedicalRecordRepository;
import com.healthcare.security.SecurityUtils;
import com.healthcare.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordMapper medicalRecordMapper;

    public MedicalRecordService(MedicalRecordRepository medicalRecordRepository,
                                AppointmentRepository appointmentRepository,
                                MedicalRecordMapper medicalRecordMapper) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordMapper = medicalRecordMapper;
    }

    @Transactional
    public MedicalRecordResponse create(MedicalRecordRequest request) {
        Appointment appointment = appointmentRepository.findWithDetailsById(request.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", request.appointmentId()));
        SecurityUtils.requireDoctorAccess(appointment.getDoctor().getId());

        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new MedicalRecordException("A medical record can only be created for a COMPLETED appointment");
        }
        if (medicalRecordRepository.existsByAppointmentId(appointment.getId())) {
            throw new MedicalRecordException("A medical record already exists for this appointment");
        }

        MedicalRecord record = MedicalRecord.builder()
                .patient(appointment.getPatient())
                .doctor(appointment.getDoctor())
                .appointment(appointment)
                .diagnosis(request.diagnosis())
                .prescription(request.prescription())
                .notes(request.notes())
                .build();
        return medicalRecordMapper.toResponse(medicalRecordRepository.save(record));
    }

    @Transactional(readOnly = true)
    public PageResponse<MedicalRecordResponse> getForPatient(Long patientId, Pageable pageable) {
        SecurityUtils.requirePatientAccess(patientId);
        return PageResponse.from(medicalRecordRepository.findByPatientId(patientId, pageable)
                .map(medicalRecordMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PageResponse<MedicalRecordResponse> getForDoctor(Long doctorId, Pageable pageable) {
        SecurityUtils.requireDoctorAccess(doctorId);
        return PageResponse.from(medicalRecordRepository.findByDoctorId(doctorId, pageable)
                .map(medicalRecordMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public MedicalRecordResponse getById(Long id) {
        MedicalRecord record = medicalRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MedicalRecord", id));
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        boolean allowed = SecurityUtils.isAdmin()
                || record.getPatient().getId().equals(principal.getPatientId())
                || record.getDoctor().getId().equals(principal.getDoctorId());
        if (!allowed) {
            throw new ForbiddenException("You may not access this medical record");
        }
        return medicalRecordMapper.toResponse(record);
    }
}
