package imq.validator;

import imq.model.StudyMetadata;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/** Runs every field rule (REQ-01..REQ-08) against a record. */
public final class MetadataValidator {

    private final List<ValidationRule> rules;

    /** Uses the system clock to decide what "today" is for REQ-04. */
    public MetadataValidator() {
        this(Clock.systemDefaultZone());
    }

    /** Takes a clock so tests can fix "today". */
    public MetadataValidator(Clock clock) {
        this.rules = List.of(
                new PatternRule("REQ-01", "studyId", "STU-\\d{6}", "STU- followed by 6 digits",
                        StudyMetadata::studyId),
                new PatternRule("REQ-02", "patientRef", "P-\\d{4}", "P- followed by 4 digits",
                        StudyMetadata::patientRef),
                new ModalityRule(),
                new StudyDateRule(clock),
                new SliceCountRule(),
                new PixelSpacingRule(),
                new PatternRule("REQ-07", "operatorId", "OP-\\d{3}", "OP- followed by 3 digits",
                        StudyMetadata::operatorId),
                new PatternRule("REQ-08", "checksum", "[0-9a-fA-F]{8}", "8 hexadecimal characters",
                        StudyMetadata::checksum));
    }

    /** Returns every violation in the record, in requirement order. Empty means PASS. */
    public List<Violation> validate(StudyMetadata record) {
        List<Violation> violations = new ArrayList<>();
        for (ValidationRule rule : rules) {
            rule.check(record).ifPresent(violations::add);
        }
        return violations;
    }
}
