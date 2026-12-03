# Hybrid Test Catalog

Local index of implemented tests that combine API and UI behavior. Check this catalog and Java source before proposing a new hybrid test. Update it whenever an approved hybrid test is added, changed, or removed.

| Test class | Test method | API operations | UI coverage |
| --- | --- | --- | --- |
| `MyAccountDirectPageValidationTests` | `createdAccountCanLoadMyAccountUsingApiLoginCookie` | `POST /users`; `POST /login` | Transfers the API login session cookie to the browser, navigates to My Account, and checks that “User Settings” is visible. |
| `HybridSteps` | API login cookie opens the My Account page directly | `POST /users`; `POST /login`; browser `GET /checkAuth` | Creates an account through the API, transfers the login cookie to the browser, opens My Account, and verifies authentication and “User Settings”. |
| `HybridSteps` | API login cookie allows navigation to My Account | `POST /users`; `POST /login`; browser home and `/user/settings` navigation | Creates an account through the API, transfers the login cookie, opens Home, navigates to My Account, and verifies “User Settings”. |
| `HybridSteps` | `A newly created API account can sign in through the UI` | `POST /users`; `POST /login`; browser UI login | Creates an account through the API, signs in through the browser with that account, and verifies Home and Logout are visible. |
