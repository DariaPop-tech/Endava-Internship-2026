# API Test Catalog

Local index of implemented API test behaviors. Check this catalog and Java source before proposing a new test. Update it whenever an approved test is added, changed, or removed.

| Test class | Test method | Endpoint(s) / operation(s) | Coverage |
| --- | --- | --- | --- |
| `LoginTests` | `loginAndListBankAccounts` | `POST /login`; `POST /graphql` (list bank accounts) | Checks login status and user values with AssertJ `SoftAssertions`, then checks that bank-account response data and list are present. |
| `LoginApiTests` | `loginWithConfiguredCredentials` | `POST /login` | Tagged `integration`; uses configured login credentials and checks HTTP 200 and the returned username. |
| `UserApiTests` | `createUserAndLoginReturnsCreatedUserDetails` | `POST /users`; `POST /login` | Tagged `integration`; creates a user with unique credentials, then verifies the login response's name, email, zero balance, and non-plaintext password. |
| `TransactionApiTests` | `createTransactionAsLoggedInUser` | `POST /users` (sender and receiver); `POST /login`; `PATCH /users/{userId}` (set sender balance); `POST /transactions` | Tagged `integration`; creates two users, logs in as the sender, sets the sender balance to 10000 cents, creates a payment, and validates the returned transaction ID, amount, description, sender, receiver, and status. |
