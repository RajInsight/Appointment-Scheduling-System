package com.healthcare.service;

import com.healthcare.dto.request.ConsultationFeeUpdateRequest;
import com.healthcare.dto.request.DoctorLeaveRequest;
import com.healthcare.dto.request.DoctorRequest;
import com.healthcare.dto.response.DoctorResponse;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.DoctorLeave;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.mapper.DoctorMapper;
import com.healthcare.repository.DoctorLeaveRepository;
import com.healthcare.repository.DoctorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DoctorServiceTest {

    @Mock private DoctorRepository doctorRepository;
    @Mock private DoctorLeaveRepository doctorLeaveRepository;
    private final DoctorMapper doctorMapper = new com.healthcare.mapper.DoctorMapperImpl();

    private DoctorService service;

    private DoctorService service() {
        if (service == null) {
            service = new DoctorService(doctorRepository, doctorLeaveRepository, doctorMapper);
        }
        return service;
    }

    @Test
    void create_defaultsActiveTrue_whenNotProvided() {
        when(doctorRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        DoctorRequest request = new DoctorRequest("Dr. A", "Cardiology", 10,
                new BigDecimal("250.00"), null, Set.of(DayOfWeek.MONDAY));

        DoctorResponse response = service().create(request);

        ArgumentCaptor<Doctor> captor = ArgumentCaptor.forClass(Doctor.class);
        verify(doctorRepository).save(captor.capture());
        assertThat(captor.getValue().isActive()).isTrue();
        assertThat(captor.getValue().getAvailableDays()).containsExactly(DayOfWeek.MONDAY);
        assertThat(response.specialization()).isEqualTo("Cardiology");
    }

    @Test
    void getById_throwsWhenMissing() {
        when(doctorRepository.findWithAvailableDaysById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().getById(1L)).isInstanceOf(DoctorNotFoundException.class);
    }

    @Test
    void updateConsultationFee_updatesValue() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        doctor.setName("Dr. A");
        doctor.setSpecialization("Cardiology");
        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(doctorRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service().updateConsultationFee(1L, new ConsultationFeeUpdateRequest(new BigDecimal("777.00")));

        assertThat(doctor.getConsultationFee()).isEqualByComparingTo("777.00");
    }

    @Test
    void delete_throwsWhenMissing() {
        when(doctorRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().delete(1L)).isInstanceOf(DoctorNotFoundException.class);
    }

    @Test
    void addLeave_persistsLeave() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(doctorLeaveRepository.save(any())).thenAnswer(inv -> {
            DoctorLeave leave = inv.getArgument(0);
            leave.setId(9L);
            return leave;
        });

        var response = service().addLeave(1L, new DoctorLeaveRequest(LocalDate.now().plusDays(2), "Vacation"));

        assertThat(response.doctorId()).isEqualTo(1L);
        assertThat(response.reason()).isEqualTo("Vacation");
    }
}
