package imq.regression;

import imq.cli.CliRunner;
import imq.support.RecordBuilder;
import imq.validator.MetadataValidator;
import imq.validator.Violation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;

import static imq.support.RecordBuilder.valid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression tests for DEF-02: pixelSpacingMm was compared as text, so "2.5"
 * sorted after "10.0" and normal values failed REQ-06.
 */
@DisplayName("DEF-02 regression: pixel spacing compared as a number")
class Def02PixelSpacingNumericTest {

    private final MetadataValidator validator = new MetadataValidator(RecordBuilder.FIXED_CLOCK);

    private List<Violation> check(String spacing) {
        return validator.validate(valid().pixelSpacingMm(spacing).build());
    }

    @ParameterizedTest(name = "{0} mm is accepted")
    @ValueSource(strings = {"2.5", "5", "9.99", "1.25"})
    void valuesThatTextComparisonGotWrongAreAccepted(String spacing) {
        assertTrue(check(spacing).isEmpty(), () -> spacing + " -> " + check(spacing));
    }

    @Test
    void trailingZerosDoNotChangeTheMaximum() {
        assertTrue(check("10.00").isEmpty());
    }

    @Test
    void twelveIsStillRejected() {
        List<Violation> violations = check("12");
        assertEquals(1, violations.size());
        assertEquals("REQ-06", violations.get(0).requirementId());
    }

    @Test
    void originalReproductionFilePassesThroughTheCli() throws URISyntaxException {
        Path file = Path.of(getClass().getResource("/manual/typical_spacing_2_5.json").toURI());
        CliRunner.Result result = CliRunner.run("validate", file.toString(),
                "--report", Path.of("target", "def02-report.json").toString());
        assertEquals(0, result.exitCode(), result.out());
    }
}
