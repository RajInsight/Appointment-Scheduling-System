package com.healthcare.service;

import com.healthcare.config.BookingProperties;
import com.healthcare.dto.request.GenerateSlotRequest;
import com.healthcare.dto.response.TimeSlotResponse;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.TimeSlot;
import com.healthcare.exception.BusinessException;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.exception.DuplicateResourceException;
import com.healthcare.mapper.TimeSlotMapper;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.TimeSlotRepository;
import com.healthcare.support.SecurityTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SlotServiceTest {

    @Mock private TimeSlotRepository timeSlotRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private TimeSlotMapper timeSlotMapper;

    private SlotService service;
    private final BookingProperties bookingProperties = new BookingProperties();

    @BeforeEach
    void setUp() {
        service = new SlotService(timeSlotRepository, doctorRepository, timeSlotMapper, bookingProperties);
        SecurityTestUtils.setAdmin();
        when(timeSlotMapper.toResponse(any())).thenReturn(
                new TimeSlotResponse(1L, 1L, LocalDate.now(), null, null, 0, 1, true));
    }

    @AfterEach
    void tearDown() {
        SecurityTestUtils.clear();
    }

    @Test
    void generateSlots_createsSixteenHalfHourSlots() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(timeSlotRepository.existsByDoctorIdAndSlotDate(1L, LocalDate.now().plusDays(1))).thenReturn(false);
        when(timeSlotRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        service.generateSlots(new GenerateSlotRequest(1L, LocalDate.now().plusDays(1), null));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TimeSlot>> captor = ArgumentCaptor.forClass(List.class);
        org.mockito.Mockito.verify(timeSlotRepository).saveAll(captor.capture());
        List<TimeSlot> slots = captor.getValue();
        assertThat(slots).hasSize(16);
        assertThat(slots.get(0).getStartTime().toString()).isEqualTo("09:00");
        assertThat(slots.get(15).getEndTime().toString()).isEqualTo("17:00");
        assertThat(slots).allSatisfy(s -> assertThat(s.getMaxBookings()).isEqualTo(1));
    }

    @Test
    void generateSlots_throwsForPastDate() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        assertThatThrownBy(() -> service.generateSlots(new GenerateSlotRequest(1L, LocalDate.now().minusDays(1), null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void generateSlots_throwsWhenAlreadyGenerated() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        LocalDate date = LocalDate.now().plusDays(1);
        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(timeSlotRepository.existsByDoctorIdAndSlotDate(1L, date)).thenReturn(true);
        assertThatThrownBy(() -> service.generateSlots(new GenerateSlotRequest(1L, date, null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void generateSlots_throwsWhenDoctorMissing() {
        when(doctorRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.generateSlots(new GenerateSlotRequest(1L, LocalDate.now().plusDays(1), null)))
                .isInstanceOf(DoctorNotFoundException.class);
    }

    @Test
    void getAvailability_returnsMappedSlots() {
        when(doctorRepository.existsById(1L)).thenReturn(true);
        when(timeSlotRepository.findByDoctorIdAndSlotDateOrderByStartTimeAsc(1L, LocalDate.now()))
                .thenReturn(List.of(new TimeSlot()));
        assertThat(service.getAvailability(1L, LocalDate.now())).hasSize(1);
    }

    @Test
    void getAvailability_throwsWhenDoctorMissing() {
        when(doctorRepository.existsById(1L)).thenReturn(false);
        assertThatThrownBy(() -> service.getAvailability(1L, LocalDate.now()))
                .isInstanceOf(DoctorNotFoundException.class);
    }
}
