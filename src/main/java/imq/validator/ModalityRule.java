package imq.validator;

import imq.model.Modality;
import imq.model.StudyMetadata;

import java.util.Arrays;
import java.util.Optional;

/** REQ-03: modality is one of the allowed values. */
final class ModalityRule implements ValidationRule {

    @Override
    public String requirementId() {
        return "REQ-03";
    }

    @Override
    public Optional<Violation> check(StudyMetadata record) {
        String value = record.modality();
        if (value == null || Modality.isValid(value)) {
            return Optional.empty();
        }
        return Optional.of(new Violation("REQ-03", "modality",
                "modality must be one of " + Arrays.toString(Modality.values()) + ", got \"" + value + "\""));
    }
}
