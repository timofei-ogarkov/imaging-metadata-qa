package imq.acceptance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import imq.cli.CliRunner;
import imq.samples.SampleGenerator;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Black-box steps: every scenario writes JSON to disk and runs the real CLI
 * command, then checks the console output, exit code and JSON report.
 */
public class ValidationSteps {

    private final ObjectMapper mapper = new ObjectMapper();

    private Path workDir;
    private Clock clock = Clock.systemDefaultZone();
    private ObjectNode record;
    private Path input;
    private Path reportFile;
    private CliRunner.Result result;

    @Before
    public void createWorkDir() throws IOException {
        workDir = Files.createTempDirectory("imq-acceptance");
        reportFile = workDir.resolve("report.json");
    }

    @After
    public void deleteWorkDir() throws IOException {
        try (Stream<Path> files = Files.walk(workDir)) {
            files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    @Given("today is {string}")
    public void todayIs(String date) {
        clock = Clock.fixed(LocalDate.parse(date).atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    }

    @Given("a valid study record")
    public void aValidStudyRecord() {
        record = new SampleGenerator(SampleGenerator.DEFAULT_SEED).validRecord();
    }

    @And("its {string} is {string}")
    public void itsTextFieldIs(String field, String value) {
        record.put(field, value);
    }

    @And("its {string} is the number {bigdecimal}")
    public void itsNumberFieldIs(String field, BigDecimal value) {
        record.put(field, value);
    }

    @And("its {string} is missing")
    public void itsFieldIsMissing(String field) {
        record.remove(field);
    }

    @Given("the sample folder generated with seed {long}")
    public void theSampleFolder(long seed) throws IOException {
        input = workDir.resolve("samples");
        new SampleGenerator(seed).writeSampleSet(input);
    }

    @When("I validate the record")
    public void iValidateTheRecord() throws IOException {
        input = workDir.resolve("record.json");
        Files.writeString(input, mapper.writeValueAsString(record));
        runValidate();
    }

    @When("I validate the folder")
    public void iValidateTheFolder() {
        runValidate();
    }

    private void runValidate() {
        result = CliRunner.run(clock, "validate", input.toString(), "--report", reportFile.toString());
    }

    @Then("the record passes")
    public void theRecordPasses() {
        assertEquals(0, result.exitCode(), result.out());
        assertTrue(result.out().startsWith("PASS"), result.out());
    }

    @Then("the record fails with {string}")
    public void theRecordFailsWith(String requirementId) {
        assertEquals(1, result.exitCode(), result.out());
        assertTrue(result.out().startsWith("FAIL"), result.out());
        assertTrue(result.out().contains("      " + requirementId + " "), result.out());
    }

    @And("the violation mentions {string}")
    public void theViolationMentions(String text) {
        assertTrue(result.out().contains(text), result.out());
    }

    @Then("the summary is total {int}, passed {int}, failed {int}")
    public void theSummaryIs(int total, int passed, int failed) throws IOException {
        String expected = "Summary: total=" + total + " passed=" + passed + " failed=" + failed;
        assertTrue(result.out().contains(expected), result.out());
        JsonNode json = mapper.readTree(reportFile.toFile());
        assertEquals(total, json.get("total").asInt());
        assertEquals(passed, json.get("passed").asInt());
        assertEquals(failed, json.get("failed").asInt());
    }

    @And("every failed record lists at least one requirement ID")
    public void everyFailedRecordListsARequirement() throws IOException {
        JsonNode records = mapper.readTree(reportFile.toFile()).get("records");
        for (JsonNode r : records) {
            if ("FAIL".equals(r.get("status").asText())) {
                assertFalse(r.get("violations").isEmpty(), r.toString());
                for (JsonNode v : r.get("violations")) {
                    assertTrue(v.get("requirementId").asText().matches("REQ-\\d{2}"), v.toString());
                }
            }
        }
    }

    @And("the exit code is {int}")
    public void theExitCodeIs(int code) {
        assertEquals(code, result.exitCode(), result.out());
    }
}
