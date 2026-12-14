package org.delcom.ifs25015springbootcatatankeuangan.domain.exception;

/**
 * Thrown when user input or domain state violates business validation rules.
 */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message);
    }
}
