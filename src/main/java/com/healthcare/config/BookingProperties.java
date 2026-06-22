package com.healthcare.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Tunable booking business rules (see {@code app.booking.*}).
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.booking")
public class BookingProperties {

    private String workingHoursStart = "09:00";
    private String workingHoursEnd = "17:00";
    private int slotDurationMinutes = 30;
    private int maxAdvanceDays = 30;
    private int cancellationCutoffHours = 4;
    private int followUpWindowDays = 7;
    private int followUpDiscountPercent = 20;

    public LocalTime startTime() {
        return LocalTime.parse(workingHoursStart);
    }

    public LocalTime endTime() {
        return LocalTime.parse(workingHoursEnd);
    }

    public BigDecimal discountRate() {
        return BigDecimal.valueOf(followUpDiscountPercent).movePointLeft(2);
    }
}
