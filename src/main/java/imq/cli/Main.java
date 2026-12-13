package imq.cli;

import imq.io.MetadataReader;
import imq.report.BatchReport;
import imq.report.ConsoleReportWriter;
import imq.report.JsonReportWriter;
import imq.samples.SampleGenerator;
import imq.validator.BatchValidator;
import imq.validator.MetadataValidator;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Clock;

/**
 * Command-line entry point.
 *
 * <pre>
 * imq validate &lt;file-or-folder&gt; [--report &lt;path&gt;]
 * imq generate &lt;folder&gt; [--seed &lt;n&gt;]
 * </pre>
 *
 * Exit codes (REQ-10): 0 all records passed, 1 at least one record failed, 2 usage or I/O error.
 */
public final class Main {

    public static final int EXIT_OK = 0;
    public static final int EXIT_FAILED_RECORDS = 1;
    public static final int EXIT_USAGE = 2;

    static final String DEFAULT_REPORT = "imq-report.json";

    static final String USAGE = """
            Usage:
              java -jar imq.jar validate <file-or-folder> [--report <path>]
              java -jar imq.jar generate <folder> [--seed <n>]

            validate  checks every record and prints PASS/FAIL per record and a summary.
                      Also writes a JSON report (default: imq-report.json).
                      Exit code: 0 all passed, 1 at least one failed, 2 usage error.
            generate  writes the synthetic sample set (1 valid + 8 invalid files).
                      The same seed always produces the same files (default seed: 42).""";

    private final Clock clock;
    private final PrintStream out;
    private final PrintStream err;

    Main(Clock clock, PrintStream out, PrintStream err) {
        this.clock = clock;
        this.out = out;
        this.err = err;
    }

    public static void main(String[] args) {
        int code = new Main(Clock.systemDefaultZone(), System.out, System.err).run(args);
        System.exit(code);
    }

    int run(String... args) {
        if (args.length == 0) {
            err.println(USAGE);
            return EXIT_USAGE;
        }
        return switch (args[0]) {
            case "validate" -> validate(args);
            case "generate" -> generate(args);
            case "-h", "--help", "help" -> {
                out.println(USAGE);
                yield EXIT_OK;
            }
            default -> usageError("unknown command: " + args[0]);
        };
    }

    private int validate(String[] args) {
        if (args.length != 2 && !(args.length == 4 && "--report".equals(args[2]))) {
            return usageError("validate takes one path and an optional --report <path>");
        }
        Path input = Path.of(args[1]);
        Path reportPath = Path.of(args.length == 4 ? args[3] : DEFAULT_REPORT);
        try {
            BatchReport report = new BatchValidator(new MetadataReader(), new MetadataValidator(clock)).validate(input);
            new ConsoleReportWriter().write(report, out);
            new JsonReportWriter().write(report, reportPath);
            out.println("JSON report: " + reportPath);
            return report.exitCode();
        } catch (NoSuchFileException e) {
            err.println("error: input not found: " + e.getMessage());
            return EXIT_USAGE;
        } catch (IOException e) {
            err.println("error: " + e.getMessage());
            return EXIT_USAGE;
        }
    }

    private int generate(String[] args) {
        if (args.length != 2 && !(args.length == 4 && "--seed".equals(args[2]))) {
            return usageError("generate takes one folder and an optional --seed <n>");
        }
        long seed = SampleGenerator.DEFAULT_SEED;
        if (args.length == 4) {
            try {
                seed = Long.parseLong(args[3]);
            } catch (NumberFormatException e) {
                return usageError("seed must be a whole number, got " + args[3]);
            }
        }
        try {
            int count = new SampleGenerator(seed).writeSampleSet(Path.of(args[1]));
            out.printf("Wrote %d sample files to %s (seed %d)%n", count, args[1], seed);
            return EXIT_OK;
        } catch (IOException e) {
            err.println("error: " + e.getMessage());
            return EXIT_USAGE;
        }
    }

    private int usageError(String message) {
        err.println("error: " + message);
        err.println(USAGE);
        return EXIT_USAGE;
    }
}
