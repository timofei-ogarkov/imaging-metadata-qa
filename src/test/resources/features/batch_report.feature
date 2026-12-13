Feature: Batch validation report
  Validating a folder prints PASS/FAIL per record, a summary, writes a JSON
  report, and exits with 1 when any record fails (REQ-10).

  @REQ-10
  Scenario: The sample set gives 1 passed and 8 failed records
    Given today is "2025-06-15"
    And the sample folder generated with seed 42
    When I validate the folder
    Then the summary is total 9, passed 1, failed 8
    And every failed record lists at least one requirement ID
    And the exit code is 1
