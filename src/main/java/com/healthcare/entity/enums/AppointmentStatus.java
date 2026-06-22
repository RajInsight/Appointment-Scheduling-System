package com.healthcare.entity.enums;

public enum AppointmentStatus {
    BOOKED,
    CANCELLED,
    COMPLETED,
    NO_SHOW,
    RESCHEDULED;

    /**
     * An appointment that still occupies a slot and counts as "active".
     */
    public boolean isActive() {
        return this == BOOKED || this == RESCHEDULED;
    }
}
