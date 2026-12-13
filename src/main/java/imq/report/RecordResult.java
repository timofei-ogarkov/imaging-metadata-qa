package imq.report;

import imq.validator.Violation;

import java.util.List;

/**
 * Validation outcome of one record.
 *
 * @param source     where the record came from
 * @param studyId    the record's studyId as read, or null if it could not be read
 * @param status     PASS when there are no violations
 * @param violations every broken requirement, in requirement order
 */
public record RecordResult(String source, String studyId, Status status, List<Violation> violations) {

    public RecordResult {
        violations = List.copyOf(violations);
    }

    public static RecordResult of(String source, String studyId, List<Violation> violations) {
        return new RecordResult(source, studyId, violations.isEmpty() ? Status.PASS : Status.FAIL, violations);
    }
}
