package com.healthcare.constants;

/**
 * Centralized, non-configurable constants. Tunable business values live in
 * {@code app.booking.*} configuration (see {@code application.yml}).
 */
public final class AppConstants {

    private AppConstants() {
    }

    public static final String API_PREFIX = "/api";
    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    public static final String CACHE_DOCTOR_AVAILABILITY = "doctorAvailability";
    public static final String CACHE_DOCTOR_STATS = "doctorStats";

    public static final String DEFAULT_PAGE = "0";
    public static final String DEFAULT_SIZE = "20";
    public static final int MAX_PAGE_SIZE = 100;

    public static final String SYSTEM_AUDITOR = "system";
}
