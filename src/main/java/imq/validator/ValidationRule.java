package imq.validator;

import imq.model.StudyMetadata;

import java.util.Optional;

/** One field rule. Each implementation checks exactly one requirement. */
public interface ValidationRule {

    /** The requirement this rule implements, for example {@code REQ-01}. */
    String requirementId();

    /**
     * Checks one record. A missing field is not this rule's business (REQ-09
     * covers it), so implementations return empty when their field is null.
     */
    Optional<Violation> check(StudyMetadata record);
}
