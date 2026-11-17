# Hybrid Test Catalog

Local index of implemented tests that combine API and UI behavior. Check this catalog and Java source before proposing a new hybrid test. Update it whenever an approved hybrid test is added, changed, or removed.

| Test class | Test method | API operations | UI coverage |
| --- | --- | --- | --- |
| `MyAccountDirectPageValidationTests` | `createdAccountCanLoadMyAccountUsingApiLoginCookie` | `POST /users`; `POST /login` | Transfers the API login session cookie to the browser, navigates to My Account, and checks that “User Settings” is visible. |
| `TransactionHybridTests` | `apiCreatedTransactionIsVisibleInBrowser` | `POST /users` (sender and receiver); `POST /login`; `POST /transactions` | Creates a transaction through the API, transfers the sender's login session to the browser, and verifies the transaction detail, description, and amount in the UI. |
| `TransactionHybridTests` | `apiCreatedCommentIsVisibleInBrowser` | `POST /users`; `POST /login`; `POST /transactions`; `POST /comments/{transactionId}` | Creates a transaction and comment through the API, then verifies the transaction details and API-created comment in the browser UI. |
