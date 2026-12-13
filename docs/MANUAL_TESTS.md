# Manual test cases

Eight CLI runs a person does by hand before a release. They check what the
automated suites cannot see well: what the output looks like to a user, exit
codes in a real shell, and files on disk.

**Setup (once):** `./mvnw -q package -DskipTests` builds `target/imq.jar`.
Run every command from the repository root. Check the exit code with
`echo $?` (macOS/Linux) or `echo $LASTEXITCODE` (PowerShell).

---

### MT-01: validate the whole sample folder

- **Requirements:** REQ-01..REQ-08, REQ-10
- **Command:** `java -jar target/imq.jar validate samples/`
- **Expected:** 9 records; `valid.json` is PASS; each of the 8 `invalid_*.json` files is FAIL with exactly one violation, and that violation's code matches the file name (for example `invalid_slice_count.json` → REQ-05). Last lines:
  ```
  Summary: total=9 passed=1 failed=8
  JSON report: imq-report.json
  ```
  Exit code `1`.

### MT-02: validate one valid file

- **Requirements:** REQ-10
- **Command:** `java -jar target/imq.jar validate samples/valid.json`
- **Expected:**
  ```
  PASS  valid.json  (STU-431130)
  Summary: total=1 passed=1 failed=0
  JSON report: imq-report.json
  ```
  Exit code `0`.

### MT-03: validate one invalid file

- **Requirements:** REQ-05, REQ-10
- **Command:** `java -jar target/imq.jar validate samples/invalid_slice_count.json`
- **Expected:**
  ```
  FAIL  invalid_slice_count.json  (STU-524440)
        REQ-05 sliceCount must be between 1 and 5000, got 5001
  Summary: total=1 passed=0 failed=1
  ```
  Exit code `1`.

### MT-04: input path does not exist

- **Requirements:** REQ-10
- **Command:** `java -jar target/imq.jar validate does-not-exist/`
- **Expected:** `error: input not found: does-not-exist` on stderr, no stack trace, no report file written. Exit code `2`.

### MT-05: a typical pixel spacing of 2.5 mm

- **Requirements:** REQ-06
- **Command:** `java -jar target/imq.jar validate src/test/resources/manual/typical_spacing_2_5.json`
- **Expected:**
  ```
  PASS  typical_spacing_2_5.json  (STU-700001)
  Summary: total=1 passed=1 failed=0
  ```
  Exit code `0`.

### MT-06: a file that is not valid JSON

- **Requirements:** REQ-09
- **Command:** `java -jar target/imq.jar validate src/test/resources/manual/broken.json`
- **Expected:** no stack trace; the file is one failed record:
  ```
  FAIL  broken.json  (-)
        REQ-09 file is not valid JSON: Unexpected end-of-input within/between Object entries
  Summary: total=1 passed=0 failed=1
  ```
  Exit code `1`.

### MT-07: sample generation is repeatable

- **Requirements:** synthetic data rule (fixed seed)
- **Commands:**
  ```
  java -jar target/imq.jar generate target/regen
  diff -r target/regen samples
  ```
- **Expected:** `Wrote 9 sample files to target/regen (seed 42)`, then `diff` prints nothing (exit code `0`): the committed samples are exactly what seed 42 produces.

### MT-08: JSON report at a custom path

- **Requirements:** REQ-10
- **Command:** `java -jar target/imq.jar validate samples/ --report target/manual/report.json`
- **Expected:** the folder `target/manual/` is created; the file starts with
  ```json
  {
    "total" : 9,
    "passed" : 1,
    "failed" : 8,
    "records" : [ {
      "source" : "invalid_checksum.json",
  ```
  and every record with `"status" : "FAIL"` has at least one entry in `violations` with a `requirementId`.

---

## Run log

| Run | Build | Cases | Result |
|---|---|---|---|
| 1 | commit `f62f6ea` (before fixes) | MT-01, MT-05 | **Both failed.** MT-01: `invalid_study_date.json` was PASS, summary `passed=2 failed=7` → [DEF-01](DEFECTS.md#def-01-a-study-date-in-the-future-passes-validation). MT-05: FAIL with REQ-06 for 2.5 → [DEF-02](DEFECTS.md#def-02-pixelspacingmm-is-compared-as-text-so-normal-values-like-25-fail). |
| 2 | after DEF-01 and DEF-02 fixes | MT-01..MT-08 | 8 of 8 passed. |
