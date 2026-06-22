package com.healthcare.repository;

import com.healthcare.entity.MedicalRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    boolean existsByAppointmentId(Long appointmentId);

    @EntityGraph(attributePaths = {"doctor", "patient", "appointment"})
    Page<MedicalRecord> findByPatientId(Long patientId, Pageable pageable);

    @EntityGraph(attributePaths = {"doctor", "patient", "appointment"})
    Page<MedicalRecord> findByDoctorId(Long doctorId, Pageable pageable);
}
