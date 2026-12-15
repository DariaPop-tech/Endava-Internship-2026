@dbonly
Feature: Database integrity

  Scenario Outline: Each table has matching JSON and SQLite content
    Then the "<table>" rows match between JSON and SQLite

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

  Scenario Outline: IDs are unique in both databases
    Then IDs in "<table>" are unique in both databases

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

  Scenario Outline: Database references point to existing rows
    Then the "<childTable>" table's "<column>" values reference existing "<parentTable>" rows

    Examples:
      | childTable    | column        | parentTable   |
      | bankaccounts  | userId        | users         |
      | contacts      | userId        | users         |
      | contacts      | contactUserId | users         |
      | transactions  | senderId      | users         |
      | transactions  | receiverId    | users         |
      | likes         | userId        | users         |
      | likes         | transactionId | transactions  |
      | comments      | userId        | users         |
      | comments      | transactionId | transactions  |
      | notifications | userId        | users         |
      | notifications | transactionId | transactions  |
      | notifications | likeId        | likes         |
      | notifications | commentId      | comments      |
      | banktransfers | userId        | users         |
      | banktransfers | transactionId | transactions  |

  Scenario: Each notification has exactly one kind in both databases
    Then each notification has exactly one kind in both databases

  Scenario: Boolean values are consistent across both databases
    Then bank account and notification boolean fields are consistent
