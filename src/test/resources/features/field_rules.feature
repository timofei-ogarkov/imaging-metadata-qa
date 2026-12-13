Feature: Field rules for synthetic study metadata
  Each field of a study record has one rule (REQ-01..REQ-08).
  A record that breaks a rule fails, and the report names the broken requirement.

  Background:
    Given today is "2025-06-15"
    And a valid study record

  @REQ-01
  Scenario: A study ID with five digits is rejected
    And its "studyId" is "STU-12345"
    When I validate the record
    Then the record fails with "REQ-01"
    And the violation mentions "STU-12345"

  @REQ-02
  Scenario: A subject reference with the wrong prefix is rejected
    And its "patientRef" is "PT-0042"
    When I validate the record
    Then the record fails with "REQ-02"

  @REQ-03
  Scenario: A modality outside the allowed list is rejected
    And its "modality" is "US"
    When I validate the record
    Then the record fails with "REQ-03"
    And the violation mentions "[CT, MR, PET, XR]"

  @REQ-04
  Scenario: A study date one day in the future is rejected
    And its "studyDate" is "2025-06-16"
    When I validate the record
    Then the record fails with "REQ-04"
    And the violation mentions "future"

  @REQ-05
  Scenario: A slice count one above the maximum is rejected
    And its "sliceCount" is the number 5001
    When I validate the record
    Then the record fails with "REQ-05"
    And the violation mentions "between 1 and 5000"

  @REQ-06
  Scenario: A typical pixel spacing of 2.5 mm is accepted
    And its "pixelSpacingMm" is the number 2.5
    When I validate the record
    Then the record passes

  @REQ-07
  Scenario: An operator ID with two digits is rejected
    And its "operatorId" is "OP-12"
    When I validate the record
    Then the record fails with "REQ-07"

  @REQ-08
  Scenario: A checksum with a non-hex character is rejected
    And its "checksum" is "0a1b2c3z"
    When I validate the record
    Then the record fails with "REQ-08"
