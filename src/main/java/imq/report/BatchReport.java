package imq.report;

import java.util.List;

/**
 * Result of one validation run (REQ-10).
 *
 * @param total   number of records read
 * @param passed  records with no violations
 * @param failed  records with at least one violation
 * @param records one entry per record, in input order
 */
public record BatchReport(int total, int passed, int failed, List<RecordResult> records) {

    public BatchReport {
        records = List.copyOf(records);
    }

    public static BatchReport of(List<RecordResult> records) {
        int passed = (int) records.stream().filter(r -> r.status() == Status.PASS).count();
        return new BatchReport(records.size(), passed, records.size() - passed, records);
    }

    /** Exit code required by REQ-10: 0 when everything passed, 1 when anything failed. */
    public int exitCode() {
        return failed == 0 ? 0 : 1;
    }
}
