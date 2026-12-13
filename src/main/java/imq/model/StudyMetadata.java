package imq.model;

import java.math.BigDecimal;

/**
 * One synthetic study metadata record, as read from JSON.
 *
 * <p>Values are kept close to the raw input so the validator can report exactly
 * what was wrong. A {@code null} field means the field was missing or had the
 * wrong JSON type; the reader reports that under REQ-09.
 */
public record StudyMetadata(
        String studyId,
        String patientRef,
        String modality,
        String studyDate,
        Integer sliceCount,
        BigDecimal pixelSpacingMm,
        String operatorId,
        String checksum) {
}
