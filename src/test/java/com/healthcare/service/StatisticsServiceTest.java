package com.healthcare.service;

import com.healthcare.dto.response.DoctorStatisticsResponse;
import com.healthcare.entity.enums.AppointmentStatus;
import com.healthcare.exception.DoctorNotFoundException;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.DoctorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StatisticsServiceTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private DoctorRepository doctorRepository;

    @Test
    void getDoctorStatistics_aggregatesCountsAndRevenue() {
        StatisticsService service = new StatisticsService(appointmentRepository, doctorRepository);
        when(doctorRepository.existsById(1L)).thenReturn(true);
        when(appointmentRepository.countByDoctorId(1L)).thenReturn(50L);
        when(appointmentRepository.countByDoctorIdAndStatus(1L, AppointmentStatus.COMPLETED)).thenReturn(42L);
        when(appointmentRepository.countByDoctorIdAndStatus(1L, AppointmentStatus.CANCELLED)).thenReturn(3L);
        when(appointmentRepository.countByDoctorIdAndStatus(1L, AppointmentStatus.NO_SHOW)).thenReturn(5L);
        when(appointmentRepository.countByDoctorIdAndAppointmentDate(eq(1L), eq(LocalDate.now()))).thenReturn(6L);
        when(appointmentRepository.sumFinalFeeByDoctorAndStatus(1L, AppointmentStatus.COMPLETED))
                .thenReturn(new BigDecimal("20000.00"));

        DoctorStatisticsResponse stats = service.getDoctorStatistics(1L);

        assertThat(stats.totalAppointments()).isEqualTo(50L);
        assertThat(stats.completedAppointments()).isEqualTo(42L);
        assertThat(stats.cancelledAppointments()).isEqualTo(3L);
        assertThat(stats.noShowAppointments()).isEqualTo(5L);
        assertThat(stats.todayAppointments()).isEqualTo(6L);
        assertThat(stats.revenue()).isEqualByComparingTo("20000.00");
    }

    @Test
    void getDoctorStatistics_throwsWhenDoctorMissing() {
        StatisticsService service = new StatisticsService(appointmentRepository, doctorRepository);
        when(doctorRepository.existsById(1L)).thenReturn(false);
        assertThatThrownBy(() -> service.getDoctorStatistics(1L)).isInstanceOf(DoctorNotFoundException.class);
    }
}
