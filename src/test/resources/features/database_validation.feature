@database
Feature: API database validation

  Scenario: Invalid transaction creation leaves both databases unchanged
    Given two users with balances 5000 and 0
    When the sender creates an invalid transaction
    Then the invalid transaction status is 422
    And transactions notifications and bank transfers counts are unchanged
    And both users retain their balances

  Scenario: Invalid request status leaves both databases unchanged
    Given two users with balances 0 and 5000
    When the requester creates a 15 dollar payment request
    And the payer patches the request with an invalid status
    Then the invalid request status is 422
    And the transaction remains pending in both databases
    And the requester and payer balances remain unchanged
    And the request notification remains unchanged
    And no bank transfer is created for the request

  Scenario: Invalid notification read value leaves both databases unchanged
    Given two users with balances 10000 and 0
    When the sender creates a 10 dollar payment
    And the receiver patches the notification with an invalid read value
    Then the invalid notification read status is 422
    And the notification remains unread in both databases

  Scenario: Transaction inherits the user default privacy in both databases
    Given two users with balances 10000 and 0
    When the sender sets the default privacy to private
    And the sender creates a private-default 25 dollar payment
    Then the private transaction privacy is stored in both databases

  Scenario: Explicit transaction privacy overrides the user default in both databases
    Given two users with balances 10000 and 0
    When the sender sets the default privacy to private
    And the sender creates a public transaction explicitly
    Then the public transaction privacy is stored in both databases
