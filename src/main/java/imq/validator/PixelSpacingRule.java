package imq.validator;

import imq.model.StudyMetadata;

import java.math.BigDecimal;
import java.util.Optional;

/** REQ-06: pixelSpacingMm is from 0.1 to 10.0 inclusive, compared as a number. */
final class PixelSpacingRule implements ValidationRule {

    static final BigDecimal MIN = new BigDecimal("0.1");
    static final BigDecimal MAX = new BigDecimal("10.0");

    @Override
    public String requirementId() {
        return "REQ-06";
    }

    @Override
    public Optional<Violation> check(StudyMetadata record) {
        BigDecimal value = record.pixelSpacingMm();
        if (value == null || (value.compareTo(MIN) >= 0 && value.compareTo(MAX) <= 0)) {
            return Optional.empty();
        }
        return Optional.of(new Violation("REQ-06", "pixelSpacingMm",
                "pixelSpacingMm must be between " + MIN + " and " + MAX + ", got " + value.toPlainString()));
    }
}
