package imq.validator;

import imq.model.StudyMetadata;

import java.util.Optional;

/** REQ-05: sliceCount is from 1 to 5000 inclusive. */
final class SliceCountRule implements ValidationRule {

    static final int MIN = 1;
    static final int MAX = 5000;

    @Override
    public String requirementId() {
        return "REQ-05";
    }

    @Override
    public Optional<Violation> check(StudyMetadata record) {
        Integer value = record.sliceCount();
        if (value == null || (value >= MIN && value <= MAX)) {
            return Optional.empty();
        }
        return Optional.of(new Violation("REQ-05", "sliceCount",
                "sliceCount must be between " + MIN + " and " + MAX + ", got " + value));
    }
}
