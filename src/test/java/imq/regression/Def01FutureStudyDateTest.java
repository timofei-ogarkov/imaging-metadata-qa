package imq.regression;

import imq.support.RecordBuilder;
import imq.validator.MetadataValidator;
import imq.validator.Violation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static imq.support.RecordBuilder.TODAY;
import static imq.support.RecordBuilder.valid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression tests for DEF-01: a study date in the future passed validation (REQ-04). */
@DisplayName("DEF-01 regression: future study dates")
class Def01FutureStudyDateTest {

    private final MetadataValidator validator = new MetadataValidator(RecordBuilder.FIXED_CLOCK);

    private List<Violation> check(RecordBuilder builder) {
        return validator.validate(builder.build());
    }

    @Test
    void tomorrowIsRejected() {
        List<Violation> violations = check(valid().studyDate(TODAY.plusDays(1)));
        assertEquals(1, violations.size());
        assertEquals("REQ-04", violations.get(0).requirementId());
    }

    @Test
    void farFutureDateFromTheOriginalReportIsRejected() {
        List<Violation> violations = check(valid().studyDate("2099-02-08"));
        assertEquals("REQ-04", violations.get(0).requirementId());
        assertTrue(violations.get(0).message().contains("future"), violations.get(0).message());
    }

    @Test
    void todayIsStillAccepted() {
        assertTrue(check(valid().studyDate(TODAY)).isEmpty());
    }

    @Test
    void yesterdayIsStillAccepted() {
        assertTrue(check(valid().studyDate(TODAY.minusDays(1))).isEmpty());
    }
}
