package database;

import api.model.request.CreateBankAccountRequest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateUserRequest;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import framework.apiConfigs.HttpStatus;
import framework.config.ConfigManager;
import framework.sqlDatabase.support.DualDatabase;
import hybrid.base.HybridBaseTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static framework.sqlDatabase.utils.RowComparisonUtils.canonical;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every test changes data through the RWA web UI and then verifies the result in BOTH databases:
 * the JSON database (the source of truth) and its SQLite mirror.
 * Test accounts are created through the API (with a bank account, so the onboarding dialog does not appear);
 * the action under test is always performed in the browser. Requires the RWA frontend and backend.
 */
@Tag("database")
@DisplayName("UI changes are stored in JSON and SQLite")
class UiDatabaseValidationTest extends HybridBaseTest {

    private static final String APP_URL = "http://localhost:3000";

    private DualDatabase db;

    @BeforeEach
    void connectDatabases() {
        db = new DualDatabase();
    }

    @AfterEach
    void disconnectDatabases() {
        db.close();
    }

    @Test
    @DisplayName("Signing up in the UI stores the user in JSON and SQLite")
    void uiSignUpIsStoredInBothDatabases() {
        CreateUserRequest newUser = new CreateUserRequest();

        page.navigate(APP_URL + "/signup");
        page.locator("#firstName").fill(newUser.getFirstName());
        page.locator("#lastName").fill(newUser.getLastName());
        page.locator("#username").fill(newUser.getUsername());
        page.locator("#password").fill(newUser.getPassword());
        page.locator("#confirmPassword").fill(newUser.getPassword());
        page.locator("[data-test='signup-submit']").click();

        List<Map<String, Object>> users = db.awaitRowsInBoth("users", "username", newUser.getUsername(), 1);
        String userId = canonical(users.get(0).get("id"));
        db.assertFieldsInBoth("users", userId, Map.of(
                "firstName", newUser.getFirstName(),
                "lastName", newUser.getLastName(),
                "username", newUser.getUsername(),
                "balance", "0"));
    }

    @Test
    @DisplayName("A payment made in the UI is stored in JSON and SQLite")
    void uiPaymentIsStoredInBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);

        uiLogin(sender);
        submitNewTransaction(receiver, "25", "UI payment " + sender.username(), "submit-payment");

        List<Map<String, Object>> transactions = db.awaitRowsInBoth("transactions", "senderId", sender.id(), 1);
        String transactionId = canonical(transactions.get(0).get("id"));
        db.awaitRowInBoth("transactions", transactionId, row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "senderId", sender.id(),
                "receiverId", receiver.id(),
                "amount", "2500",
                "description", "UI payment " + sender.username(),
                "status", "complete"));

        db.awaitRowInBoth("users", sender.id(), row -> "7500".equals(canonical(row.get("balance"))));
        db.awaitRowInBoth("users", receiver.id(), row -> "2500".equals(canonical(row.get("balance"))));
        db.assertFieldsInBoth("users", sender.id(), Map.of("balance", "7500"));
        db.assertFieldsInBoth("users", receiver.id(), Map.of("balance", "2500"));

        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(notifications.get(0).get("userId"))).isEqualTo(receiver.id());
        assertThat(canonical(notifications.get(0).get("status"))).isEqualTo("received");
    }

    @Test
    @DisplayName("A request made in the UI and accepted in the UI is stored in JSON and SQLite")
    void uiRequestAndAcceptanceAreStoredInBothDatabases() {
        Account requester = newAccount(0L);
        Account payer = newAccount(5000L);

        uiLogin(requester);
        submitNewTransaction(payer, "15", "UI request " + requester.username(), "submit-request");

        List<Map<String, Object>> transactions = db.awaitRowsInBoth("transactions", "senderId", requester.id(), 1);
        String transactionId = canonical(transactions.get(0).get("id"));
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "receiverId", payer.id(),
                "amount", "1500",
                "status", "pending",
                "requestStatus", "pending"));
        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(notifications.get(0).get("userId"))).isEqualTo(payer.id());
        assertThat(canonical(notifications.get(0).get("status"))).isEqualTo("requested");

        startNewBrowserSession();
        uiLogin(payer);
        page.navigate(APP_URL + "/transaction/" + transactionId);
        page.locator("[data-test='transaction-accept-request-" + transactionId + "']").click();

        db.awaitRowInBoth("transactions", transactionId, row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of("status", "complete", "requestStatus", "accepted"));
        db.awaitRowInBoth("users", requester.id(), row -> "1500".equals(canonical(row.get("balance"))));
        db.awaitRowInBoth("users", payer.id(), row -> "3500".equals(canonical(row.get("balance"))));
        db.assertFieldsInBoth("users", requester.id(), Map.of("balance", "1500"));
        db.assertFieldsInBoth("users", payer.id(), Map.of("balance", "3500"));
    }

    @Test
    @DisplayName("A like and a comment added in the UI are stored in JSON and SQLite")
    void uiLikeAndCommentAreStoredInBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        String transactionId = apiPayment(sender, receiver, "10", "Payment to react to");

        uiLogin(sender);
        page.navigate(APP_URL + "/transaction/" + transactionId);

        page.locator("[data-test='transaction-like-button-" + transactionId + "']").click();
        List<Map<String, Object>> likes = db.awaitRowsInBoth("likes", "transactionId", transactionId, 1);
        String likeId = canonical(likes.get(0).get("id"));
        db.assertFieldsInBoth("likes", likeId, Map.of("userId", sender.id(), "transactionId", transactionId));
        db.awaitRowsInBoth("notifications", "likeId", likeId, 2);

        Locator commentInput = page.locator("[data-test='transaction-comment-input-" + transactionId + "']");
        commentInput.fill("Commented from the UI");
        commentInput.press("Enter");
        List<Map<String, Object>> comments = db.awaitRowsInBoth("comments", "transactionId", transactionId, 1);
        String commentId = canonical(comments.get(0).get("id"));
        db.assertFieldsInBoth("comments", commentId, Map.of(
                "userId", sender.id(),
                "transactionId", transactionId,
                "content", "Commented from the UI"));
        db.awaitRowsInBoth("notifications", "commentId", commentId, 2);
    }

    @Test
    @DisplayName("A notification marked as read in the UI is stored in JSON and SQLite")
    void uiNotificationReadStateIsStoredInBothDatabases() {
        Account sender = newAccount(10000L);
        Account receiver = newAccount(0L);
        String transactionId = apiPayment(sender, receiver, "10", "Payment with a notification");
        List<Map<String, Object>> notifications = db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        String notificationId = canonical(notifications.get(0).get("id"));
        db.assertFieldsInBoth("notifications", notificationId, Map.of("userId", receiver.id(), "isRead", "0"));

        uiLogin(receiver);
        page.navigate(APP_URL + "/notifications");
        page.locator("[data-test='notification-mark-read-" + notificationId + "']").click();

        db.awaitRowInBoth("notifications", notificationId, row -> Boolean.TRUE.equals(row.get("isRead")));
        db.assertFieldsInBoth("notifications", notificationId, Map.of("isRead", "1"));
    }

    @Test
    @DisplayName("A bank account created in the onboarding dialog is stored in JSON and SQLite")
    void uiBankAccountCreationIsStoredInBothDatabases() {
        CreateUserRequest request = new CreateUserRequest();
        CreateUserResponse created = userApi.createUser(request);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED.getCode());
        String userId = created.getUser().getId();

        uiLogin(request.getUsername(), request.getPassword(), false);
        page.locator("[data-test='user-onboarding-next']").click();
        page.locator("[data-test='bankaccount-bankName-input'] input").fill("UI Sync Bank");
        page.locator("[data-test='bankaccount-routingNumber-input'] input").fill("987654321");
        page.locator("[data-test='bankaccount-accountNumber-input'] input").fill("123456789");
        page.locator("[data-test='bankaccount-submit']").click();

        List<Map<String, Object>> accounts = db.awaitRowsInBoth("bankaccounts", "userId", userId, 1);
        String bankAccountId = canonical(accounts.get(0).get("id"));
        db.assertFieldsInBoth("bankaccounts", bankAccountId, Map.of(
                "bankName", "UI Sync Bank",
                "routingNumber", "987654321",
                "accountNumber", "123456789",
                "isDeleted", "0"));
    }

    @Test
    @DisplayName("A bank account deleted in the UI is marked deleted in JSON and SQLite")
    void uiBankAccountDeletionIsStoredInBothDatabases() {
        Account owner = newAccount(0L);
        List<Map<String, Object>> accounts = db.awaitRowsInBoth("bankaccounts", "userId", owner.id(), 1);
        String bankAccountId = canonical(accounts.get(0).get("id"));

        uiLogin(owner);
        page.navigate(APP_URL + "/bankaccounts");
        page.locator("[data-test='bankaccount-list-item-" + bankAccountId + "'] [data-test='bankaccount-delete']").click();

        db.awaitRowInBoth("bankaccounts", bankAccountId, row -> Boolean.TRUE.equals(row.get("isDeleted")));
        db.assertFieldsInBoth("bankaccounts", bankAccountId, Map.of("isDeleted", "1"));
    }

    // ---------------------------------------------------------------- helpers

    private record Account(CreateUserRequest request, String id) {
        String username() {
            return request.getUsername();
        }
    }

    /** Creates a user through the API and gives it a bank account so the UI shows no onboarding dialog. */
    private Account newAccount(long balance) {
        CreateUserRequest request = new CreateUserRequest(balance);
        CreateUserResponse response = userApi.createUser(request);
        assertThat(response.getStatusCode()).as("create user status").isEqualTo(HttpStatus.CREATED.getCode());
        String userId = response.getUser().getId();

        apiLogin(request);
        assertThat(bankAccountApi.createBankAccount(
                new CreateBankAccountRequest(userId, "Setup Bank", "123456789", "987654321")).getErrors())
                .as("bank account creation errors").isNull();
        return new Account(request, userId);
    }

    private void apiLogin(CreateUserRequest request) {
        LoginResponse login = loginApi.login(request.getUsername(), request.getPassword());
        assertThat(login.getStatusCode()).as("API login status").isEqualTo(HttpStatus.OK.getCode());
    }

    private String apiPayment(Account sender, Account receiver, String amountInUnits, String description) {
        apiLogin(sender.request());
        CreateTransactionResponse response = transactionApi.createTransaction(new CreateTransactionRequest(
                "payment", amountInUnits, description, sender.id(), receiver.id()));
        assertThat(response.getStatusCode()).as("create transaction status").isEqualTo(HttpStatus.OK.getCode());
        return response.getTransaction().getId();
    }

    /** Replaces the browser context so the next login starts without the previous user's session. */
    private void startNewBrowserSession() {
        context.close();
        context = browserManager.createContext();
        page = context.newPage();
        page.setDefaultTimeout(ConfigManager.getInt("timeout.default"));
    }

    private void uiLogin(Account account) {
        uiLogin(account.username(), account.request().getPassword(), true);
    }

    private void uiLogin(String username, String password, boolean waitForTransactionList) {
        page.navigate(APP_URL + "/signin");
        page.locator("#username").fill(username);
        page.getByLabel("Password").fill(password);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign In")).click();
        if (waitForTransactionList) {
            page.locator("[data-test='transaction-list']").waitFor();
        }
    }

    /** Opens the new transaction page, picks the other user and submits a payment or a request. */
    private void submitNewTransaction(Account other, String amountInUnits, String description, String submitButton) {
        page.navigate(APP_URL + "/transaction/new");
        page.locator("[data-test='user-list-search-input']").fill(other.request().getFirstName());
        page.locator("[data-test='user-list-item-" + other.id() + "']").click();
        page.locator("[data-test='transaction-create-amount-input'] input").fill(amountInUnits);
        page.locator("[data-test='transaction-create-description-input'] input").fill(description);
        page.locator("[data-test='transaction-create-" + submitButton + "']").click();
        page.locator("[data-test='new-transaction-return-to-transactions']").waitFor();
    }
}
