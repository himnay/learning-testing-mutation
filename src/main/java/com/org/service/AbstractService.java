package com.org.service;

/** Input checks shared by the services. */
public abstract class AbstractService {

    protected void validateNonNegative(int value, String field) {
        if (value < 0) {
            throw new IllegalArgumentException(field + " must not be negative, got: " + value);
        }
    }

    // Deliberately unused: it shows what PIT reports for code no test reaches (NO_COVERAGE).
    protected void validatePositive(double value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive, got: " + value);
        }
    }

    protected void validateNonNull(Object value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " must not be null");
        }
    }
}
