package com.healthcare.repository;

import com.healthcare.AbstractPostgresTest;
import com.healthcare.config.AuditConfig;
import com.healthcare.entity.Doctor;
import com.healthcare.specification.DoctorSpecification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;

import java.time.DayOfWeek;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AuditConfig.class)
class DoctorRepositoryTest extends AbstractPostgresTest {

    @Autowired private DoctorRepository doctorRepository;
    @Autowired private TestEntityManager entityManager;

    @Test
    void savesAndLoadsAvailableDays() {
        Doctor doctor = Doctor.builder()
                .name("Dr. House").specialization("Diagnostics").active(true)
                .availableDays(new HashSet<>(Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)))
                .build();
        Long id = doctorRepository.save(doctor).getId();
        entityManager.flush();
        entityManager.clear();

        var loaded = doctorRepository.findWithAvailableDaysById(id);
        assertThat(loaded).isPresent();
        assertThat(loaded.get().getAvailableDays()).contains(DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        assertThat(loaded.get().getCreatedAt()).isNotNull();
        assertThat(loaded.get().getCreatedBy()).isEqualTo("system");
    }

    @Test
    void specificationFiltersBySpecialization() {
        doctorRepository.save(Doctor.builder().name("A").specialization("Cardiology").active(true).build());
        doctorRepository.save(Doctor.builder().name("B").specialization("Neurology").active(true).build());
        entityManager.flush();

        var page = doctorRepository.findAll(
                DoctorSpecification.build(null, "cardio", null, true), PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getName()).isEqualTo("A");
    }

    @Test
    void softDeleteHidesDoctor() {
        Doctor doctor = doctorRepository.save(
                Doctor.builder().name("Gone").specialization("X").active(true).build());
        Long id = doctor.getId();
        doctorRepository.delete(doctor);
        entityManager.flush();
        entityManager.clear();
        assertThat(doctorRepository.findById(id)).isEmpty();
    }
}
