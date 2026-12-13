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
| Status | Fixed in commit `4fb22bc`, verified by manual run 2 |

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

**Root cause:** `StudyDateRule` checked `date.isBefore(2000-01-01)` and nothing
else. The "not in the future" half of REQ-04 was never implemented.

**Fix:** compare the date with today from an injected `Clock`
(`LocalDate.now(clock)`), so tests can fix "today" and stay stable on any day.

**Regression tests:** `src/test/java/imq/regression/Def01FutureStudyDateTest.java`
(tomorrow is rejected, the original 2099 date is rejected, today and yesterday
are still accepted) and the acceptance scenario tagged `@REQ-04`.

---

## DEF-02: pixelSpacingMm is compared as text, so normal values like 2.5 fail

| | |
|---|---|
| Requirement | REQ-06 (pixelSpacingMm from 0.1 to 10.0, compared as a number) |
| Severity | Major: valid records are reported as FAIL |
| Found by | MT-05, manual CLI run with a typical value of 2.5 mm |
| Status | Fixed in commit `ab785c9`, verified by manual run 2 |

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

**Root cause:** the reader stored `pixelSpacingMm` as a `String`
(`JsonNode.asText()`), and `PixelSpacingRule` compared it with `"0.1"` and
`"10.0"` using `String.compareTo`. Text is compared character by character, so
`"2.5"` comes after `"10.0"` (because `'2'` > `'1'`) and was treated as too big.

**Fix:** the model field is now a `BigDecimal`. The reader takes the exact
decimal from JSON (`USE_BIG_DECIMAL_FOR_FLOATS`) and the rule compares numbers
with `BigDecimal.compareTo`, so `10.0` and `10.00` are equal and `0.1` is exact.

**Regression tests:** `src/test/java/imq/regression/Def02PixelSpacingNumericTest.java`
(2.5, 5, 9.99 and 1.25 are accepted; 10.00 is accepted; 12 is still rejected;
the original reproduction file passes through the CLI) and the acceptance
scenario tagged `@REQ-06`.

**Lesson:** boundary values alone are not enough when the comparison itself
can be wrong. Add values from the middle of the range, especially ones whose
text and numeric order differ.
