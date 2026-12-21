@ui @database
Feature: UI changes are synchronized to both databases

  Scenario: Signing up in the UI stores the user in both databases
    Given the user opens the signup page
    When the user signs up with generated details
    Then the new user is stored in both databases

  @hybrid
  Scenario: A UI-signup account can log in through the API
    Given the user opens the signup page
    When the user signs up with generated details
    Then the new user can log in through the API
    And the new user is stored in both databases

  Scenario: A UI payment is stored in both databases
    Given two UI test accounts with balances 10000 and 0
    When the sender makes a 25 dollar payment to the receiver in the UI
    Then the payment and updated balances are stored in both databases

  @hybrid
  Scenario: A UI payment is visible in the UI and API and stored in both databases
    Given two UI test accounts with balances 10000 and 0
    When the sender makes a 25 dollar payment to the receiver in the UI
    Then the payment is visible in Mine
    And the sender can retrieve the payment through the API
    And the payment and updated balances are stored in both databases

  Scenario: A UI payment request and acceptance are stored in both databases
    Given two UI test accounts with balances 0 and 5000
    When the requester creates a 15 dollar request in the UI
    And the payer accepts the request in the UI
    Then the accepted request and updated balances are stored in both databases

  Scenario: A UI like and comment are stored in both databases
    Given two UI test accounts with balances 10000 and 0
    And the sender has created a 10 dollar payment through the API
    When the sender likes and comments on the payment in the UI
    Then the like comment and notifications are stored in both databases

  Scenario: Marking a notification as read in the UI is stored in both databases
    Given two UI test accounts with balances 10000 and 0
    And the sender has created a 10 dollar payment through the API
    When the receiver marks the payment notification as read in the UI
    Then the UI read notification is stored in both databases

  Scenario: Creating a bank account in the onboarding dialog is stored in both databases
    Given a new API account without a bank account is logged in through the UI
    When the user creates a bank account in onboarding
    Then the new bank account is stored in both databases

  Scenario: Deleting a bank account in the UI marks it deleted in both databases
    Given a UI account with a bank account is logged in
    When the user deletes the bank account in the UI
    Then the bank account is marked deleted in both databases
