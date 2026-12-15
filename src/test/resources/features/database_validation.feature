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

  Scenario: Creating a user stores matching data in both databases
    Given a new API user request and unchanged user counts
    When the client creates this database validation user
    Then database validation user creation status is 201
    And the created user is stored in both databases with a hashed password

  Scenario: A rejected user creation leaves both databases unchanged
    Given unchanged user counts
    When the client submits an empty user request
    Then the empty-user API response status is 422
    And user counts remain unchanged in both databases

  Scenario: Updating a user is synchronized to both databases
    Given a logged-in API user with a default account
    When the user updates their account details
    Then the database user update status is 204
    And the updated user fields match in both databases

  Scenario: Creating and deleting a bank account is synchronized to both databases
    Given a logged-in API user with no bank account
    When the user creates and deletes a bank account
    Then the bank account is soft-deleted in both databases

  Scenario: Adding and removing a contact is synchronized to both databases
    Given two API users with a logged-in owner
    When the owner adds and removes the other user as a contact
    Then the contact is removed from both databases

  Scenario: A payment above the sender balance creates a withdrawal
    Given two users with balances 1000 and 0
    When the sender creates a 59 dollar payment
    Then the transaction and withdrawal are stored in both databases

  Scenario: A payment covered by the sender balance has no bank transfer
    Given two users with balances 10000 and 0
    When the sender creates a 23 dollar payment
    Then the transaction balances and absence of bank transfer are stored in both databases

  Scenario: Several payments are synchronized to both databases
    Given two users with balances 100000 and 0
    When the sender creates three payments of 10, 20, and 30 dollars
    Then all payments and balances are stored in both databases

  Scenario: A payment request and its acceptance are synchronized
    Given two users with balances 0 and 5000
    When the requester creates a 15 dollar payment request
    And the payer accepts that database payment request
    Then the accepted transaction balances and notifications are stored in both databases

  Scenario: A like and its notifications are synchronized to both databases
    Given two users with balances 10000 and 0
    When the sender creates a 10 dollar payment and likes it
    Then the like and its notifications are stored in both databases

  Scenario: A comment and its notifications are synchronized to both databases
    Given two users with balances 10000 and 0
    When the sender creates a 10 dollar payment and comments on it
    Then the comment and its notifications are stored in both databases

  Scenario: Marking a notification as read is synchronized to both databases
    Given two users with balances 10000 and 0
    When the sender creates a 10 dollar payment and the receiver marks its notification as read
    Then the read notification is stored in both databases
