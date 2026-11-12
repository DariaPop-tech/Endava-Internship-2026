# API Test Catalog

Local index of implemented API test behaviors. Check this catalog and Java source before proposing a new test. Update it whenever an approved test is added, changed, or removed.

| Test class | Test method | Endpoint(s) / operation(s) | Coverage |
| --- | --- | --- | --- |
| `LoginApiTests` | `loginWithConfiguredCredentials` | `POST /login` | Uses configured credentials; checks HTTP 200 and the returned username. |
| `LoginApiTests` | `loginAndListBankAccounts` | `POST /login`; `POST /graphql` (list bank accounts) | Checks login status, configured username, password presence, and expected balance; then checks bank-account response data and list are present. |
| `MyAccountDirectPageValidationTests` | `createdAccountCanLoadMyAccountUsingApiLoginCookie` | `POST /users`; `POST /login`; browser `GET /checkAuth` | Creates an account, logs in through the API, applies the session cookie to the browser, checks `/checkAuth` returns HTTP 200, and verifies the My Account page is visible. |
| `UserApiTests` | `createUserAndLoginReturnsCreatedUserDetails` | `POST /users`; `POST /login` | Creates a user, logs in, and checks name, email, zero balance, and that the returned password is not plaintext. |
| `UserApiTests` | `rejectsCreateUserWhenNoRequiredUserFieldsProvided` | `POST /users` | Rejects an incomplete signup with HTTP 422; checks the `_error` summary and nested invalid params, messages, and body locations for firstName, lastName, password, balance, avatar, and defaultPrivacyLevel. |
| `UserApiTests` | `rejectsUserUpdateWhenNoUpdatableFieldIsProvided` | `POST /users`; `POST /login`; `PATCH /users/{userId}` | Logs in as a newly created user, rejects an email-only update with HTTP 422, and verifies the database row remains unchanged. |
| `UserApiTests` | `rejectsUpdatingAnotherUsersAccount` | `POST /users` (attacker and victim); `POST /login`; `PATCH /users/{userId}` | Tagged `known-issue` (KI-04); expects HTTP 401 for a cross-user update and verifies the victim's database row is unchanged. Currently expected to fail while the API returns 204. |
| `UserApiTests` | `createUserAndValidateStoredData` (parameterized) | `POST /users` | Creates users with Ada Lovelace and Grace Hopper names; checks HTTP 201 and verifies stored first name, last name, and email. |
| `TransactionApiTests` | `createTransactionAsLoggedInUser` | `POST /users` (sender and receiver); `POST /login`; `POST /transactions` | Creates sender and receiver, logs in as sender, submits a 5900-cent payment, validates its response and persisted transaction, checks the sender's bank transfer, and verifies the receiver notification. |
| `TransactionApiTests` | `createTransactions` (parameterized) | `POST /users` (sender and receiver); `POST /login`; `POST /transactions`; `POST /likes` | Runs cases for one unliked or two liked 2300-cent payments from a 10000-cent sender; validates transaction responses, persisted transactions, absence of bank transfers, receiver notifications, and persisted likes. |
