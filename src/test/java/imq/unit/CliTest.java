package imq.unit;

import imq.cli.CliRunner;
import imq.cli.CliRunner.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Functional tests for the command line (REQ-10 exit codes and reports). */
class CliTest {

    @TempDir
    Path dir;

    @Test
    void validFileExitsWithZero() throws IOException {
        Path samples = dir.resolve("samples");
        CliRunner.run("generate", samples.toString());
        Result result = CliRunner.run("validate", samples.resolve("valid.json").toString(),
                "--report", dir.resolve("r.json").toString());
        assertEquals(0, result.exitCode(), result.out());
        assertTrue(result.out().contains("Summary: total=1 passed=1 failed=0"), result.out());
    }

    @Test
    void invalidFileExitsWithOneAndNamesTheRequirement() throws IOException {
        Path samples = dir.resolve("samples");
        CliRunner.run("generate", samples.toString());
        Result result = CliRunner.run("validate", samples.resolve("invalid_slice_count.json").toString(),
                "--report", dir.resolve("r.json").toString());
        assertEquals(1, result.exitCode());
        assertTrue(result.out().contains("REQ-05"), result.out());
    }

    @Test
    void jsonReportContainsTheSummary() throws IOException {
        Path samples = dir.resolve("samples");
        CliRunner.run("generate", samples.toString());
        Path report = dir.resolve("out/report.json");
        CliRunner.run("validate", samples.resolve("valid.json").toString(), "--report", report.toString());
        String json = Files.readString(report);
        assertTrue(json.contains("\"total\" : 1") && json.contains("\"passed\" : 1"), json);
    }

    @Test
    void missingInputExitsWithTwo() {
        Result result = CliRunner.run("validate", dir.resolve("nope").toString());
        assertEquals(2, result.exitCode());
        assertTrue(result.err().contains("input not found"), result.err());
    }

    @Test
    void unknownCommandExitsWithTwo() {
        assertEquals(2, CliRunner.run("check", "samples").exitCode());
    }

    @Test
    void sameSeedGivesIdenticalFiles() throws IOException {
        CliRunner.run("generate", dir.resolve("one").toString(), "--seed", "7");
        CliRunner.run("generate", dir.resolve("two").toString(), "--seed", "7");
        for (String name : new String[]{"valid.json", "invalid_checksum.json"}) {
            assertEquals(Files.readString(dir.resolve("one").resolve(name)),
                    Files.readString(dir.resolve("two").resolve(name)));
        }
    }
}
