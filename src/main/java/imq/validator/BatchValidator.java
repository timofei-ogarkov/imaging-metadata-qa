package imq.validator;

import imq.io.MetadataReader;
import imq.io.ParsedRecord;
import imq.report.BatchReport;
import imq.report.RecordResult;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads a file or folder and validates every record in it. */
public final class BatchValidator {

    private final MetadataReader reader;
    private final MetadataValidator validator;

    public BatchValidator(MetadataReader reader, MetadataValidator validator) {
        this.reader = reader;
        this.validator = validator;
    }

    public BatchReport validate(Path input) throws IOException {
        List<RecordResult> results = new ArrayList<>();
        for (ParsedRecord parsed : reader.read(input)) {
            List<Violation> violations = new ArrayList<>(parsed.structureViolations());
            String studyId = null;
            if (parsed.metadata() != null) {
                violations.addAll(validator.validate(parsed.metadata()));
                studyId = parsed.metadata().studyId();
            }
            violations.sort((a, b) -> a.requirementId().compareTo(b.requirementId()));
            results.add(RecordResult.of(parsed.source(), studyId, violations));
        }
        return BatchReport.of(results);
    }
}
