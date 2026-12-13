# Defects

Defects found while testing the validator. Each one gets a reproduction, the
expected and actual result, a root cause, and the regression tests that keep it
from coming back.

**How these defects came about.** Both defects were planted on purpose in the
first version of the validator, as a practice run of the full defect lifecycle:
find it with a test run, report it, fix it, and pin it with regression tests.
The project brief named them in advance. The functional tests written first did
not catch them; the manual CLI runs in [MANUAL_TESTS.md](MANUAL_TESTS.md) did.

---

## DEF-01: a study date in the future passes validation

| | |
|---|---|
| Requirement | REQ-04 (studyDate not later than today) |
| Severity | Major: a record that breaks a requirement is reported as PASS |
| Found by | MT-01, manual CLI run on `samples/` |
| Status | Open |

**Steps to reproduce**

```
./mvnw -q package
java -jar target/imq.jar validate samples/
```

**Expected:** `invalid_study_date.json` (studyDate `2099-02-08`) is FAIL with
REQ-04; summary `total=9 passed=1 failed=8`.

**Actual:**

```
PASS  invalid_study_date.json  (STU-412737)
...
Summary: total=9 passed=2 failed=7
```

**Why the functional tests missed it:** they covered the lower date bound
(1999-12-31 / 2000-01-01) but had no test for the upper bound.

---

## DEF-02: pixelSpacingMm is compared as text, so normal values like 2.5 fail

| | |
|---|---|
| Requirement | REQ-06 (pixelSpacingMm from 0.1 to 10.0, compared as a number) |
| Severity | Major: valid records are reported as FAIL |
| Found by | MT-05, manual CLI run with a typical value of 2.5 mm |
| Status | Open |

**Steps to reproduce**

```
java -jar target/imq.jar validate src/test/resources/manual/typical_spacing_2_5.json
```

**Expected:** PASS, exit code 0.

**Actual:**

```
FAIL  typical_spacing_2_5.json  (STU-700001)
      REQ-06 pixelSpacingMm must be between 0.1 and 10.0, got 2.5
Summary: total=1 passed=0 failed=1
```

**Why the functional tests missed it:** they only tried the boundaries 0.09,
0.1, 10.0 and 10.01. Text comparison happens to give the right answer for all
four, so the tests passed. Any value from 2 to 9.99 shows the bug.
