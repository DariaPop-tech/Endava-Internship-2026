package database;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;
import com.microsoft.playwright.APIResponse;

import api.base.BaseApiTest;
import api.model.request.CommentRequest;
import api.model.request.CreateBankAccountRequest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateUserRequest;
import api.model.request.LikeRequest;
import api.model.request.UpdateUserRequest;
import api.model.response.CreateBankAccountResponse;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.DeleteBankAccountResponse;
import api.model.response.LoginResponse;
import framework.apiConfigs.HttpStatus;
import framework.sqlDatabase.support.DualDatabase;
import static framework.sqlDatabase.utils.RowComparisonUtils.canonical;

/**
 * Every test changes data through the RWA API and then verifies the result in BOTH databases:
 * the JSON database (the source of truth) and its SQLite mirror. Requires the RWA backend on API_BASE_URL.
 */
@Tag("database")
@DisplayName("API changes are stored in JSON and SQLite")
class ApiDatabaseValidationTest extends BaseApiTest {

    private DualDatabase db;

    @BeforeEach
    void connectDatabases() {
        db = new DualDatabase();
    }

    @AfterEach
    void disconnectDatabases() {
        db.close();
    }

    // ------ users

    @Test
    @DisplayName("Creating a user stores the same user in JSON and SQLite")
    void createdUserIsStoredInBothDatabases() {
        CreateUserRequest request = new CreateUserRequest(2500L);
        CreateUserResponse response = userApi.createUser(request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED.getCode());
        String userId = response.getUser().getId();

        db.awaitRowInBoth("users", userId);

        db.assertFieldsInBoth("users", userId, Map.of(
                "firstName", request.getFirstName(),
                "lastName", request.getLastName(),
                "username", request.getUsername(),
                "email", request.getEmail(),
                "balance", "2500"));
        for (Map<String, Object> row : db.rowsInBoth("users", userId)) {
            assertThat(String.valueOf(row.get("password")))
                    .as("password must be stored hashed")
                    .startsWith("$2")
                    .isNotEqualTo(request.getPassword());
        }
    }

    @Test
    @DisplayName("A rejected user creation changes neither database")
    void rejectedUserCreationLeavesBothDatabasesUnchanged() {
        db.awaitTableInSync("users");
        long jsonBefore = db.jsonCount("users");
        long sqlBefore = db.sqlCount("users");

        APIResponse response = restClient.post("/users", "{}");
        assertThat(response.status()).isEqualTo(422);
        response.dispose();

        db.awaitTableInSync("users");
        assertThat(db.jsonCount("users")).as("JSON users").isEqualTo(jsonBefore);
        assertThat(db.sqlCount("users")).as("SQLite users").isEqualTo(sqlBefore);
    }

    @Test
    @DisplayName("An invalid transaction creates no rows in either database")
    void invalidTransactionCreationDoesNotChangeEitherDatabase() {
        Account sender = newAccount(5000L);
        Account receiver = newAccount(0L);
        login(sender);

        String[] affectedTables = {"transactions", "notifications", "banktransfers"};
        Map<String, Long> jsonCountsBefore = new HashMap<>();
        Map<String, Long> sqlCountsBefore = new HashMap<>();
        for (String table : affectedTables) {
            db.awaitTableInSync(table);
            jsonCountsBefore.put(table, db.jsonCount(table));
            sqlCountsBefore.put(table, db.sqlCount(table));
        }

        CreateTransactionResponse response = transactionApi.createTransaction(new CreateTransactionRequest(
                "invalid", "25", "Invalid transaction type", sender.id(), receiver.id()));
        assertThat(response.getStatusCode()).as("invalid transaction status")
                .isEqualTo(422);

        for (String table : affectedTables) {
            db.awaitTableInSync(table);
            assertThat(db.jsonCount(table)).as("JSON %s count", table).isEqualTo(jsonCountsBefore.get(table));
            assertThat(db.sqlCount(table)).as("SQLite %s count", table).isEqualTo(sqlCountsBefore.get(table));
        }

        db.awaitRowInBoth("users", sender.id());
        db.awaitRowInBoth("users", receiver.id());
        db.assertFieldsInBoth("users", sender.id(), Map.of("balance", "5000"));
        db.assertFieldsInBoth("users", receiver.id(), Map.of("balance", "0"));
    }

    @Test
    @DisplayName("An invalid request status leaves both databases unchanged")
    void invalidRequestStatusPatchLeavesBothDatabasesUnchanged() {
        Account requester = newAccount(0L);
        Account payer = newAccount(5000L);
        login(requester);

        CreateTransactionResponse created = transactionApi.createTransaction(new CreateTransactionRequest(
                "request", "15", "Invalid request status test", requester.id(), payer.id()));
        assertThat(created.getStatusCode()).as("create request status").isEqualTo(HttpStatus.OK.getCode());
        String transactionId = created.getTransaction().getId();
        db.awaitRowInBoth("transactions", transactionId);
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "status", "pending",
                "requestStatus", "pending"));
        List<Map<String, Object>> requestNotifications =
                db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(requestNotifications.get(0).get("status"))).isEqualTo("requested");

        login(payer);
        APIResponse rejected = restClient.patch(
                "/transactions/" + transactionId, "{\"requestStatus\":\"not-a-status\"}");
        assertThat(rejected.status()).as("invalid request status code").isEqualTo(422);
        rejected.dispose();

        db.awaitRowInBoth("transactions", transactionId);
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "status", "pending",
                "requestStatus", "pending"));
        db.awaitRowInBoth("users", requester.id());
        db.awaitRowInBoth("users", payer.id());
        db.assertFieldsInBoth("users", requester.id(), Map.of("balance", "0"));
        db.assertFieldsInBoth("users", payer.id(), Map.of("balance", "5000"));
        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(notifications.get(0).get("status"))).isEqualTo("requested");
        db.awaitRowsInBoth("banktransfers", "transactionId", transactionId, 0);
    }

    @Test
    @DisplayName("Updating a user is synced to SQLite")
    void updatedUserIsSyncedToBothDatabases() {
        Account account = newAccount(0L);
        login(account);
        db.awaitRowInBoth("users", account.id());

        UpdateUserRequest update = new UpdateUserRequest();
        update.setId(account.id());
        update.setFirstName("Updated");
        update.setLastName("Person");
        update.setEmail("updated-" + account.request().getUsername() + "@example.com");
        update.setPhoneNumber("555-010-1234");
        update.setDefaultPrivacyLevel("private");
        assertThat(userApi.updateUserWithStatus(update)).isEqualTo(HttpStatus.NO_CONTENT.getCode());

        db.awaitRowInBoth("users", account.id(), row -> "Updated".equals(row.get("firstName")));

        db.assertFieldsInBoth("users", account.id(), Map.of(
                "firstName", "Updated",
                "lastName", "Person",
                "email", update.getEmail(),
                "phoneNumber", "555-010-1234",
                "defaultPrivacyLevel", "private",
                "username", account.request().getUsername()));
    }

    @Test
    @DisplayName("A transaction inherits the user's privacy default in both databases")
    void transactionInheritsUserDefaultPrivacyInBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        login(sender);

        UpdateUserRequest privacyUpdate = new UpdateUserRequest();
        privacyUpdate.setId(sender.id());
        privacyUpdate.setDefaultPrivacyLevel("private");
        assertThat(userApi.updateUserWithStatus(privacyUpdate))
                .as("update default privacy status")
                .isEqualTo(HttpStatus.NO_CONTENT.getCode());

        db.awaitRowInBoth("users", sender.id(), row -> "private".equals(row.get("defaultPrivacyLevel")));
        db.assertFieldsInBoth("users", sender.id(), Map.of("defaultPrivacyLevel", "private"));

        String transactionId = pay(sender, receiver, "25", "Private by default");
        db.awaitRowInBoth("transactions", transactionId, row -> "private".equals(row.get("privacyLevel")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of("privacyLevel", "private"));
    }

    @Test
    @DisplayName("An explicit transaction privacy level overrides the user default in both databases")
    void explicitTransactionPrivacyOverridesUserDefaultInBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        login(sender);

        UpdateUserRequest privacyUpdate = new UpdateUserRequest();
        privacyUpdate.setId(sender.id());
        privacyUpdate.setDefaultPrivacyLevel("private");
        assertThat(userApi.updateUserWithStatus(privacyUpdate))
                .as("update default privacy status")
                .isEqualTo(HttpStatus.NO_CONTENT.getCode());
        db.awaitRowInBoth("users", sender.id(), row -> "private".equals(row.get("defaultPrivacyLevel")));

        String requestBody = "{\"transactionType\":\"payment\",\"amount\":\"25\","
                + "\"description\":\"Explicit privacy override\","
                + "\"receiverId\":\"" + receiver.id() + "\","
                + "\"privacyLevel\":\"public\"}";
        APIResponse created = restClient.post("/transactions", requestBody);
        assertThat(created.status()).as("create transaction status").isEqualTo(HttpStatus.OK.getCode());
        String transactionId = JsonParser.parseString(created.text())
                .getAsJsonObject().getAsJsonObject("transaction").get("id").getAsString();
        created.dispose();

        db.awaitRowInBoth("transactions", transactionId, row -> "public".equals(row.get("privacyLevel")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "senderId", sender.id(),
                "receiverId", receiver.id(),
                "amount", "2500",
                "status", "complete",
                "privacyLevel", "public"));
    }

   // ------  bank accounts

    @Test
    @DisplayName("Creating and deleting a bank account is synced to SQLite")
    void bankAccountCreationAndSoftDeleteAreSyncedToBothDatabases() {
        Account account = newAccount(0L);
        login(account);

        CreateBankAccountResponse created = bankAccountApi.createBankAccount(
                new CreateBankAccountRequest(account.id(), "Sync Bank", "123456789", "987654321"));
        assertThat(created.getErrors()).as("GraphQL errors").isNull();
        String bankAccountId = created.getData().getCreateBankAccount().getId();

        db.awaitRowInBoth("bankaccounts", bankAccountId);
        db.assertFieldsInBoth("bankaccounts", bankAccountId, Map.of(
                "userId", account.id(),
                "bankName", "Sync Bank",
                "accountNumber", "123456789",
                "routingNumber", "987654321",
                "isDeleted", "0"));

        DeleteBankAccountResponse deleted = bankAccountApi.deleteBankAccount(bankAccountId);
        assertThat(deleted.getErrors()).as("GraphQL errors").isNull();

        db.awaitRowInBoth("bankaccounts", bankAccountId, row -> Boolean.TRUE.equals(row.get("isDeleted")));
        db.assertFieldsInBoth("bankaccounts", bankAccountId, Map.of("isDeleted", "1"));
    }

    // ------ contacts

    @Test
    @DisplayName("Adding and removing a contact is synced to SQLite")
    void contactCreationAndRemovalAreSyncedToBothDatabases() {
        Account owner = newAccount(0L);
        Account contactUser = newAccount(0L);
        login(owner);

        APIResponse created = restClient.post("/contacts", "{\"contactUserId\":\"" + contactUser.id() + "\"}");
        assertThat(created.status()).isEqualTo(HttpStatus.OK.getCode());
        String contactId = JsonParser.parseString(created.text())
                .getAsJsonObject().getAsJsonObject("contact").get("id").getAsString();
        created.dispose();

        db.awaitRowInBoth("contacts", contactId);
        db.assertFieldsInBoth("contacts", contactId, Map.of("userId", owner.id(), "contactUserId", contactUser.id()));

        APIResponse removed = restClient.delete("/contacts/" + contactId);
        assertThat(removed.status()).isEqualTo(HttpStatus.OK.getCode());
        removed.dispose();

        db.awaitRowAbsentInBoth("contacts", contactId);
    }

    // ------ payments and requests

    @Test
    @DisplayName("A payment that needs a bank withdrawal is synced to SQLite")
    void paymentWithInsufficientBalanceIsSyncedToBothDatabases() {
        Account sender = newAccount(1000L);
        Account receiver = newAccount(0L);
        login(sender);

        String transactionId = pay(sender, receiver, "59", "Withdrawal payment");

        db.awaitRowInBoth("transactions", transactionId, row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "senderId", sender.id(),
                "receiverId", receiver.id(),
                "amount", "5900",
                "description", "Withdrawal payment",
                "status", "complete"));

        List<Map<String, Object>> transfers = db.awaitRowsInBoth("banktransfers", "transactionId", transactionId, 1);
        assertThat(canonical(transfers.get(0).get("userId"))).isEqualTo(sender.id());
        assertThat(canonical(transfers.get(0).get("type"))).isEqualTo("withdrawal");
        assertThat(canonical(transfers.get(0).get("amount"))).isEqualTo("4900");

        db.awaitRowInBoth("users", sender.id(), row -> "0".equals(canonical(row.get("balance"))));
        db.awaitRowInBoth("users", receiver.id(), row -> "5900".equals(canonical(row.get("balance"))));
        db.assertFieldsInBoth("users", sender.id(), Map.of("balance", "0"));
        db.assertFieldsInBoth("users", receiver.id(), Map.of("balance", "5900"));

        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(notifications.get(0).get("userId"))).isEqualTo(receiver.id());
        assertThat(canonical(notifications.get(0).get("status"))).isEqualTo("received");
        assertThat(canonical(notifications.get(0).get("isRead"))).isEqualTo("0");
    }

    @Test
    @DisplayName("A payment covered by the balance moves money without a bank transfer")
    void paymentWithSufficientBalanceIsSyncedToBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        login(sender);

        String transactionId = pay(sender, receiver, "23", "Covered payment");

        db.awaitRowInBoth("transactions", transactionId, row -> "complete".equals(row.get("status")));
        db.awaitRowInBoth("users", sender.id(), row -> "7700".equals(canonical(row.get("balance"))));
        db.awaitRowInBoth("users", receiver.id(), row -> "2300".equals(canonical(row.get("balance"))));
        db.assertFieldsInBoth("users", sender.id(), Map.of("balance", "7700"));
        db.assertFieldsInBoth("users", receiver.id(), Map.of("balance", "2300"));

        db.awaitRowsInBoth("banktransfers", "transactionId", transactionId, 0);
        assertThat(db.sqlRowsWhere("banktransfers", "userId", sender.id())).as("SQLite bank transfers").isEmpty();
        assertThat(db.jsonRowsWhere("banktransfers", "userId", sender.id())).as("JSON bank transfers").isEmpty();
    }

    @Test
    @DisplayName("Several payments are all present in both databases")
    void multiplePaymentsAreSyncedToBothDatabases() {
        Account sender = newAccount(100000L);
        Account receiver = newAccount(0L);
        login(sender);

        for (int i = 1; i <= 3; i++) {
            pay(sender, receiver, String.valueOf(i * 10), "Payment " + i);
        }

        List<Map<String, Object>> transactions = db.awaitRowsInBoth("transactions", "senderId", sender.id(), 3);
        assertThat(transactions).extracting(row -> canonical(row.get("amount")))
                .containsExactlyInAnyOrder("1000", "2000", "3000");
        db.awaitRowInBoth("users", sender.id(), row -> "94000".equals(canonical(row.get("balance"))));
        db.awaitRowInBoth("users", receiver.id(), row -> "6000".equals(canonical(row.get("balance"))));
        db.awaitRowsInBoth("notifications", "userId", receiver.id(), 3);
    }

    @Test
    @DisplayName("A request and its acceptance are synced to SQLite")
    void requestAcceptanceIsSyncedToBothDatabases() {
        Account requester = newAccount(0L);
        Account payer = newAccount(5000L);
        login(requester);

        CreateTransactionResponse created = transactionApi.createTransaction(new CreateTransactionRequest(
                "request", "15", "Please pay", requester.id(), payer.id()));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.OK.getCode());
        String transactionId = created.getTransaction().getId();

        db.awaitRowInBoth("transactions", transactionId);
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "senderId", requester.id(),
                "receiverId", payer.id(),
                "amount", "1500",
                "status", "pending",
                "requestStatus", "pending"));
        List<Map<String, Object>> requestNotifications = db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(requestNotifications.get(0).get("userId"))).isEqualTo(payer.id());
        assertThat(canonical(requestNotifications.get(0).get("status"))).isEqualTo("requested");

        login(payer);
        APIResponse accepted = restClient.patch("/transactions/" + transactionId, "{\"requestStatus\":\"accepted\"}");
        assertThat(accepted.status()).isEqualTo(HttpStatus.NO_CONTENT.getCode());
        accepted.dispose();

        db.awaitRowInBoth("transactions", transactionId, row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of("status", "complete", "requestStatus", "accepted"));
        db.awaitRowInBoth("users", requester.id(), row -> "1500".equals(canonical(row.get("balance"))));
        db.awaitRowInBoth("users", payer.id(), row -> "3500".equals(canonical(row.get("balance"))));
        db.assertFieldsInBoth("users", requester.id(), Map.of("balance", "1500"));
        db.assertFieldsInBoth("users", payer.id(), Map.of("balance", "3500"));
        db.awaitRowsInBoth("notifications", "transactionId", transactionId, 2);
    }

    // ------ likes, comments, notifications

    @Test
    @DisplayName("A like and its notification are synced to SQLite")
    void likeIsSyncedToBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        login(sender);
        String transactionId = pay(sender, receiver, "10", "Likeable payment");

        assertThat(likeApi.likeTransaction(LikeRequest.builder().transactionId(transactionId).build()).getStatusCode())
                .isEqualTo(HttpStatus.OK.getCode());

        List<Map<String, Object>> likes = db.awaitRowsInBoth("likes", "transactionId", transactionId, 1);
        String likeId = canonical(likes.get(0).get("id"));
        db.assertFieldsInBoth("likes", likeId, Map.of("userId", sender.id(), "transactionId", transactionId));

        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "likeId", likeId, 2);
        assertThat(notifications).extracting(row -> canonical(row.get("userId")))
                .containsExactlyInAnyOrder(sender.id(), receiver.id());
        assertThat(notifications).extracting(row -> canonical(row.get("transactionId")))
                .containsOnly(transactionId);
    }

    @Test
    @DisplayName("A comment and its notification are synced to SQLite")
    void commentIsSyncedToBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        login(sender);
        String transactionId = pay(sender, receiver, "10", "Commented payment");

        assertThat(commentApi.addComment(new CommentRequest(transactionId, "Thanks for the sync!")).getStatusCode())
                .isEqualTo(HttpStatus.OK.getCode());

        List<Map<String, Object>> comments = db.awaitRowsInBoth("comments", "transactionId", transactionId, 1);
        String commentId = canonical(comments.get(0).get("id"));
        db.assertFieldsInBoth("comments", commentId, Map.of(
                "userId", sender.id(),
                "transactionId", transactionId,
                "content", "Thanks for the sync!"));

        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "commentId", commentId, 2);
        assertThat(notifications).extracting(row -> canonical(row.get("userId")))
                .containsExactlyInAnyOrder(sender.id(), receiver.id());
    }

    @Test
    @DisplayName("Marking a notification as read is synced to SQLite")
    void notificationReadStateIsSyncedToBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        login(sender);
        String transactionId = pay(sender, receiver, "10", "Notification payment");

        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        String notificationId = canonical(notifications.get(0).get("id"));
        db.assertFieldsInBoth("notifications", notificationId, Map.of("isRead", "0"));

        login(receiver);
        APIResponse read = restClient.patch("/notifications/" + notificationId, "{\"isRead\":true}");
        assertThat(read.status()).isEqualTo(HttpStatus.NO_CONTENT.getCode());
        read.dispose();

        db.awaitRowInBoth("notifications", notificationId, row -> Boolean.TRUE.equals(row.get("isRead")));
        db.assertFieldsInBoth("notifications", notificationId, Map.of("isRead", "1"));
    }

    @Test
    @DisplayName("An invalid notification read value changes neither database")
    void invalidNotificationReadValueLeavesBothDatabasesUnchanged() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        login(sender);
        String transactionId = pay(sender, receiver, "10", "Notification validation payment");

        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        String notificationId = canonical(notifications.get(0).get("id"));
        db.assertFieldsInBoth("notifications", notificationId, Map.of(
                "userId", receiver.id(),
                "isRead", "0"));

        login(receiver);
        APIResponse rejected = restClient.patch(
                "/notifications/" + notificationId, "{\"isRead\":\"not-a-boolean\"}");
        assertThat(rejected.status()).as("invalid notification read status").isEqualTo(422);
        rejected.dispose();

        db.awaitRowInBoth("notifications", notificationId);
        db.assertFieldsInBoth("notifications", notificationId, Map.of("isRead", "0"));
        db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
    }

    // ------ helpers

    private record Account(CreateUserRequest request, String id) {
    }

    private Account newAccount(long balance) {
        CreateUserRequest request = new CreateUserRequest(balance);
        CreateUserResponse response = userApi.createUser(request);
        assertThat(response.getStatusCode()).as("create user status").isEqualTo(HttpStatus.CREATED.getCode());
        return new Account(request, response.getUser().getId());
    }

    private void login(Account account) {
        LoginResponse response = loginApi.login(account.request().getUsername(), account.request().getPassword());
        assertThat(response.getStatusCode()).as("login status").isEqualTo(HttpStatus.OK.getCode());
    }

    /** Creates a payment as the currently logged in sender and returns the transaction id. */
    private String pay(Account sender, Account receiver, String amountInUnits, String description) {
        CreateTransactionResponse response = transactionApi.createTransaction(new CreateTransactionRequest(
                "payment", amountInUnits, description, sender.id(), receiver.id()));
        assertThat(response.getStatusCode()).as("create transaction status").isEqualTo(HttpStatus.OK.getCode());
        return response.getTransaction().getId();
    }
}
