package imq.io;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import imq.model.StudyMetadata;
import imq.validator.Violation;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Reads records from a JSON file or a folder of JSON files (REQ-10) and checks
 * their structure (REQ-09). Bad input becomes a REQ-09 violation, never an exception.
 */
public final class MetadataReader {

    static final String REQ = "REQ-09";

    private static final List<String> TEXT_FIELDS =
            List.of("studyId", "patientRef", "modality", "studyDate", "operatorId", "checksum");

    /** Reads decimals exactly (no binary floating point), so 0.1 stays 0.1. */
    private final ObjectMapper mapper = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    /**
     * Reads every record under {@code input}.
     *
     * @throws NoSuchFileException when {@code input} does not exist
     * @throws IOException         when a folder cannot be listed
     */
    public List<ParsedRecord> read(Path input) throws IOException {
        if (!Files.exists(input)) {
            throw new NoSuchFileException(input.toString());
        }
        if (!Files.isDirectory(input)) {
            return readFile(input, input.getFileName().toString());
        }
        List<Path> files;
        try (Stream<Path> listing = Files.list(input)) {
            files = listing
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }
        List<ParsedRecord> records = new ArrayList<>();
        for (Path file : files) {
            records.addAll(readFile(file, file.getFileName().toString()));
        }
        return records;
    }

    private List<ParsedRecord> readFile(Path file, String name) {
        JsonNode root;
        try {
            root = mapper.readTree(file.toFile());
        } catch (JsonProcessingException e) {
            return List.of(unreadable(name, "file is not valid JSON: " + e.getOriginalMessage()));
        } catch (IOException e) {
            return List.of(unreadable(name, "file could not be read: " + e.getMessage()));
        }
        if (root == null || root.isMissingNode()) {
            return List.of(unreadable(name, "file is empty"));
        }
        if (root.isArray()) {
            List<ParsedRecord> records = new ArrayList<>();
            for (int i = 0; i < root.size(); i++) {
                records.add(toRecord(name + "[" + i + "]", root.get(i)));
            }
            return records;
        }
        return List.of(toRecord(name, root));
    }

    /** Converts one JSON value into a record, collecting REQ-09 problems. */
    ParsedRecord toRecord(String source, JsonNode node) {
        if (!node.isObject()) {
            return unreadable(source, "record must be a JSON object, got " + node.getNodeType().name().toLowerCase());
        }
        List<Violation> problems = new ArrayList<>();
        String[] text = new String[TEXT_FIELDS.size()];
        for (int i = 0; i < TEXT_FIELDS.size(); i++) {
            String field = TEXT_FIELDS.get(i);
            JsonNode value = node.get(field);
            if (checkPresent(field, value, problems)) {
                if (value.isTextual()) {
                    text[i] = value.asText();
                } else {
                    problems.add(wrongType(field, "a string", value));
                }
            }
        }

        Integer sliceCount = null;
        JsonNode slices = node.get("sliceCount");
        if (checkPresent("sliceCount", slices, problems)) {
            if (slices.isIntegralNumber() && slices.canConvertToInt()) {
                sliceCount = slices.intValue();
            } else {
                problems.add(wrongType("sliceCount", "an integer", slices));
            }
        }

        BigDecimal pixelSpacing = null;
        JsonNode spacing = node.get("pixelSpacingMm");
        if (checkPresent("pixelSpacingMm", spacing, problems)) {
            if (spacing.isNumber()) {
                pixelSpacing = spacing.decimalValue();
            } else {
                problems.add(wrongType("pixelSpacingMm", "a number", spacing));
            }
        }

        StudyMetadata metadata = new StudyMetadata(
                text[0], text[1], text[2], text[3], sliceCount, pixelSpacing, text[4], text[5]);
        return new ParsedRecord(source, metadata, problems);
    }

    private static boolean checkPresent(String field, JsonNode value, List<Violation> problems) {
        if (value == null || value.isNull()) {
            problems.add(new Violation(REQ, field, field + " is missing"));
            return false;
        }
        return true;
    }

    private static Violation wrongType(String field, String expected, JsonNode value) {
        return new Violation(REQ, field, field + " must be " + expected + ", got " + value);
    }

    private static ParsedRecord unreadable(String source, String message) {
        return new ParsedRecord(source, null, List.of(new Violation(REQ, null, message)));
    }
}
