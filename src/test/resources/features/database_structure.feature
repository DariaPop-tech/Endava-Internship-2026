@dbonly
Feature: Database structure

  Scenario: SQLite connection pool can read data
    Then the SQLite connection pool answers queries

  Scenario: JSON collections expose the expected tables
    Then the JSON database exposes the expected collections

  Scenario: JSON and SQLite expose matching table names
    Then the JSON collection and SQLite table names match

  Scenario: Pooled SQLite connections read consistent row counts
    Then pooled SQLite connections read the same row counts

  Scenario Outline: SQLite columns match the fields stored in JSON
    Then SQLite columns for "<table>" match the JSON fields

    Examples:
      | table         |
      | users         |
      | bankaccounts  |
      | contacts      |
      | transactions  |
      | likes         |
      | comments      |
      | notifications |
      | banktransfers |

  Scenario Outline: JSON and SQLite foreign keys are declared
    Then the SQLite foreign keys for "<table>" are declared correctly

    Examples:
      | table         |
      | bankaccounts  |
      | contacts      |
      | transactions  |
      | likes         |
      | comments      |
      | notifications |
      | banktransfers |
