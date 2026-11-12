# Hybrid Test Catalog

Local index of implemented tests that combine API and UI behavior. Check this catalog and Java source before proposing a new hybrid test. Update it whenever an approved hybrid test is added, changed, or removed.

| Test class | Test method | API operations | UI coverage |
| --- | --- | --- | --- |
| `MyAccountDirectPageValidationTests` | `createdAccountCanLoadMyAccountUsingApiLoginCookie` | `POST /users`; `POST /login` | Transfers the API login session cookie to the browser, navigates to My Account, and checks that “User Settings” is visible. |
