package LaylaTrip.exception;

import java.time.Instant;

public record ErrorResponse(
        boolean success,
        int status,
        String message,
        Instant timestamp,
        String code,
        java.util.List<FieldIssue> issues
) {
    public record FieldIssue(String field, String code) {}
}