@api
Feature: API Login

  Scenario: Successful API login with configured credentials
    Given configured API login credentials
    When the client calls login API
    Then the API response status is 200
    And the API response contains the expected username

  Scenario: Successful API login and list bank accounts
    Given a new API user with balance 150953 cents
    When the client calls login API
    Then the API response status is 200
    And the API response contains the expected username
    And the API response contains the user balance 150953
    When the client calls list bank accounts API
    Then the bank accounts response contains bank accounts data

  Scenario: Login rejects an unknown username
    Given unknown API login credentials
    When the client calls login API
    Then the API response status is 401
    And the API login response contains no user

  Scenario: Login rejects an incorrect password
    Given configured API login credentials with an incorrect password
    When the client calls login API
    Then the API response status is 401
    And the API login response contains no user