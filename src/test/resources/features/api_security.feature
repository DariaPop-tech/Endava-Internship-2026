@api
Feature: API authentication
  Unauthenticated requests to protected API resources must be rejected.

  Scenario Outline: An unauthenticated request is rejected
    Given an anonymous API session
    When the anonymous client sends <method> to "<path>"
    Then the anonymous API response status is 401
    And the anonymous API response error is "Unauthorized"

    Examples:
      | method | path                    |
      | GET    | /users                  |
      | GET    | /users/search?q=security-test |
      | GET    | /transactions           |
      | POST   | /transactions           |
      | GET    | /notifications          |
