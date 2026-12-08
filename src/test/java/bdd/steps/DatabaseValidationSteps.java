package bdd.steps;

import api.model.request.CreateTransactionRequest;
import api.model.request.CreateUserRequest;
import api.model.request.UpdateUserRequest;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import bdd.hooks.CucumberHooks;
import com.google.gson.JsonParser;
import com.microsoft.playwright.APIResponse;
import framework.apiConfigs.HttpStatus;
import framework.sqlDatabase.support.DualDatabase;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static framework.sqlDatabase.utils.RowComparisonUtils.canonical;
import static org.assertj.core.api.Assertions.assertThat;

public class DatabaseValidationSteps {

    private Account senderOrRequester;
    private Account receiverOrPayer;
    private String transactionId;
    private int status;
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
        login(senderOrRequester);
        CreateTransactionResponse response = CucumberHooks.api.createTransaction(
                "payment", String.valueOf(amount), "Notification validation payment",
                senderOrRequester.id(), receiverOrPayer.id());
        assertThat(response.getStatusCode()).as("create transaction status")
                .isEqualTo(HttpStatus.OK.getCode());
        transactionId = response.getTransaction().getId();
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
}
