package imq.validator;

/**
 * One broken rule in one record.
 *
 * @param requirementId the requirement that is broken, for example {@code REQ-05}
 * @param field         the field the problem is in, or {@code null} for a whole-record problem
 * @param message       a human-readable explanation, including the bad value
 */
public record Violation(String requirementId, String field, String message) {

    @Override
    public String toString() {
        return requirementId + " " + message;
    }
}
