@api
Feature: User API

  Scenario: A created user can log in and receives their account details
    Given a new API user account request
    When the client creates the user account
    Then user creation status is 201
    And the created user response matches the request
    When the client logs in with the created user account
    Then login response status is 200
    And login response contains the created user details

  Scenario: User creation rejects missing required fields
    Given an API user request missing required fields
    When the client creates the user account
    Then user creation status is 422
    And the user validation response contains the required field errors

  @ignore
  Scenario: User creation rejects a malformed email
    The API currently returns 201 and creates the user instead of returning 422 (known issue KI-05).
    Given a new API user account request with a malformed email
    When the client creates the user account
    Then user creation status is 422
    And the malformed-email validation error is returned

  Scenario: An email-only user update is rejected without changing the user
    Given a created API user account logged in
    When the client updates only the user's email
    Then the user update status is 422
    And the stored user remains unchanged

  Scenario: A user can update their balance
    Given a created API user account logged in
    When the client updates the user's balance to 2500
    Then the user update status is 204
    And a new login returns the updated balance 2500

  Scenario Outline: A user can update their first name
    Given a created API user account logged in
    When the client updates the user's first name to "<firstName>"
    Then the user update status is 204
    And a new login returns the updated first name "<firstName>"

    Examples:
      | firstName |
      | UpdatedAda |
      | UpdatedGrace |

  Scenario Outline: A user can update their default privacy level
    Given a created API user account logged in
    When the client updates the user's default privacy level to "<privacyLevel>"
    Then the user update status is 204
    And a new login returns the default privacy level "<privacyLevel>"

    Examples:
      | privacyLevel |
      | public       |
      | private      |
      | contacts     |

  Scenario Outline: An unsupported default privacy level is rejected
    Given a created API user account logged in
    When the client updates the user's default privacy level to "<privacyLevel>"
    Then the user update status is 422
    And a new login returns the original default privacy level

    Examples:
      | privacyLevel |
      | friends      |
      | unlisted     |

  @ignore
  Scenario: A user cannot update another user's account
    The API currently returns 204 instead of the expected 401 (known issue KI-04).
    Given two API user accounts and the first account is logged in
    When the first account updates the second account's first name
    Then the user update status is 401
    And the second user's stored details remain unchanged

  @database
  Scenario Outline: A newly created user is stored with the supplied names
    Given an API user account request with first name "<firstName>" and last name "<lastName>"
    When the client creates the user account
    Then user creation status is 201
    And the created user is stored with the supplied names in both databases

    Examples:
      | firstName | lastName |
      | Ada       | Lovelace |
      | Grace     | Hopper   |
