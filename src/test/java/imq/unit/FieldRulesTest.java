package imq.unit;

import imq.model.StudyMetadata;
import imq.support.RecordBuilder;
import imq.validator.MetadataValidator;
import imq.validator.Violation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static imq.support.RecordBuilder.valid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Functional tests for the field rules REQ-01..REQ-08: one broken field per
 * test, with the boundaries of every range checked on both sides.
 */
class FieldRulesTest {

    private final MetadataValidator validator = new MetadataValidator(RecordBuilder.FIXED_CLOCK);

    private List<Violation> check(RecordBuilder builder) {
        return validator.validate(builder.build());
    }

    private static void assertSingle(String requirementId, List<Violation> violations) {
        assertEquals(1, violations.size(), () -> "expected one violation, got " + violations);
        assertEquals(requirementId, violations.get(0).requirementId());
    }

    @Test
    @DisplayName("A fully valid record has no violations")
    void validRecordPasses() {
        assertTrue(check(valid()).isEmpty());
    }

    // REQ-01 studyId

    @Test
    void studyIdWithFiveDigitsFails() {
        assertSingle("REQ-01", check(valid().studyId("STU-12345")));
    }

    @Test
    void studyIdWithLowercasePrefixFails() {
        assertSingle("REQ-01", check(valid().studyId("stu-123456")));
    }

    // REQ-02 patientRef

    @Test
    void patientRefWithFiveDigitsFails() {
        assertSingle("REQ-02", check(valid().patientRef("P-12345")));
    }

    // REQ-03 modality

    @ParameterizedTest
    @ValueSource(strings = {"CT", "MR", "PET", "XR"})
    void everyAllowedModalityPasses(String modality) {
        assertTrue(check(valid().modality(modality)).isEmpty());
    }

    @Test
    void lowercaseModalityFails() {
        assertSingle("REQ-03", check(valid().modality("ct")));
    }

    // REQ-04 studyDate

    @Test
    void studyDateWithSlashesFails() {
        assertSingle("REQ-04", check(valid().studyDate("2021/03/04")));
    }

    @Test
    void impossibleCalendarDateFails() {
        assertSingle("REQ-04", check(valid().studyDate("2021-02-30")));
    }

    @Test
    void dayBeforeEarliestDateFails() {
        assertSingle("REQ-04", check(valid().studyDate("1999-12-31")));
    }

    @Test
    void earliestDateIsAccepted() {
        assertTrue(check(valid().studyDate("2000-01-01")).isEmpty());
    }

    // REQ-05 sliceCount: boundaries 0 / 1 / 5000 / 5001

    @Test
    void sliceCountZeroFails() {
        assertSingle("REQ-05", check(valid().sliceCount(0)));
    }

    @Test
    void sliceCountOneIsAccepted() {
        assertTrue(check(valid().sliceCount(1)).isEmpty());
    }

    @Test
    void sliceCountFiveThousandIsAccepted() {
        assertTrue(check(valid().sliceCount(5000)).isEmpty());
    }

    @Test
    void sliceCountFiveThousandOneFails() {
        assertSingle("REQ-05", check(valid().sliceCount(5001)));
    }

    @Test
    void negativeSliceCountFails() {
        assertSingle("REQ-05", check(valid().sliceCount(-3)));
    }

    // REQ-06 pixelSpacingMm: boundaries 0.09 / 0.1 / 10.0 / 10.01

    @Test
    void pixelSpacingBelowMinimumFails() {
        assertSingle("REQ-06", check(valid().pixelSpacingMm("0.09")));
    }

    @Test
    void pixelSpacingAtMinimumIsAccepted() {
        assertTrue(check(valid().pixelSpacingMm("0.1")).isEmpty());
    }

    @Test
    void pixelSpacingAtMaximumIsAccepted() {
        assertTrue(check(valid().pixelSpacingMm("10.0")).isEmpty());
    }

    @Test
    void pixelSpacingAboveMaximumFails() {
        assertSingle("REQ-06", check(valid().pixelSpacingMm("10.01")));
    }

    // REQ-07 operatorId

    @Test
    void operatorIdWithFourDigitsFails() {
        assertSingle("REQ-07", check(valid().operatorId("OP-1234")));
    }

    // REQ-08 checksum

    @Test
    void checksumWithSevenCharactersFails() {
        assertSingle("REQ-08", check(valid().checksum("0a1b2c3")));
    }

    @Test
    void uppercaseHexChecksumIsAccepted() {
        assertTrue(check(valid().checksum("0A1B2C3D")).isEmpty());
    }

    @Test
    void nonHexCharacterInChecksumFails() {
        assertSingle("REQ-08", check(valid().checksum("0a1b2c3g")));
    }

    @Test
    @DisplayName("Every broken field is reported, in requirement order")
    void allViolationsAreReportedInOrder() {
        StudyMetadata record = valid().studyId("X").sliceCount(0).checksum("nope").build();
        List<String> ids = validator.validate(record).stream().map(Violation::requirementId).toList();
        assertEquals(List.of("REQ-01", "REQ-05", "REQ-08"), ids);
    }
}
