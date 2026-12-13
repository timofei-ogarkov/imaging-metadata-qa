package imq.unit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps the traceability chain honest: requirements, acceptance scenarios and
 * TRACEABILITY.csv must list the same REQ IDs, and every automated test named
 * in the matrix must exist. A requirement without a scenario, or a matrix row
 * pointing at a deleted test, fails the build.
 */
@DisplayName("Traceability: REQUIREMENTS.md <-> features <-> TRACEABILITY.csv")
class TraceabilityTest {

    private static final Pattern REQ_ID = Pattern.compile("REQ-\\d{2}");
    private static final Set<String> EXPECTED = new TreeSet<>(List.of(
            "REQ-01", "REQ-02", "REQ-03", "REQ-04", "REQ-05",
            "REQ-06", "REQ-07", "REQ-08", "REQ-09", "REQ-10"));

    private static List<List<String>> matrix;

    @BeforeAll
    static void readMatrix() throws IOException {
        List<String> lines = Files.readAllLines(Path.of("docs", "TRACEABILITY.csv"));
        matrix = new ArrayList<>();
        for (String line : lines.subList(1, lines.size())) {
            if (!line.isBlank()) {
                matrix.add(parseCsvLine(line));
            }
        }
    }

    @Test
    void requirementsDocumentDefinesExactlyTenRequirements() throws IOException {
        Set<String> ids = new TreeSet<>();
        for (String line : Files.readAllLines(Path.of("docs", "REQUIREMENTS.md"))) {
            Matcher m = Pattern.compile("^\\| (REQ-\\d{2}) \\|").matcher(line);
            if (m.find()) {
                ids.add(m.group(1));
            }
        }
        assertEquals(EXPECTED, ids);
    }

    @Test
    void everyRequirementHasExactlyOneTaggedScenario() throws IOException {
        List<String> tags = new ArrayList<>();
        try (Stream<Path> files = Files.list(Path.of("src", "test", "resources", "features"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".feature")).toList()) {
                for (String line : Files.readAllLines(f)) {
                    Matcher m = Pattern.compile("@(REQ-\\d{2})").matcher(line);
                    while (m.find()) {
                        tags.add(m.group(1));
                    }
                }
            }
        }
        assertEquals(EXPECTED.size(), tags.size(), "one @REQ tag per scenario: " + tags);
        assertEquals(EXPECTED, new TreeSet<>(tags));
    }

    @Test
    void matrixHasOneRowPerRequirement() {
        List<String> ids = matrix.stream().map(row -> row.get(0)).toList();
        assertEquals(EXPECTED.size(), ids.size(), "rows: " + ids);
        assertEquals(EXPECTED, new TreeSet<>(ids));
    }

    @Test
    void everyRowNamesItsScenarioAndAtLeastOneExistingAutomatedTest() throws ClassNotFoundException {
        for (List<String> row : matrix) {
            String id = row.get(0);
            assertTrue(row.get(2).contains("@" + id), id + " acceptance column must name @" + id);
            List<String> tests = Arrays.stream(row.get(3).split(";")).map(String::strip).toList();
            assertTrue(!tests.isEmpty() && !tests.get(0).isEmpty(), id + " has no automated tests");
            for (String ref : tests) {
                assertTestExists(id, ref);
            }
            assertTrue(row.get(5).startsWith("Covered"), id + " status: " + row.get(5));
        }
    }

    private static void assertTestExists(String id, String ref) throws ClassNotFoundException {
        String[] parts = ref.split("#");
        assertEquals(2, parts.length, id + ": expected Class#method, got " + ref);
        Class<?> type = null;
        for (String pkg : List.of("imq.unit.", "imq.regression.")) {
            try {
                type = Class.forName(pkg + parts[0]);
                break;
            } catch (ClassNotFoundException ignored) {
                // try the next test package
            }
        }
        if (type == null) {
            throw new ClassNotFoundException(id + ": test class not found: " + parts[0]);
        }
        boolean found = Arrays.stream(type.getDeclaredMethods()).map(Method::getName).anyMatch(parts[1]::equals);
        assertTrue(found, id + ": test method not found: " + ref);
    }

    /** Splits one CSV line; handles double-quoted cells that contain commas. */
    static List<String> parseCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (char c : line.toCharArray()) {
            if (c == '"') {
                quoted = !quoted;
            } else if (c == ',' && !quoted) {
                cells.add(cell.toString());
                cell.setLength(0);
            } else {
                cell.append(c);
            }
        }
        cells.add(cell.toString());
        return cells;
    }
}
