@ui
Feature: Accessible UI controls

  Scenario: Sign-in form controls have accessible names
    Given the user opens the login page
    Then the sign-in form controls have accessible names

  Scenario: Home navigation controls have accessible names
    Given the configured user is logged in
    Then the home navigation controls have accessible names
