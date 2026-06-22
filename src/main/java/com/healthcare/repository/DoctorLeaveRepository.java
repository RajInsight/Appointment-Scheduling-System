package com.healthcare.repository;

import com.healthcare.entity.DoctorLeave;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface DoctorLeaveRepository extends JpaRepository<DoctorLeave, Long> {

    boolean existsByDoctorIdAndLeaveDate(Long doctorId, LocalDate leaveDate);

    Page<DoctorLeave> findByDoctorId(Long doctorId, Pageable pageable);
}
