package com.healthcare.specification;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.enums.AppointmentStatus;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Composable filters for appointment search. Fetch joins on doctor/patient are
 * applied for non-count queries to avoid N+1 selects when materializing a page.
 */
public final class AppointmentSpecification {

    private AppointmentSpecification() {
    }

    public static Specification<Appointment> build(Long doctorId,
                                                   Long patientId,
                                                   AppointmentStatus status,
                                                   LocalDate fromDate,
                                                   LocalDate toDate) {
        return (root, query, cb) -> {
            // Eager-fetch associations only on the entity (not count) query.
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("doctor", JoinType.LEFT);
                root.fetch("patient", JoinType.LEFT);
                query.distinct(true);
            }

            List<Predicate> predicates = new ArrayList<>();
            if (doctorId != null) {
                predicates.add(cb.equal(root.get("doctor").get("id"), doctorId));
            }
            if (patientId != null) {
                predicates.add(cb.equal(root.get("patient").get("id"), patientId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("appointmentDate"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("appointmentDate"), toDate));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
