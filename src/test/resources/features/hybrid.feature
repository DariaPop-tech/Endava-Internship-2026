@hybrid
Feature: API and UI hybrid validation

  Scenario: API login cookie opens the My Account page directly
    Given a newly created account logs in through the API
    When the API login session is transferred to the browser
    And the browser opens the My Account page directly
    Then the browser is authenticated
    And the User Settings page is visible

  Scenario: API login cookie allows navigation to My Account
    Given a newly created account logs in through the API
    When the API login session is transferred to the browser
    And the browser opens the home page
    And the browser navigates to My Account
    Then the browser is authenticated
    And the User Settings page is visible

  Scenario: A newly created API account can sign in through the UI
    Given a new account is created through the API
    When the new account signs in through the UI
    Then the home page is displayed for the new account
    And the new account's logout button is displayed

  Scenario: An API-created transaction is visible in the browser
    Given the configured user and a new receiver are ready through the API
    When the sender creates a payment through the API
    And the API login session is transferred to the browser
    And the browser opens the sender's transactions
    Then the API-created transaction is visible with its amount

  Scenario: An API-created comment is visible in the browser
    Given the configured user and a new receiver are ready through the API
    When the sender creates a payment through the API
    And the sender adds a comment through the API
    And the API login session is transferred to the browser
    And the browser opens the sender's transactions
    Then the API-created transaction and comment are visible
