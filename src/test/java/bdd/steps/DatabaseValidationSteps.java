package bdd.steps;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.gson.JsonParser;
import com.microsoft.playwright.APIResponse;

import api.model.request.CommentRequest;
import api.model.request.CreateBankAccountRequest;
import api.model.request.CreateUserRequest;
import api.model.request.LikeRequest;
import api.model.request.UpdateUserRequest;
import api.model.response.CreateBankAccountResponse;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.DeleteBankAccountResponse;
import api.model.response.LoginResponse;
import bdd.hooks.CucumberHooks;
import framework.apiConfigs.HttpStatus;
import framework.sqlDatabase.support.DualDatabase;
import static framework.sqlDatabase.utils.RowComparisonUtils.canonical;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class DatabaseValidationSteps {

    private Account senderOrRequester;
    private Account receiverOrPayer;
    private String transactionId;
    private int status;
    private CreateUserRequest createdUserRequest;
    private CreateUserResponse createdUserResponse;
    private String bankAccountId;
    private String contactId;
    private String commentId;
    private final List<String> transactionIds = new ArrayList<>();
    private long userJsonCountBefore;
    private long userSqlCountBefore;
    private final Map<String, Long> jsonCountsBefore = new HashMap<>();
    private final Map<String, Long> sqlCountsBefore = new HashMap<>();

    private record Account(CreateUserRequest request, String id) {
    }

    @Given("two users with balances {int} and {int}")
    public void createUsersWithBalances(int firstBalance, int secondBalance) {
        senderOrRequester = createAccount(firstBalance);
        receiverOrPayer = createAccount(secondBalance);
    }

    @When("the sender creates an invalid transaction")
    public void createInvalidTransaction() {
        login(senderOrRequester);
        captureAffectedCounts();

        CreateTransactionResponse response = CucumberHooks.api.createTransaction(
                "invalid", "25", "Invalid transaction type",
                senderOrRequester.id(), receiverOrPayer.id());
        status = response.getStatusCode();
    }

    @When("the requester creates a {int} dollar payment request")
    public void createPaymentRequest(int amount) {
        login(senderOrRequester);
        CreateTransactionResponse response = CucumberHooks.api.createTransaction(
                "request", String.valueOf(amount), "Invalid request status test",
                senderOrRequester.id(), receiverOrPayer.id());
        assertThat(response.getStatusCode()).as("create request status")
                .isEqualTo(HttpStatus.OK.getCode());
        transactionId = response.getTransaction().getId();
    }

    @When("the payer patches the request with an invalid status")
    public void patchInvalidRequestStatus() {
        login(receiverOrPayer);
        APIResponse response = CucumberHooks.api.patch(
                "/transactions/" + transactionId, "{\"requestStatus\":\"not-a-status\"}");
        status = response.status();
        response.dispose();
    }

    @When("the sender creates a {int} dollar payment")
    public void createDollarPayment(int amount) {
        createDatabaseDollarPayment(amount);
    }

    @When("the receiver patches the notification with an invalid read value")
    public void patchInvalidNotificationReadValue() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        List<Map<String, Object>> notifications =
                db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        String notificationId = canonical(notifications.get(0).get("id"));

        login(receiverOrPayer);
        APIResponse response = CucumberHooks.api.patch(
                "/notifications/" + notificationId, "{\"isRead\":\"not-a-boolean\"}");
        status = response.status();
        response.dispose();
    }

    @When("the sender sets the default privacy to private")
    public void setSenderDefaultPrivacy() {
        login(senderOrRequester);
        UpdateUserRequest update = new UpdateUserRequest();
        update.setId(senderOrRequester.id());
        update.setDefaultPrivacyLevel("private");
        assertThat(CucumberHooks.api.updateUser(update))
                .as("update default privacy status")
                .isEqualTo(HttpStatus.NO_CONTENT.getCode());
        CucumberHooks.api.getDatabase().awaitRowInBoth(
                "users", senderOrRequester.id(),
                row -> "private".equals(row.get("defaultPrivacyLevel")));
    }

    @When("the sender creates a private-default {int} dollar payment")
    public void createPrivateDefaultPayment(int amount) {
        CreateTransactionResponse response = CucumberHooks.api.createTransaction(
                "payment", String.valueOf(amount), "Private by default",
                senderOrRequester.id(), receiverOrPayer.id());
        assertThat(response.getStatusCode()).as("create transaction status")
                .isEqualTo(HttpStatus.OK.getCode());
        transactionId = response.getTransaction().getId();
    }

    @When("the sender creates a public transaction explicitly")
    public void createExplicitPublicTransaction() {
        login(senderOrRequester);
        String body = "{\"transactionType\":\"payment\",\"amount\":\"25\","
                + "\"description\":\"Explicit privacy override\","
                + "\"receiverId\":\"" + receiverOrPayer.id() + "\","
                + "\"privacyLevel\":\"public\"}";
        APIResponse response = CucumberHooks.api.post("/transactions", body);
        assertThat(response.status()).as("create transaction status")
                .isEqualTo(HttpStatus.OK.getCode());
        transactionId = JsonParser.parseString(response.text())
                .getAsJsonObject().getAsJsonObject("transaction").get("id").getAsString();
        response.dispose();
    }

    @Then("the invalid transaction status is {int}")
    public void validateInvalidTransactionStatus(int expected) {
        assertThat(status).isEqualTo(expected);
    }

    @And("transactions notifications and bank transfers counts are unchanged")
    public void validateAffectedCounts() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        for (String table : List.of("transactions", "notifications", "banktransfers")) {
            db.awaitTableInSync(table);
            assertThat(db.jsonCount(table)).as("JSON %s count", table)
                    .isEqualTo(jsonCountsBefore.get(table));
            assertThat(db.sqlCount(table)).as("SQLite %s count", table)
                    .isEqualTo(sqlCountsBefore.get(table));
        }
    }

    @And("both users retain their balances")
    public void validateInvalidTransactionBalances() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.assertFieldsInBoth("users", senderOrRequester.id(), Map.of("balance", "5000"));
        db.assertFieldsInBoth("users", receiverOrPayer.id(), Map.of("balance", "0"));
    }

    @Then("the invalid request status is {int}")
    public void validateInvalidRequestStatus(int expected) {
        assertThat(status).isEqualTo(expected);
    }

    @And("the transaction remains pending in both databases")
    public void validatePendingTransaction() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("transactions", transactionId);
        db.assertFieldsInBoth("transactions", transactionId,
                Map.of("status", "pending", "requestStatus", "pending"));
    }

    @And("the requester and payer balances remain unchanged")
    public void validateRequestBalances() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.assertFieldsInBoth("users", senderOrRequester.id(), Map.of("balance", "0"));
        db.assertFieldsInBoth("users", receiverOrPayer.id(), Map.of("balance", "5000"));
    }

    @And("the request notification remains unchanged")
    public void validateRequestNotification() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        List<Map<String, Object>> notifications =
                db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(notifications.get(0).get("status"))).isEqualTo("requested");
    }

    @And("no bank transfer is created for the request")
    public void validateNoRequestBankTransfer() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowsInBoth("banktransfers", "transactionId", transactionId, 0);
    }

    @Then("the invalid notification read status is {int}")
    public void validateInvalidNotificationStatus(int expected) {
        assertThat(status).isEqualTo(expected);
    }

    @And("the notification remains unread in both databases")
    public void validateUnreadNotification() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        List<Map<String, Object>> notifications =
                db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        String notificationId = canonical(notifications.get(0).get("id"));
        db.assertFieldsInBoth("notifications", notificationId, Map.of("isRead", "0"));
    }

    @Then("the private transaction privacy is stored in both databases")
    public void validatePrivateTransactionPrivacy() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("transactions", transactionId,
                row -> "private".equals(row.get("privacyLevel")));
        db.assertFieldsInBoth("transactions", transactionId,
                Map.of("privacyLevel", "private"));
    }

    @Then("the public transaction privacy is stored in both databases")
    public void validatePublicTransactionPrivacy() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("transactions", transactionId,
                row -> "public".equals(row.get("privacyLevel")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "senderId", senderOrRequester.id(),
                "receiverId", receiverOrPayer.id(),
                "amount", "2500",
                "status", "complete",
                "privacyLevel", "public"));
    }

    @Given("a new API user request and unchanged user counts")
    public void newApiUserRequestAndUserCounts() {
        createdUserRequest = new CreateUserRequest(2500L);
        captureUserCounts();
    }

    @Given("unchanged user counts")
    public void unchangedUserCounts() {
        captureUserCounts();
    }

    @When("the client creates this database validation user")
    public void clientCreatesDatabaseValidationUser() {
        createdUserResponse = CucumberHooks.api.createUser(createdUserRequest);
    }

    @Then("database validation user creation status is {int}")
    public void databaseValidationUserCreationStatusIs(int expectedStatus) {
        assertThat(createdUserResponse.getStatusCode())
                .as("User creation response status")
                .isEqualTo(expectedStatus);
    }

    @And("the created user is stored in both databases with a hashed password")
    public void createdUserStoredWithHashedPassword() {
        String id = createdUserResponse.getUser().getId();
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("users", id);
        db.assertFieldsInBoth("users", id, Map.of(
                "firstName", createdUserRequest.getFirstName(),
                "lastName", createdUserRequest.getLastName(),
                "username", createdUserRequest.getUsername(),
                "email", createdUserRequest.getEmail(),
                "balance", "2500"));
        for (Map<String, Object> row : db.rowsInBoth("users", id)) {
            assertThat(String.valueOf(row.get("password")))
                    .as("Stored password must be hashed")
                    .startsWith("$2")
                    .isNotEqualTo(createdUserRequest.getPassword());
        }
    }

    @When("the client submits an empty user request")
    public void clientSubmitsEmptyUserRequest() {
        APIResponse response = CucumberHooks.api.post("/users", "{}");
        try {
            status = response.status();
        } finally {
            response.dispose();
        }
    }

    @Then("the empty-user API response status is {int}")
    public void emptyUserApiResponseStatusIs(int expectedStatus) {
        assertThat(status).as("Empty-user response status").isEqualTo(expectedStatus);
    }

    @And("user counts remain unchanged in both databases")
    public void userCountsRemainUnchanged() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitTableInSync("users");
        assertThat(db.jsonCount("users")).as("JSON users count").isEqualTo(userJsonCountBefore);
        assertThat(db.sqlCount("users")).as("SQLite users count").isEqualTo(userSqlCountBefore);
    }

    @Then("the transaction and withdrawal are stored in both databases")
    public void transactionAndWithdrawalStoredInBothDatabases() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("transactions", transactionId,
                row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "senderId", senderOrRequester.id(),
                "receiverId", receiverOrPayer.id(),
                "amount", "5900",
                "description", "Database validation payment",
                "status", "complete"));
        List<Map<String, Object>> transfers =
                db.awaitRowsInBoth("banktransfers", "transactionId", transactionId, 1);
        assertThat(canonical(transfers.get(0).get("userId")))
                .as("Withdrawal account")
                .isEqualTo(senderOrRequester.id());
        assertThat(canonical(transfers.get(0).get("type")))
                .as("Transfer type")
                .isEqualTo("withdrawal");
        assertThat(canonical(transfers.get(0).get("amount")))
                .as("Withdrawal amount")
                .isEqualTo("4900");
        db.assertFieldsInBoth("users", senderOrRequester.id(), Map.of("balance", "0"));
        db.assertFieldsInBoth("users", receiverOrPayer.id(), Map.of("balance", "5900"));
        List<Map<String, Object>> notifications =
                db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(notifications.get(0).get("userId"))).isEqualTo(receiverOrPayer.id());
        assertThat(canonical(notifications.get(0).get("status"))).isEqualTo("received");
        assertThat(canonical(notifications.get(0).get("isRead"))).isEqualTo("0");
    }

    @Then("the transaction balances and absence of bank transfer are stored in both databases")
    public void transactionBalancesAndNoBankTransferStored() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("transactions", transactionId,
                row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("users", senderOrRequester.id(), Map.of("balance", "7700"));
        db.assertFieldsInBoth("users", receiverOrPayer.id(), Map.of("balance", "2300"));
        db.awaitRowsInBoth("banktransfers", "transactionId", transactionId, 0);
        assertThat(db.sqlRowsWhere("banktransfers", "userId", senderOrRequester.id()))
                .as("SQLite sender bank transfers").isEmpty();
        assertThat(db.jsonRowsWhere("banktransfers", "userId", senderOrRequester.id()))
                .as("JSON sender bank transfers").isEmpty();
    }

    @Given("a logged-in API user with a default account")
    public void loggedInApiUserWithDefaultAccount() {
        senderOrRequester = createAccount(0L);
        login(senderOrRequester);
    }

    @When("the user updates their account details")
    public void userUpdatesAccountDetails() {
        UpdateUserRequest update = new UpdateUserRequest();
        update.setId(senderOrRequester.id());
        update.setFirstName("Updated");
        update.setLastName("Person");
        update.setEmail("updated-" + senderOrRequester.request().getUsername() + "@example.com");
        update.setPhoneNumber("555-010-1234");
        update.setDefaultPrivacyLevel("private");
        status = CucumberHooks.api.updateUser(update);
    }

    @Then("the database user update status is {int}")
    public void databaseUserUpdateStatusIs(int expectedStatus) {
        assertThat(status).as("Database user update response status").isEqualTo(expectedStatus);
    }

    @And("the updated user fields match in both databases")
    public void updatedUserFieldsMatchInBothDatabases() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("users", senderOrRequester.id(),
                row -> "Updated".equals(row.get("firstName")));
        db.assertFieldsInBoth("users", senderOrRequester.id(), Map.of(
                "firstName", "Updated",
                "lastName", "Person",
                "email", "updated-" + senderOrRequester.request().getUsername() + "@example.com",
                "phoneNumber", "555-010-1234",
                "defaultPrivacyLevel", "private",
                "username", senderOrRequester.request().getUsername()));
    }

    @Given("a logged-in API user with no bank account")
    public void loggedInApiUserWithNoBankAccount() {
        senderOrRequester = createAccount(0L);
        login(senderOrRequester);
    }

    @When("the user creates and deletes a bank account")
    public void userCreatesAndDeletesBankAccount() {
        CreateBankAccountResponse created = CucumberHooks.api.createBankAccount(
                new CreateBankAccountRequest(
                        senderOrRequester.id(), "Sync Bank", "123456789", "987654321"));
        assertThat(created.getErrors()).as("GraphQL creation errors").isNull();
        bankAccountId = created.getData().getCreateBankAccount().getId();
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("bankaccounts", bankAccountId);
        db.assertFieldsInBoth("bankaccounts", bankAccountId, Map.of(
                "userId", senderOrRequester.id(),
                "bankName", "Sync Bank",
                "accountNumber", "123456789",
                "routingNumber", "987654321",
                "isDeleted", "0"));

        DeleteBankAccountResponse deleted = CucumberHooks.api.deleteBankAccount(bankAccountId);
        assertThat(deleted.getErrors()).as("GraphQL deletion errors").isNull();
    }

    @And("the bank account is soft-deleted in both databases")
    public void bankAccountSoftDeletedInBothDatabases() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("bankaccounts", bankAccountId,
                row -> Boolean.TRUE.equals(row.get("isDeleted")));
        db.assertFieldsInBoth("bankaccounts", bankAccountId, Map.of("isDeleted", "1"));
    }

    @Given("two API users with a logged-in owner")
    public void twoApiUsersWithLoggedInOwner() {
        senderOrRequester = createAccount(0L);
        receiverOrPayer = createAccount(0L);
        login(senderOrRequester);
    }

    @When("the owner adds and removes the other user as a contact")
    public void ownerAddsAndRemovesContact() {
        APIResponse created = CucumberHooks.api.post(
                "/contacts", "{\"contactUserId\":\"" + receiverOrPayer.id() + "\"}");
        try {
            assertThat(created.status()).as("Contact creation status").isEqualTo(200);
            contactId = JsonParser.parseString(created.text())
                    .getAsJsonObject().getAsJsonObject("contact").get("id").getAsString();
        } finally {
            created.dispose();
        }

        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("contacts", contactId);
        db.assertFieldsInBoth("contacts", contactId, Map.of(
                "userId", senderOrRequester.id(),
                "contactUserId", receiverOrPayer.id()));

        APIResponse removed = CucumberHooks.api.delete("/contacts/" + contactId);
        try {
            assertThat(removed.status()).as("Contact deletion status").isEqualTo(200);
        } finally {
            removed.dispose();
        }
    }

    @And("the contact is removed from both databases")
    public void contactRemovedFromBothDatabases() {
        CucumberHooks.api.getDatabase().awaitRowAbsentInBoth("contacts", contactId);
    }

    @When("the sender creates three payments of 10, 20, and 30 dollars")
    public void senderCreatesThreePayments() {
        login(senderOrRequester);
        transactionIds.clear();
        for (int dollars : List.of(10, 20, 30)) {
            CreateTransactionResponse response = CucumberHooks.api.createTransaction(
                    "payment", Integer.toString(dollars), "Payment " + dollars,
                    senderOrRequester.id(), receiverOrPayer.id());
            assertThat(response.getStatusCode()).as("Payment creation status").isEqualTo(200);
            transactionIds.add(response.getTransaction().getId());
        }
    }

    @Then("all payments and balances are stored in both databases")
    public void allPaymentsAndBalancesStored() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        List<Map<String, Object>> transactions = db.awaitRowsInBoth(
                "transactions", "senderId", senderOrRequester.id(), 3);
        assertThat(transactions)
                .extracting(row -> canonical(row.get("amount")))
                .containsExactlyInAnyOrder("1000", "2000", "3000");
        db.awaitRowInBoth("users", senderOrRequester.id(),
                row -> "94000".equals(canonical(row.get("balance"))));
        db.awaitRowInBoth("users", receiverOrPayer.id(),
                row -> "6000".equals(canonical(row.get("balance"))));
        db.assertFieldsInBoth("users", senderOrRequester.id(), Map.of("balance", "94000"));
        db.assertFieldsInBoth("users", receiverOrPayer.id(), Map.of("balance", "6000"));
        db.awaitRowsInBoth("notifications", "userId", receiverOrPayer.id(), 3);
    }

    @When("the payer accepts that database payment request")
    public void payerAcceptsDatabasePaymentRequest() {
        login(receiverOrPayer);
        status = CucumberHooks.api.updateTransactionRequestStatus(transactionId, "accepted");
    }

    @And("the accepted transaction balances and notifications are stored in both databases")
    public void acceptedTransactionBalancesAndNotificationsStored() {
        assertThat(status).as("Request acceptance status").isEqualTo(204);
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("transactions", transactionId,
                row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("transactions", transactionId,
                Map.of("status", "complete", "requestStatus", "accepted"));
        db.awaitRowInBoth("users", senderOrRequester.id(),
                row -> "1500".equals(canonical(row.get("balance"))));
        db.awaitRowInBoth("users", receiverOrPayer.id(),
                row -> "3500".equals(canonical(row.get("balance"))));
        db.assertFieldsInBoth("users", senderOrRequester.id(), Map.of("balance", "1500"));
        db.assertFieldsInBoth("users", receiverOrPayer.id(), Map.of("balance", "3500"));
        db.awaitRowsInBoth("notifications", "transactionId", transactionId, 2);
    }

    @When("the sender creates a 10 dollar payment and likes it")
    public void senderCreatesAndLikesPayment() {
        createDatabaseDollarPayment(10);
        assertThat(CucumberHooks.api.likeTransaction(
                LikeRequest.builder().transactionId(transactionId).build()).getStatusCode())
                .as("Like response status").isEqualTo(200);
    }

    @Then("the like and its notifications are stored in both databases")
    public void likeAndNotificationsStored() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        List<Map<String, Object>> likes = db.awaitRowsInBoth("likes", "transactionId", transactionId, 1);
        String likeId = canonical(likes.get(0).get("id"));
        db.assertFieldsInBoth("likes", likeId, Map.of(
                "userId", senderOrRequester.id(),
                "transactionId", transactionId));
        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "likeId", likeId, 2);
        assertThat(notifications).extracting(row -> canonical(row.get("userId")))
                .containsExactlyInAnyOrder(senderOrRequester.id(), receiverOrPayer.id());
        assertThat(notifications).extracting(row -> canonical(row.get("transactionId")))
                .containsOnly(transactionId);
    }

    @When("the sender creates a 10 dollar payment and comments on it")
    public void senderCreatesAndCommentsOnPayment() {
        createDatabaseDollarPayment(10);
        status = CucumberHooks.api.addComment(
                new CommentRequest(transactionId, "Thanks for the sync!")).getStatusCode();
    }

    @Then("the comment and its notifications are stored in both databases")
    public void commentAndNotificationsStored() {
        assertThat(status).as("Comment response status").isEqualTo(200);
        DualDatabase db = CucumberHooks.api.getDatabase();
        List<Map<String, Object>> comments = db.awaitRowsInBoth("comments", "transactionId", transactionId, 1);
        commentId = canonical(comments.get(0).get("id"));
        db.assertFieldsInBoth("comments", commentId, Map.of(
                "userId", senderOrRequester.id(),
                "transactionId", transactionId,
                "content", "Thanks for the sync!"));
        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "commentId", commentId, 2);
        assertThat(notifications).extracting(row -> canonical(row.get("userId")))
                .containsExactlyInAnyOrder(senderOrRequester.id(), receiverOrPayer.id());
    }

    @When("the sender creates a 10 dollar payment and the receiver marks its notification as read")
    public void senderCreatesPaymentAndReceiverMarksRead() {
        createDatabaseDollarPayment(10);
        DualDatabase db = CucumberHooks.api.getDatabase();
        List<Map<String, Object>> notifications =
                db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        String notificationId = canonical(notifications.get(0).get("id"));
        db.assertFieldsInBoth("notifications", notificationId, Map.of(
                "userId", receiverOrPayer.id(),
                "isRead", "0"));
        login(receiverOrPayer);
        APIResponse response = CucumberHooks.api.patch(
                "/notifications/" + notificationId, "{\"isRead\":true}");
        try {
            status = response.status();
        } finally {
            response.dispose();
        }
        transactionId = notificationId;
    }

    @Then("the read notification is stored in both databases")
    public void readNotificationStoredInBothDatabases() {
        assertThat(status).as("Notification update status").isEqualTo(204);
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitRowInBoth("notifications", transactionId,
                row -> Boolean.TRUE.equals(row.get("isRead")));
        db.assertFieldsInBoth("notifications", transactionId, Map.of("isRead", "1"));
    }

    private Account createAccount(long balance) {
        CreateUserRequest request = new CreateUserRequest(balance);
        CreateUserResponse response = CucumberHooks.api.createUser(request);
        assertThat(response.getStatusCode()).as("create user status")
                .isEqualTo(HttpStatus.CREATED.getCode());

        return new Account(request, response.getUser().getId());
    }

    private void login(Account account) {
        LoginResponse response = CucumberHooks.api.login(
                account.request().getUsername(), account.request().getPassword());
        assertThat(response.getStatusCode()).as("login status")
                .isEqualTo(HttpStatus.OK.getCode());
    }

    private void captureAffectedCounts() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        for (String table : List.of("transactions", "notifications", "banktransfers")) {
            db.awaitTableInSync(table);
            jsonCountsBefore.put(table, db.jsonCount(table));
            sqlCountsBefore.put(table, db.sqlCount(table));
        }
    }

    private void captureUserCounts() {
        DualDatabase db = CucumberHooks.api.getDatabase();
        db.awaitTableInSync("users");
        userJsonCountBefore = db.jsonCount("users");
        userSqlCountBefore = db.sqlCount("users");
    }

    private void createDatabaseDollarPayment(int amountInDollars) {
        login(senderOrRequester);
        CreateTransactionResponse response = CucumberHooks.api.createTransaction(
                "payment",
                BigDecimal.valueOf(amountInDollars).toPlainString(),
                "Database validation payment",
                senderOrRequester.id(),
                receiverOrPayer.id());
        assertThat(response.getStatusCode()).as("Payment creation status").isEqualTo(200);
        transactionId = response.getTransaction().getId();
    }
}
