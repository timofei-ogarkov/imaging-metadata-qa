package imq.support;

import imq.model.StudyMetadata;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Builds synthetic records for tests: starts valid, then each setter breaks one field. */
public final class RecordBuilder {

    /** "Today" for every test that depends on the date. */
    public static final LocalDate TODAY = LocalDate.of(2025, 6, 15);
    public static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2025-06-15T10:00:00Z"), ZoneOffset.UTC);

    private String studyId = "STU-000123";
    private String patientRef = "P-0042";
    private String modality = "CT";
    private String studyDate = "2021-03-04";
    private Integer sliceCount = 250;
    private BigDecimal pixelSpacingMm = new BigDecimal("0.75");
    private String operatorId = "OP-007";
    private String checksum = "0a1b2c3d";

    private RecordBuilder() {
    }

    public static RecordBuilder valid() {
        return new RecordBuilder();
    }

    public RecordBuilder studyId(String v) { studyId = v; return this; }
    public RecordBuilder patientRef(String v) { patientRef = v; return this; }
    public RecordBuilder modality(String v) { modality = v; return this; }
    public RecordBuilder studyDate(String v) { studyDate = v; return this; }
    public RecordBuilder studyDate(LocalDate v) { studyDate = v.toString(); return this; }
    public RecordBuilder sliceCount(Integer v) { sliceCount = v; return this; }
    public RecordBuilder pixelSpacingMm(String v) { pixelSpacingMm = new BigDecimal(v); return this; }
    public RecordBuilder operatorId(String v) { operatorId = v; return this; }
    public RecordBuilder checksum(String v) { checksum = v; return this; }

    public StudyMetadata build() {
        return new StudyMetadata(studyId, patientRef, modality, studyDate, sliceCount,
                pixelSpacingMm, operatorId, checksum);
    }
}
