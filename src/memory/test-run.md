# Test Run History

This file is maintained by the test report interpreter. Each test keeps its latest 10 observations; skipped observations are retained but excluded from success/failure and flaky calculations.

<!-- BEGIN GENERATED TEST HISTORY -->
## Processed reports

| Run | Fingerprint |
| ---: | --- |
| 1 | 5319265a748418715d3b26276825ae79ece08ea67937268d0ad651daa7ac2e91 |

## Test observations (last 10 per test)

| Run | Test | Status | Failure reason |
| ---: | --- | --- | --- |
| 1 | api.tests.LoginApiTests#loginWithConfiguredCredentials | success |  |
| 1 | api.tests.LoginTests#loginAndListBankAccounts | success |  |
| 1 | api.tests.TransactionApiTests#createTransactionAsLoggedInUser | success |  |
| 1 | api.tests.TransactionApiTests#createTransactionForNewAccountWithStartingBalanceOf3000Cents | success |  |
| 1 | api.tests.TransactionApiTests#createTransactions(Long, Long, int, boolean)[1] | success |  |
| 1 | api.tests.TransactionApiTests#createTransactions(Long, Long, int, boolean)[2] | success |  |
| 1 | api.tests.UserApiTests#createUserAndLoginReturnsCreatedUserDetails | success |  |
| 1 | api.tests.UserApiTests#createUserAndValidateStoredData | success |  |
| 1 | api.tests.UserApiTests#createUserAndValidateStoredData(String, String)[1] | success |  |
| 1 | api.tests.UserApiTests#createUserAndValidateStoredData(String, String)[2] | success |  |
| 1 | api.tests.UserApiTests#rejectsCreateUserWhenNoRequiredUserFieldsProvided | success |  |
| 1 | api.tests.UserApiTests#rejectsUpdatingAnotherUsersAccount | failed | A logged-in user must not update another user's account (KI-04) ==&gt; expected: &lt;401&gt; but was: &lt;204&gt; |
| 1 | api.tests.UserApiTests#rejectsUserUpdateWhenNoUpdatableFieldIsProvided | success |  |
<!-- END GENERATED TEST HISTORY -->
