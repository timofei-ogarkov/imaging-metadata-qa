package imq.report;

import imq.validator.Violation;

import java.io.PrintStream;

/** Prints a batch report for people to read (REQ-10). */
public final class ConsoleReportWriter {

    public void write(BatchReport report, PrintStream out) {
        for (RecordResult r : report.records()) {
            String id = r.studyId() == null ? "-" : r.studyId();
            out.printf("%s  %s  (%s)%n", r.status(), r.source(), id);
            for (Violation v : r.violations()) {
                out.println("      " + v);
            }
        }
        out.printf("Summary: total=%d passed=%d failed=%d%n", report.total(), report.passed(), report.failed());
    }
}
