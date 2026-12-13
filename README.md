# imaging-metadata-qa

A Java validator and command-line tool for **synthetic imaging study metadata**,
built to practise verification and validation: written requirements, acceptance
tests in Gherkin, functional and regression suites, manual test cases, defect
reports and a traceability matrix that the build checks.

All data is synthetic and generated from a fixed seed. The record format is
invented for this project; it is not DICOM.

## Problem

Imaging studies travel between systems with a small set of metadata: an ID, the
modality, a date, slice count, pixel spacing and so on. One bad value (a date in
the future, a spacing typed in the wrong unit) can quietly break everything
downstream. The question this project answers is not only "does the validator
work?" but "how do we *show* that every requirement is tested, and keep it that
way as the code changes?"

## What it does

- Checks each record against 10 numbered requirements ([docs/REQUIREMENTS.md](docs/REQUIREMENTS.md)):
  8 field rules (REQ-01..REQ-08), record structure (REQ-09) and the batch report (REQ-10).
- Reads one JSON file (an object or an array of objects) or a folder of `*.json` files.
- Prints PASS/FAIL per record with every violation prefixed by its REQ ID, then a summary.
- Writes the same result as a JSON report.
- Exits with `0` when all records pass, `1` when any record fails, `2` on a usage error,
  so it can gate a pipeline.
- Generates the sample set from a seed: `samples/` is exactly what seed 42 produces.

```
$ java -jar target/imq.jar validate samples/
FAIL  invalid_checksum.json  (STU-090625)
      REQ-08 checksum must be 8 hexadecimal characters, got "0b22b09z"
...
FAIL  invalid_study_date.json  (STU-412737)
      REQ-04 studyDate must not be in the future (today is 2026-12-13), got 2099-02-08
...
PASS  valid.json  (STU-431130)
Summary: total=9 passed=1 failed=8
JSON report: imq-report.json
$ echo $?
1
```

## Architecture

Plain Java 21 library plus a CLI. No framework; the only runtime dependency is Jackson.

```
             java -jar imq.jar validate <path> [--report <file>]
                                  |
                           cli/Main  (args, exit codes 0/1/2)
                                  |
                      validator/BatchValidator
                     /                         \
        io/MetadataReader                 validator/MetadataValidator
        file | folder -> records          runs 8 ValidationRules, one per REQ
        REQ-09 structure checks           REQ-01..REQ-08 (REQ-04 uses an injected Clock)
                     \                         /
                      report/BatchReport (total / passed / failed)
                     /                         \
         ConsoleReportWriter              JsonReportWriter

  samples/SampleGenerator(seed) -> 1 valid + 8 invalid records (one per field rule)
```

```
src/main/java/imq/   model/ validator/ io/ report/ samples/ cli/
src/test/java/imq/   unit/ (functional)  regression/  acceptance/ (Cucumber glue)  support/
src/test/resources/  features/*.feature  manual/ (inputs for manual tests)
docs/                REQUIREMENTS.md  TRACEABILITY.csv  MANUAL_TESTS.md  DEFECTS.md
```

## Quickstart

Needs JDK 21. The Maven wrapper downloads Maven on first run; after that it
works offline.

```bash
./mvnw verify                                  # build + all tests (Windows: mvnw.cmd verify)
java -jar target/imq.jar validate samples/     # 1 passed, 8 failed, exit code 1
```

More commands:

```bash
java -jar target/imq.jar validate samples/valid.json                 # one file, exit code 0
java -jar target/imq.jar validate samples/ --report target/report.json
java -jar target/imq.jar generate target/regen --seed 42             # rebuild the sample set
```

## Tests

`./mvnw verify` runs **66 automated tests** in three layers, plus a traceability check:

| Layer | Where | Count | What it shows |
|---|---|---|---|
| Acceptance (Cucumber) | `src/test/resources/features/`, tags `@REQ-01`..`@REQ-10` | 10 scenarios | Each requirement works end to end through the real CLI: JSON on disk in, console output, JSON report and exit code out. |
| Functional (JUnit 5) | `src/test/java/imq/unit/` | 41 | Each rule in isolation, with both sides of every boundary (sliceCount 0/1/5000/5001, pixelSpacingMm 0.09/0.1/10.0/10.01, dates 1999-12-31/2000-01-01), reader structure checks and CLI exit codes. |
| Regression (JUnit 5) | `src/test/java/imq/regression/` | 11 | Pins the two fixed defects in [docs/DEFECTS.md](docs/DEFECTS.md) so they cannot come back. |
| Traceability | `unit/TraceabilityTest` | 4 | Fails the build if REQUIREMENTS.md, the `@REQ` tags and TRACEABILITY.csv disagree, or if the matrix names a test that does not exist. |

Run one layer or one requirement:

```bash
./mvnw test -Dtest='imq.unit.*Test'                       # functional
./mvnw test -Dtest='imq.regression.*Test'                 # regression
./mvnw test -Dtest=RunAcceptanceTest                      # acceptance
./mvnw test -Dtest=RunAcceptanceTest -Dcucumber.filter.tags=@REQ-04
```

The Cucumber HTML report is written to `target/cucumber-report/cucumber.html`;
CI uploads it as the `cucumber-report` artifact.

Manual test cases MT-01..MT-08 (CLI runs with expected output, and the run log
that found both defects) are in [docs/MANUAL_TESTS.md](docs/MANUAL_TESTS.md).

## Limitations

- The record format is invented and much smaller than real imaging metadata; this is not a DICOM parser.
- REQ-08 checks the checksum format only, not that it matches the record content.
- No duplicate-ID check across records, and no schema versioning.
- "Today" for REQ-04 is the machine's local date, so a record dated today can
  pass on one machine and fail on another across a date line.
- Folder input is not recursive.

## AI-assisted workflow

Built with AI assistance (Claude). The requirements, test design, defect
reports and every test were reviewed by hand; the two defects were seeded on
purpose to practise the find → report → fix → regression-test cycle, as
described in [docs/DEFECTS.md](docs/DEFECTS.md).

## License

[MIT](LICENSE)
