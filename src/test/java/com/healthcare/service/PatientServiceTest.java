package com.healthcare.service;

import com.healthcare.dto.request.PatientRequest;
import com.healthcare.entity.Patient;
import com.healthcare.exception.ForbiddenException;
import com.healthcare.exception.PatientNotFoundException;
import com.healthcare.mapper.PatientMapperImpl;
import com.healthcare.repository.PatientRepository;
import com.healthcare.support.SecurityTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientServiceTest {

    @Mock private PatientRepository patientRepository;
    private PatientService service;

    private PatientService service() {
        if (service == null) {
            service = new PatientService(patientRepository, new PatientMapperImpl());
        }
        return service;
    }

    @AfterEach
    void tearDown() {
        SecurityTestUtils.clear();
    }

    @Test
    void create_savesPatient() {
        when(patientRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var response = service().create(new PatientRequest("Jane", 30, "FEMALE", "555", "j@x.com", "n/a"));
        assertThat(response.name()).isEqualTo("Jane");
    }

    @Test
    void getById_allowsAdmin() {
        SecurityTestUtils.setAdmin();
        Patient p = new Patient();
        p.setId(5L);
        p.setName("Jane");
        when(patientRepository.findById(5L)).thenReturn(Optional.of(p));
        assertThat(service().getById(5L).id()).isEqualTo(5L);
    }

    @Test
    void getById_deniesOtherPatient() {
        SecurityTestUtils.setPatient(2L);
        assertThatThrownBy(() -> service().getById(5L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getById_throwsWhenMissing() {
        SecurityTestUtils.setAdmin();
        when(patientRepository.findById(5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().getById(5L)).isInstanceOf(PatientNotFoundException.class);
    }

    @Test
    void update_appliesChangesForOwner() {
        SecurityTestUtils.setPatient(5L);
        Patient p = new Patient();
        p.setId(5L);
        p.setName("Old");
        when(patientRepository.findById(5L)).thenReturn(Optional.of(p));
        when(patientRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = service().update(5L, new PatientRequest("New", 31, "FEMALE", "999", "n@x.com", "asthma"));

        assertThat(response.name()).isEqualTo("New");
        assertThat(p.getPhone()).isEqualTo("999");
    }
}
