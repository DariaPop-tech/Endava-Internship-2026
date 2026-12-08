@api
Feature: API Login

  Scenario: Successful API login with configured credentials
    Given configured API login credentials
    When the client calls login API
    Then the API response status is 200
    And the API response contains the configured username

  Scenario: Successful API login and list bank accounts
    Given configured API login credentials
    When the client calls login API
    Then the API response status is 200
    And the API response contains the configured username
    And the API response contains the user balance 150953
    When the client calls list bank accounts API
    Then the bank accounts response contains bank accounts data