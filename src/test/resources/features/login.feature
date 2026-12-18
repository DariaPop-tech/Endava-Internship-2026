@ui
Feature: UI Login

  Scenario: Successful login with configured credentials
    Given the user opens the login page
    When the user logs in with configured credentials
    Then the home page is displayed
    And the logout button is displayed

  Scenario: Invalid credentials keep the user on the login page
    Given the user opens the login page
    When the user logs in with invalid credentials
    Then the invalid credentials message is displayed
    And the user remains on the login page

  Scenario: The user can open My Account from the home page
    Given the user opens the login page
    When the user logs in with configured credentials
    And the user navigates to My Account
    Then the My Account page is displayed