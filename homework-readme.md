# RWA E2E Test Automation

## Scenario design (scope)

The suite targets critical payment-app journeys and checks that important outcomes agree across the UI, API, JSON store, and SQLite.

### Highlighted end-to-end flows

1. **UI signup → API login → persistence** — Register a generated user through the UI, authenticate that account using `POST /login`, validate the returned username, names, and starting balance, and confirm the user is stored in both databases.
2. **UI payment → UI/API read-back → persistence** — Send a payment through the UI, find it in the sender’s Mine feed, retrieve it through authenticated `GET /transactions/{id}`, and verify transaction details, updated balances, and the received notification in both databases.

### Other implemented E2E flows

| Journey | Existing end-to-end checks |
|---|---|
| UI authentication | Successful login reaches the home page; invalid credentials show an error and keep the user on the login page; a signed-in user can open My Account. |
| API session in the browser | An API login session opens My Account directly or through home-page navigation. |
| API-created account → UI | A newly created API account can sign in through the UI and reaches the home page with a logout control. |
| API-created payment/comment → UI | The sender opens Mine and sees the API-created payment’s note and amount; API-created comments are visible on the transaction. |
| UI transaction actions | A UI-created transaction appears in Mine with its note and amount; comments appear; legacy-payment flows verify the expected return/next-transaction controls. |
| UI payment request → acceptance | The requester submits a request and the payer accepts it; completed status and updated balances are checked in both databases. |
| UI likes, comments, and notifications | A UI like and comment produce matching records/notifications in both databases; marking a notification read is also persisted. |
| Bank-account lifecycle in the UI | A bank account created during onboarding is stored in both databases; deleting an account marks it deleted in both. |

Separate API-only coverage exercises authentication, users, and transactions. Separate database-only coverage checks schema, references, IDs, JSON/SQLite consistency, and data invariants; these are supporting checks, not counted as UI E2E journeys.

The scope is a focused set of high-value journeys, not exhaustive coverage of every screen, endpoint, or production condition.

## Test reports (evidence — CI report)

### Verified local results

On **2026-12-21**, both highlighted scenarios passed in focused Cucumber runs:

| Scenario | Result |
|---|---|
| UI signup account can log in through the API and is stored in both databases | 1 scenario, 4 steps passed |
| UI payment is visible in the UI and API and is stored in both databases | 1 scenario, 5 steps passed |

Local report files are written under `target/`:

- `target/cucumber/cucumber.html`
- `target/cucumber/cucumber.json`
- `target/cucumber/cucumber.xml`
- `target/allure-results/`

The current Cucumber report reflects the most recent focused run; the retained Allure results include passed results for both highlighted flows.

### CI evidence

The GitLab `cucumber-tests` job runs `bash ci/run-tests.sh`, which starts the app, runs the Cucumber suite, and generates an Allure report. When the pipeline completes, its artifacts include:

- `target/cucumber/`
- `target/allure-results/` and `target/allure-report/`
- `target/surefire-reports/TEST-*.xml`
- `target/app.log`

Artifacts are configured to expire after three days. **A GitLab pipeline result for this change has not been verified yet.** The local passes above are not a substitute for the CI report; run the pipeline and attach or link its artifacts for CI evidence.

To run the full CI workflow on its configured Linux environment:

```bash
bash ci/run-tests.sh
```

## Defects (issues or known-risk observations)

- **Confirmed product defects:** None recorded. Only the two highlighted new flows were run during this work; the existing login, API/UI session, transaction, request, social/notification, and bank-account journeys have not been rerun as a full suite, so this is not a claim that every flow is defect-free.
- **Seed and configuration dependence:** Configured-user login, seeded transaction selection, and legacy-payment tests depend on their expected test data and configuration. Seed changes can cause failures unrelated to a new product regression.
- **Session-transfer brittleness:** The API-to-browser hybrid journeys transfer the `connect.sid` cookie and initialize browser auth state. Changes to the app’s session or auth-state implementation may require those test steps to be updated.
- **Persistent data changes:** Signup, payment, request, social/notification, and bank-account flows write to the JSON and SQLite databases. Generated records remain after local runs; use disposable test data and reset/restore both stores when a clean starting state is needed.
- **Test-runner risk:** A non-clean Maven run previously failed before executing scenarios because stale runner classes remained under `target/`. A clean run resolved the issue, and the CI script runs `mvn clean` before testing.
- **CI status:** The full suite and GitLab pipeline have not been verified for this change, so the broader flow set still needs CI evidence before final sign-off.

## Readiness

- **Coverage implemented:** The documented E2E scope includes UI login/navigation, API session and account/transaction handoffs into the UI, transaction and legacy-payment actions, request acceptance, social/notification actions, and bank-account lifecycle, plus the two new cross-layer flows.
- **Execution verified:** The two new cross-layer scenarios passed focused local runs. The other existing E2E scenarios were not rerun as part of this homework update.
- **Overall status:** Ready for review of the implemented flows; final homework sign-off is **pending a full CI run and review of its published Cucumber and Allure reports**. No GitLab CI pass is claimed yet.

