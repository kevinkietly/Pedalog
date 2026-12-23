package com.pedalog.api.error;

/**
 * Thrown when the week summary can't be written: no API key, or the Claude API failed. The message
 * is shown to the rider, so keep technical details in the cause. Mapped to 503 by
 * {@link ApiExceptionHandler}.
 */
public class SummaryUnavailableException extends RuntimeException {

    public SummaryUnavailableException(String message) {
        super(message);
    }

    public SummaryUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
