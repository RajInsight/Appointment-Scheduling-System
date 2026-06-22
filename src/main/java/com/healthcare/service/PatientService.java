package com.healthcare.service;

import com.healthcare.dto.request.PatientRequest;
import com.healthcare.dto.response.PageResponse;
import com.healthcare.dto.response.PatientResponse;
import com.healthcare.entity.Patient;
import com.healthcare.exception.PatientNotFoundException;
import com.healthcare.mapper.PatientMapper;
import com.healthcare.repository.PatientRepository;
import com.healthcare.security.SecurityUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;

    public PatientService(PatientRepository patientRepository, PatientMapper patientMapper) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
    }

    @Transactional
    public PatientResponse create(PatientRequest request) {
        Patient patient = patientMapper.toEntity(request);
        return patientMapper.toResponse(patientRepository.save(patient));
    }

    @Transactional(readOnly = true)
    public PatientResponse getById(Long id) {
        SecurityUtils.requirePatientAccess(id);
        return patientMapper.toResponse(load(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<PatientResponse> list(Pageable pageable) {
        return PageResponse.from(patientRepository.findAll(pageable).map(patientMapper::toResponse));
    }

    @Transactional
    public PatientResponse update(Long id, PatientRequest request) {
        SecurityUtils.requirePatientAccess(id);
        Patient patient = load(id);
        patientMapper.updateEntity(request, patient);
        return patientMapper.toResponse(patientRepository.save(patient));
    }

    @Transactional
    public void delete(Long id) {
        Patient patient = load(id);
        patientRepository.delete(patient);
    }

    private Patient load(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException(id));
    }
}
