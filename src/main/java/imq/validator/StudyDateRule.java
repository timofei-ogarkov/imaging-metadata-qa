package imq.validator;

import imq.model.StudyMetadata;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/** REQ-04: studyDate is an ISO-8601 date, not before 2000-01-01 and not in the future. */
final class StudyDateRule implements ValidationRule {

    static final LocalDate EARLIEST = LocalDate.of(2000, 1, 1);

    private final Clock clock;

    StudyDateRule(Clock clock) {
        this.clock = clock;
    }

    @Override
    public String requirementId() {
        return "REQ-04";
    }

    @Override
    public Optional<Violation> check(StudyMetadata record) {
        String value = record.studyDate();
        if (value == null) {
            return Optional.empty();
        }
        LocalDate date;
        try {
            date = LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return Optional.of(violation("studyDate must be an ISO-8601 date (YYYY-MM-DD), got \"" + value + "\""));
        }
        if (date.isBefore(EARLIEST)) {
            return Optional.of(violation("studyDate must not be before " + EARLIEST + ", got " + value));
        }
        LocalDate today = LocalDate.now(clock);
        if (date.isAfter(today)) {
            return Optional.of(violation("studyDate must not be in the future (today is " + today + "), got " + value));
        }
        return Optional.empty();
    }

    private static Violation violation(String message) {
        return new Violation("REQ-04", "studyDate", message);
    }
}
