package com.healthcare.repository;

import com.healthcare.AbstractPostgresTest;
import com.healthcare.config.AuditConfig;
import com.healthcare.entity.Patient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AuditConfig.class)
class PatientRepositoryTest extends AbstractPostgresTest {

    @Autowired private PatientRepository patientRepository;
    @Autowired private TestEntityManager entityManager;

    @Test
    void savesAndPaginatesPatients() {
        patientRepository.save(Patient.builder().name("John").age(30).email("j@x.com").build());
        patientRepository.save(Patient.builder().name("Jane").age(28).email("ja@x.com").build());
        entityManager.flush();

        var page = patientRepository.findAll(PageRequest.of(0, 1));
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(1);
    }
}
