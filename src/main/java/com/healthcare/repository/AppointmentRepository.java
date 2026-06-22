package com.healthcare.repository;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    @EntityGraph(attributePaths = {"doctor", "patient", "slot"})
    Optional<Appointment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"doctor", "patient"})
    Page<Appointment> findByPatientId(Long patientId, Pageable pageable);

    @EntityGraph(attributePaths = {"doctor", "patient"})
    Page<Appointment> findByDoctorId(Long doctorId, Pageable pageable);

    @EntityGraph(attributePaths = {"doctor", "patient"})
    Page<Appointment> findByPatientIdAndStatusInAndAppointmentDateGreaterThanEqual(
            Long patientId, Collection<AppointmentStatus> statuses, LocalDate fromDate, Pageable pageable);

    @Query("""
            select (count(a) > 0) from Appointment a
            where a.patient.id = :patientId
              and a.doctor.id = :doctorId
              and a.appointmentDate = :date
              and a.status in :statuses
            """)
    boolean existsActiveForPatientDoctorDate(@Param("patientId") Long patientId,
                                             @Param("doctorId") Long doctorId,
                                             @Param("date") LocalDate date,
                                             @Param("statuses") Collection<AppointmentStatus> statuses);

    Optional<Appointment> findFirstByPatientIdAndDoctorIdAndStatusOrderByAppointmentDateDescAppointmentTimeDesc(
            Long patientId, Long doctorId, AppointmentStatus status);

    @EntityGraph(attributePaths = {"doctor", "patient"})
    @Query("""
            select a from Appointment a
            where a.status in :statuses
              and a.appointmentDate between :fromDate and :toDate
            """)
    List<Appointment> findRemindable(@Param("statuses") Collection<AppointmentStatus> statuses,
                                     @Param("fromDate") LocalDate fromDate,
                                     @Param("toDate") LocalDate toDate);

    long countByDoctorId(Long doctorId);

    long countByDoctorIdAndStatus(Long doctorId, AppointmentStatus status);

    long countByDoctorIdAndAppointmentDate(Long doctorId, LocalDate date);

    @Query("""
            select coalesce(sum(a.finalFee), 0) from Appointment a
            where a.doctor.id = :doctorId and a.status = :status
            """)
    BigDecimal sumFinalFeeByDoctorAndStatus(@Param("doctorId") Long doctorId,
                                            @Param("status") AppointmentStatus status);
}
