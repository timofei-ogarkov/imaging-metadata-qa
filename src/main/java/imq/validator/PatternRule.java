package imq.validator;

import imq.model.StudyMetadata;

import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;

/** A rule that requires a text field to match a regular expression in full. */
final class PatternRule implements ValidationRule {

    private final String requirementId;
    private final String field;
    private final Pattern pattern;
    private final String expected;
    private final Function<StudyMetadata, String> getter;

    PatternRule(String requirementId, String field, String regex, String expected,
                Function<StudyMetadata, String> getter) {
        this.requirementId = requirementId;
        this.field = field;
        this.pattern = Pattern.compile(regex);
        this.expected = expected;
        this.getter = getter;
    }

    @Override
    public String requirementId() {
        return requirementId;
    }

    @Override
    public Optional<Violation> check(StudyMetadata record) {
        String value = getter.apply(record);
        if (value == null || pattern.matcher(value).matches()) {
            return Optional.empty();
        }
        return Optional.of(new Violation(requirementId, field,
                field + " must be " + expected + ", got \"" + value + "\""));
    }
}
