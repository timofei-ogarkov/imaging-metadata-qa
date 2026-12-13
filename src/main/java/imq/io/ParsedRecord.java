package imq.io;

import imq.model.StudyMetadata;
import imq.validator.Violation;

import java.util.List;

/**
 * A record as read from disk, before the field rules run.
 *
 * @param source               where the record came from, for example {@code batch.json[2]}
 * @param metadata             the values that could be read; null when the record could not be read at all
 * @param structureViolations  REQ-09 problems found while reading
 */
public record ParsedRecord(String source, StudyMetadata metadata, List<Violation> structureViolations) {

    public ParsedRecord {
        structureViolations = List.copyOf(structureViolations);
    }
}
