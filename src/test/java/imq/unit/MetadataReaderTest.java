package imq.unit;

import imq.io.MetadataReader;
import imq.io.ParsedRecord;
import imq.validator.Violation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Functional tests for reading input (REQ-09 structure, REQ-10 file/folder input). */
class MetadataReaderTest {

    private static final String VALID = """
            {"studyId":"STU-000123","patientRef":"P-0042","modality":"CT","studyDate":"2021-03-04",
             "sliceCount":250,"pixelSpacingMm":0.75,"operatorId":"OP-007","checksum":"0a1b2c3d"}""";

    @TempDir
    Path dir;

    private final MetadataReader reader = new MetadataReader();

    private List<ParsedRecord> readText(String json) throws IOException {
        Path file = dir.resolve("input.json");
        Files.writeString(file, json);
        return reader.read(file);
    }

    private static List<String> fields(ParsedRecord record) {
        return record.structureViolations().stream().map(Violation::field).toList();
    }

    @Test
    void wellFormedRecordHasNoStructureProblems() throws IOException {
        List<ParsedRecord> records = readText(VALID);
        assertEquals(1, records.size());
        assertTrue(records.get(0).structureViolations().isEmpty());
    }

    @Test
    void missingFieldIsReportedAsReq09() throws IOException {
        ParsedRecord record = readText(VALID.replace("\"operatorId\":\"OP-007\",", "")).get(0);
        assertEquals(List.of("operatorId"), fields(record));
        assertEquals("REQ-09", record.structureViolations().get(0).requirementId());
    }

    @Test
    void sliceCountAsStringIsWrongType() throws IOException {
        ParsedRecord record = readText(VALID.replace("\"sliceCount\":250", "\"sliceCount\":\"250\"")).get(0);
        assertEquals(List.of("sliceCount"), fields(record));
    }

    @Test
    void fractionalSliceCountIsWrongType() throws IOException {
        ParsedRecord record = readText(VALID.replace("\"sliceCount\":250", "\"sliceCount\":250.5")).get(0);
        assertEquals(List.of("sliceCount"), fields(record));
    }

    @Test
    void brokenJsonBecomesOneFailedRecordInsteadOfACrash() throws IOException {
        List<ParsedRecord> records = readText("{\"studyId\": ");
        assertEquals(1, records.size());
        assertNull(records.get(0).metadata());
        assertEquals("REQ-09", records.get(0).structureViolations().get(0).requirementId());
    }

    @Test
    void arrayFileGivesOneRecordPerElementWithIndexedSource() throws IOException {
        List<ParsedRecord> records = readText("[" + VALID + "," + VALID + "]");
        assertEquals(List.of("input.json[0]", "input.json[1]"),
                records.stream().map(ParsedRecord::source).toList());
    }

    @Test
    void folderIsReadInNameOrderAndSkipsNonJsonFiles() throws IOException {
        Files.writeString(dir.resolve("b.json"), VALID);
        Files.writeString(dir.resolve("a.json"), VALID);
        Files.writeString(dir.resolve("notes.txt"), "not a record");
        List<String> sources = reader.read(dir).stream().map(ParsedRecord::source).toList();
        assertEquals(List.of("a.json", "b.json"), sources);
    }

    @Test
    void missingInputPathIsAnError() {
        assertThrows(NoSuchFileException.class, () -> reader.read(dir.resolve("nope")));
    }
}
