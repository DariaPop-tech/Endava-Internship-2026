@api
Feature: API Login

  Scenario: Successful API login with configured credentials
    Given configured API login credentials
    When the client calls login API
    Then the API response status is 200
    And the API response contains the configured username