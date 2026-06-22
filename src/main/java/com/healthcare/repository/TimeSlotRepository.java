package com.healthcare.repository;

import com.healthcare.entity.TimeSlot;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    List<TimeSlot> findByDoctorIdAndSlotDateOrderByStartTimeAsc(Long doctorId, LocalDate slotDate);

    boolean existsByDoctorIdAndSlotDate(Long doctorId, LocalDate slotDate);

    @EntityGraph(attributePaths = "doctor")
    Optional<TimeSlot> findWithDoctorById(Long id);
}
