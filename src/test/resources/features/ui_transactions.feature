@ui
Feature: UI transactions

  Scenario: A created transaction is visible in Mine
    Given the configured user is logged in
    When the user creates a transaction using the "userCanFindCreatedTransactionInMine" test data
    Then the transaction is visible in Mine with its note and amount

  Scenario: The user can comment on a transaction
    Given the configured user is logged in
    When the user adds a comment to the first transaction
    Then the comment is visible on the transaction

  Scenario: The user can return to transactions after a legacy payment
    Given the configured user is logged in
    When the user makes a legacy payment using "userCanReturnToTransactionsAfterPayment"
    Then the return-to-transactions control is visible

  Scenario: The user remains on the transaction page after a legacy payment
    Given the configured user is logged in
    When the user makes a legacy payment using "userRemainsOnTransactionPageAfterPayment"
    Then the transaction page remains open

  Scenario: The user can start another transaction after a legacy payment
    Given the configured user is logged in
    When the user makes a legacy payment using "userCanStartAnotherTransactionAfterPayment"
    Then the create-another-transaction control is visible
