@api
Feature: Transaction and social API

  Scenario: A receiver can comment on a created transaction
    Given API sender and receiver accounts with balances 10000 and 0
    When the sender submits a 1 dollar payment
    And the receiver logs in and comments on the payment
    Then the comment response status is 200
    And the comment response body is not empty

  Scenario: A receiver can like a received transaction
    Given API sender and receiver accounts with balances 10000 and 0
    When the sender submits a 1 dollar payment
    And the receiver logs in and likes the payment
    Then the like response status is 200

  Scenario: A receiver can retrieve the notification for a payment
    Given API sender and receiver accounts with balances 10000 and 0
    When the sender submits a 1 dollar payment
    And the receiver logs in and retrieves notifications
    Then the notifications response status is 200
    And the response contains the received notification for the payment

  Scenario Outline: Either transaction participant can comment
    Given API sender and receiver accounts with balances 10000 and 0
    When the sender submits a 1 dollar payment
    And the "<role>" logs in and comments on the payment
    Then the comment response status is 200
    And the comment response body is not empty

    Examples:
      | role     |
      | sender   |
      | receiver |

  Scenario: A payer can accept a payment request
    Given API requester and payer accounts with balances 0 and 1000
    When the requester submits a 1 dollar payment request
    And the payer accepts the payment request
    Then the request acceptance status is 204
    And the requester and payer balances are 100 and 900

  Scenario: An unsupported transaction type is rejected
    Given API sender and receiver accounts with balances 10000 and 0
    When the sender creates a transaction with an unsupported type
    Then transaction creation status is 422
    And the transaction response contains a transaction type validation error

  Scenario Outline: An invalid request status is rejected without changing balances
    Given API requester and payer accounts with balances 0 and 1000
    When the requester submits a 1 dollar payment request
    And the payer updates the request status to "<requestStatus>"
    Then the request update status is 422
    And the requester and payer balances remain 0 and 1000

    Examples:
      | requestStatus |
      | completed     |
      | cancelled     |

  Scenario Outline: Payments and likes are returned by the API
    Given an API sender and receiver with balance <startingBalance> and 0
    When the sender creates <paymentCount> payments of <amount> cents
    And the sender likes the payments when "<liked>"
    Then each payment response and like response is successful

    Examples:
      | startingBalance | paymentCount | amount | liked |
      | 10000           | 1            | 2300   | false |
      | 10000           | 2            | 2300   | true  |
