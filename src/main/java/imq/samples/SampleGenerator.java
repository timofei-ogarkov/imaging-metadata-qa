package imq.samples;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Generates synthetic sample records from a fixed seed, so the same seed always
 * gives byte-for-byte the same files. Nothing here describes a real person or study.
 *
 * <p>The sample set is one valid record plus one invalid record per field rule
 * (REQ-01..REQ-08). Each invalid record breaks exactly one rule.
 */
public final class SampleGenerator {

    public static final long DEFAULT_SEED = 42L;

    private static final String[] MODALITIES = {"CT", "MR", "PET", "XR"};
    private static final LocalDate FIRST_DATE = LocalDate.of(2005, 1, 1);
    private static final int DATE_RANGE_DAYS = 365 * 19;

    private final Random random;
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public SampleGenerator(long seed) {
        this.random = new Random(seed);
    }

    /** A record that passes every rule. */
    public ObjectNode validRecord() {
        ObjectNode n = mapper.createObjectNode();
        n.put("studyId", String.format("STU-%06d", random.nextInt(1_000_000)));
        n.put("patientRef", String.format("P-%04d", random.nextInt(10_000)));
        n.put("modality", MODALITIES[random.nextInt(MODALITIES.length)]);
        n.put("studyDate", FIRST_DATE.plusDays(random.nextInt(DATE_RANGE_DAYS)).toString());
        n.put("sliceCount", 20 + random.nextInt(1181));
        n.put("pixelSpacingMm", BigDecimal.valueOf(40 + random.nextInt(61), 2).setScale(2, RoundingMode.UNNECESSARY));
        n.put("operatorId", String.format("OP-%03d", random.nextInt(1000)));
        n.put("checksum", String.format("%08x", random.nextInt()));
        return n;
    }

    /** The sample files by name, in a stable order. */
    public Map<String, ObjectNode> sampleSet() {
        Map<String, ObjectNode> files = new LinkedHashMap<>();
        files.put("valid.json", validRecord());
        files.put("invalid_study_id.json", with("studyId", "STU-" + digits(5)));             // REQ-01
        files.put("invalid_patient_ref.json", with("patientRef", "PT-" + digits(4)));        // REQ-02
        files.put("invalid_modality.json", with("modality", "US"));                          // REQ-03
        files.put("invalid_study_date.json", with("studyDate", "2099-" + futureMonthDay())); // REQ-04
        files.put("invalid_slice_count.json", with("sliceCount", 5001));                     // REQ-05
        files.put("invalid_pixel_spacing.json", with("pixelSpacingMm", new BigDecimal("0.05"))); // REQ-06
        files.put("invalid_operator_id.json", with("operatorId", "OP-" + digits(2)));        // REQ-07
        files.put("invalid_checksum.json", with("checksum", String.format("%07x", random.nextInt(0x1000000)) + "z")); // REQ-08
        return files;
    }

    /** Writes the sample set into {@code folder}. Returns the number of files written. */
    public int writeSampleSet(Path folder) throws IOException {
        Files.createDirectories(folder);
        Map<String, ObjectNode> files = sampleSet();
        for (Map.Entry<String, ObjectNode> e : files.entrySet()) {
            Files.writeString(folder.resolve(e.getKey()), toJson(e.getValue()));
        }
        return files.size();
    }

    public String toJson(ObjectNode node) throws IOException {
        return mapper.writeValueAsString(node).replace("\r\n", "\n") + "\n";
    }

    private ObjectNode with(String field, String value) {
        ObjectNode n = validRecord();
        n.put(field, value);
        return n;
    }

    private ObjectNode with(String field, int value) {
        ObjectNode n = validRecord();
        n.put(field, value);
        return n;
    }

    private ObjectNode with(String field, BigDecimal value) {
        ObjectNode n = validRecord();
        n.put(field, value);
        return n;
    }

    private String digits(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private String futureMonthDay() {
        return String.format("%02d-%02d", 1 + random.nextInt(12), 1 + random.nextInt(28));
    }
}
