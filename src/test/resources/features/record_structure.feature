Feature: Record structure
  Bad input must be reported as a failed record, never crash the validator (REQ-09).

  @REQ-09
  Scenario: A record without a slice count fails with a structure violation
    Given today is "2025-06-15"
    And a valid study record
    And its "sliceCount" is missing
    When I validate the record
    Then the record fails with "REQ-09"
    And the violation mentions "sliceCount is missing"
