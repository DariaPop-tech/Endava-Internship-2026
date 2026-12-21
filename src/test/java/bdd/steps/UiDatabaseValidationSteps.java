package bdd.steps;

import api.model.request.CreateBankAccountRequest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateUserRequest;
import api.model.response.CreateBankAccountResponse;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.GetTransactionResponse;
import api.model.response.LoginResponse;
import bdd.hooks.CucumberHooks;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import framework.apiConfigs.HttpStatus;
import framework.config.ConfigManager;
import framework.sqlDatabase.support.DualDatabase;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.assertj.core.api.SoftAssertions;
import ui.pages.HomePage;
import ui.pages.TransactionDetailPage;

import java.util.List;
import java.util.Map;

import static framework.sqlDatabase.utils.RowComparisonUtils.canonical;
import static org.assertj.core.api.Assertions.assertThat;

public class UiDatabaseValidationSteps {

    private static final String BANK_NAME = "UI Sync Bank";
    private static final String ROUTING_NUMBER = "987654321";
    private static final String ACCOUNT_NUMBER = "123456789";

    private Account sender;
    private Account receiver;
    private Account current;
    private CreateUserRequest signupRequest;
    private String transactionId;
    private String bankAccountId;
    private String notificationId;
    private String likeId;
    private String commentId;
    private String transactionDescription;
    private int transactionAmount;

    private record Account(CreateUserRequest request, String id) {
    }

    @Given("the user opens the signup page")
    public void userOpensSignupPage() {
        CucumberHooks.ui.currentPage().navigate(appUrl() + "/signup");
    }

    @When("the user signs up with generated details")
    public void userSignsUpWithGeneratedDetails() {
        signupRequest = new CreateUserRequest();
        Page page = CucumberHooks.ui.currentPage();
        page.locator("#firstName").fill(signupRequest.getFirstName());
        page.locator("#lastName").fill(signupRequest.getLastName());
        page.locator("#username").fill(signupRequest.getUsername());
        page.locator("#password").fill(signupRequest.getPassword());
        page.locator("#confirmPassword").fill(signupRequest.getPassword());
        page.locator("[data-test='signup-submit']").click();
    }

    @Then("the new user can log in through the API")
    public void newUserCanLogInThroughApi() {
        LoginResponse response = CucumberHooks.api.login(
                signupRequest.getUsername(), signupRequest.getPassword());
        assertThat(response.getStatusCode())
                .as("signup account API login status")
                .isEqualTo(HttpStatus.OK.getCode());
        assertThat(response.getUser())
                .as("user returned for signup account")
                .isNotNull();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.getUser().getUsername())
                .as("authenticated username")
                .isEqualTo(signupRequest.getUsername());
        softly.assertThat(response.getUser().getFirstName())
                .as("authenticated first name")
                .isEqualTo(signupRequest.getFirstName());
        softly.assertThat(response.getUser().getLastName())
                .as("authenticated last name")
                .isEqualTo(signupRequest.getLastName());
        softly.assertThat(response.getUser().getBalance())
                .as("new user's balance")
                .isZero();
        softly.assertAll();
    }

    @Then("the new user is stored in both databases")
    public void newUserStoredInBothDatabases() {
        List<Map<String, Object>> rows = database().awaitRowsInBoth(
                "users", "username", signupRequest.getUsername(), 1);
        String userId = canonical(rows.get(0).get("id"));
        database().assertFieldsInBoth("users", userId, Map.of(
                "firstName", signupRequest.getFirstName(),
                "lastName", signupRequest.getLastName(),
                "username", signupRequest.getUsername(),
                "balance", "0"));
    }

    @Given("two UI test accounts with balances {long} and {long}")
    public void twoUiTestAccountsWithBalances(long senderBalance, long receiverBalance) {
        sender = createAccount(senderBalance, true);
        receiver = createAccount(receiverBalance, true);
    }

    @When("the sender makes a {int} dollar payment to the receiver in the UI")
    public void senderMakesPaymentToReceiverInUi(int amount) {
        uiLogin(sender, true);
        transactionAmount = amount;
        transactionDescription = "UI payment " + sender.request().getUsername();
        submitUiTransaction(receiver, Integer.toString(amount), transactionDescription, "submit-payment");
        List<Map<String, Object>> transactions = database().awaitRowsInBoth(
                "transactions", "senderId", sender.id(), 1);
        transactionId = canonical(transactions.get(0).get("id"));
    }

    @Then("the payment is visible in Mine")
    public void paymentVisibleInMine() {
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl());
        page.locator("[data-test='transaction-list']").waitFor();
        HomePage homePage = new HomePage();
        homePage.init(page);
        homePage.selectMineTab();

        TransactionDetailPage detailPage = homePage.openTransaction(transactionDescription);
        assertThat(detailPage.isTransactionVisible())
                .as("UI-created transaction detail")
                .isTrue();
        assertThat(detailPage.hasNote(transactionDescription))
                .as("UI-created transaction description")
                .isTrue();
        assertThat(detailPage.hasAmount(String.format("$%d.00", transactionAmount)))
                .as("UI-created transaction amount")
                .isTrue();
    }

    @And("the sender can retrieve the payment through the API")
    public void senderCanRetrievePaymentThroughApi() {
        LoginResponse login = CucumberHooks.api.login(
                sender.request().getUsername(), sender.request().getPassword());
        assertThat(login.getStatusCode())
                .as("sender API login status")
                .isEqualTo(HttpStatus.OK.getCode());

        GetTransactionResponse response = CucumberHooks.api.getTransaction(transactionId);
        assertThat(response.getStatusCode())
                .as("transaction retrieval status")
                .isEqualTo(HttpStatus.OK.getCode());
        assertThat(response.getTransaction())
                .as("retrieved transaction")
                .isNotNull();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.getTransaction().getAmount())
                .as("transaction amount in cents")
                .isEqualTo(transactionAmount * 100L);
        softly.assertThat(response.getTransaction().getDescription())
                .as("transaction description")
                .isEqualTo(transactionDescription);
        softly.assertThat(response.getTransaction().getSenderId())
                .as("transaction sender")
                .isEqualTo(sender.id());
        softly.assertThat(response.getTransaction().getReceiverId())
                .as("transaction receiver")
                .isEqualTo(receiver.id());
        softly.assertThat(response.getTransaction().getStatus())
                .as("transaction status")
                .isEqualTo("complete");
        softly.assertAll();
    }

    @Then("the payment and updated balances are stored in both databases")
    public void paymentAndBalancesStored() {
        DualDatabase db = database();
        db.awaitRowInBoth("transactions", transactionId, row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("transactions", transactionId, Map.of(
                "senderId", sender.id(),
                "receiverId", receiver.id(),
                "amount", "2500",
                "description", transactionDescription,
                "status", "complete"));
        db.assertFieldsInBoth("users", sender.id(), Map.of("balance", "7500"));
        db.assertFieldsInBoth("users", receiver.id(), Map.of("balance", "2500"));
        List<Map<String, Object>> notifications =
                db.awaitRowsInBoth("notifications", "transactionId", transactionId, 1);
        assertThat(canonical(notifications.get(0).get("userId"))).isEqualTo(receiver.id());
        assertThat(canonical(notifications.get(0).get("status"))).isEqualTo("received");
    }

    @When("the requester creates a {int} dollar request in the UI")
    public void requesterCreatesRequestInUi(int amount) {
        uiLogin(sender, true);
        transactionDescription = "UI request " + sender.request().getUsername();
        submitUiTransaction(receiver, Integer.toString(amount), transactionDescription, "submit-request");
        List<Map<String, Object>> transactions = database().awaitRowsInBoth(
                "transactions", "senderId", sender.id(), 1);
        transactionId = canonical(transactions.get(0).get("id"));
        database().assertFieldsInBoth("transactions", transactionId, Map.of(
                "receiverId", receiver.id(),
                "amount", Integer.toString(amount * 100),
                "status", "pending",
                "requestStatus", "pending"));
    }

    @When("the payer accepts the request in the UI")
    public void payerAcceptsRequestInUi() {
        CucumberHooks.ui.startNewBrowserSession();
        uiLogin(receiver, true);
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl() + "/transaction/" + transactionId);
        page.locator("[data-test='transaction-accept-request-" + transactionId + "']").click();
    }

    @Then("the accepted request and updated balances are stored in both databases")
    public void acceptedRequestAndBalancesStored() {
        DualDatabase db = database();
        db.awaitRowInBoth("transactions", transactionId, row -> "complete".equals(row.get("status")));
        db.assertFieldsInBoth("transactions", transactionId,
                Map.of("status", "complete", "requestStatus", "accepted"));
        db.assertFieldsInBoth("users", sender.id(), Map.of("balance", "1500"));
        db.assertFieldsInBoth("users", receiver.id(), Map.of("balance", "3500"));
    }

    @And("the sender has created a {int} dollar payment through the API")
    public void senderHasCreatedPaymentThroughApi(int amount) {
        loginApi(sender);
        transactionDescription = "Payment to react to";
        CreateTransactionResponse response = CucumberHooks.api.createTransaction(
                new CreateTransactionRequest(
                        "payment",
                        Integer.toString(amount),
                        transactionDescription,
                        sender.id(),
                        receiver.id()));
        assertThat(response.getStatusCode()).as("API payment status").isEqualTo(HttpStatus.OK.getCode());
        transactionId = response.getTransaction().getId();
    }

    @When("the sender likes and comments on the payment in the UI")
    public void senderLikesAndCommentsOnPaymentInUi() {
        uiLogin(sender, true);
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl() + "/transaction/" + transactionId);
        page.locator("[data-test='transaction-like-button-" + transactionId + "']").click();
        List<Map<String, Object>> likes =
                database().awaitRowsInBoth("likes", "transactionId", transactionId, 1);
        likeId = canonical(likes.get(0).get("id"));

        Locator commentInput = page.locator(
                "[data-test='transaction-comment-input-" + transactionId + "']");
        commentInput.fill("Commented from the UI");
        commentInput.press("Enter");
        List<Map<String, Object>> comments =
                database().awaitRowsInBoth("comments", "transactionId", transactionId, 1);
        commentId = canonical(comments.get(0).get("id"));
    }

    @Then("the like comment and notifications are stored in both databases")
    public void likeCommentAndNotificationsStored() {
        DualDatabase db = database();
        db.assertFieldsInBoth("likes", likeId, Map.of(
                "userId", sender.id(),
                "transactionId", transactionId));
        db.awaitRowsInBoth("notifications", "likeId", likeId, 2);
        db.assertFieldsInBoth("comments", commentId, Map.of(
                "userId", sender.id(),
                "transactionId", transactionId,
                "content", "Commented from the UI"));
        db.awaitRowsInBoth("notifications", "commentId", commentId, 2);
    }

    @When("the receiver marks the payment notification as read in the UI")
    public void receiverMarksNotificationReadInUi() {
        List<Map<String, Object>> notifications = database().awaitRowsInBoth(
                "notifications", "transactionId", transactionId, 1);
        notificationId = canonical(notifications.get(0).get("id"));
        database().assertFieldsInBoth("notifications", notificationId,
                Map.of("userId", receiver.id(), "isRead", "0"));
        uiLogin(receiver, true);
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl() + "/notifications");
        page.locator("[data-test='notification-mark-read-" + notificationId + "']").click();
    }

    @Then("the UI read notification is stored in both databases")
    public void readNotificationStoredInBothDatabases() {
        DualDatabase db = database();
        db.awaitRowInBoth("notifications", notificationId,
                row -> Boolean.TRUE.equals(row.get("isRead")));
        db.assertFieldsInBoth("notifications", notificationId, Map.of("isRead", "1"));
    }

    @Given("a new API account without a bank account is logged in through the UI")
    public void newApiAccountWithoutBankAccountLoggedIn() {
        current = createAccount(0L, false);
        uiLogin(current, false);
        CucumberHooks.ui.currentPage().locator("[data-test='user-onboarding-next']").waitFor();
    }

    @When("the user creates a bank account in onboarding")
    public void userCreatesBankAccountInOnboarding() {
        Page page = CucumberHooks.ui.currentPage();
        page.locator("[data-test='user-onboarding-next']").click();
        page.locator("[data-test='bankaccount-bankName-input'] input").fill(BANK_NAME);
        page.locator("[data-test='bankaccount-routingNumber-input'] input").fill(ROUTING_NUMBER);
        page.locator("[data-test='bankaccount-accountNumber-input'] input").fill(ACCOUNT_NUMBER);
        page.locator("[data-test='bankaccount-submit']").click();
        List<Map<String, Object>> accounts =
                database().awaitRowsInBoth("bankaccounts", "userId", current.id(), 1);
        bankAccountId = canonical(accounts.get(0).get("id"));
    }

    @Then("the new bank account is stored in both databases")
    public void newBankAccountStoredInBothDatabases() {
        database().assertFieldsInBoth("bankaccounts", bankAccountId, Map.of(
                "bankName", BANK_NAME,
                "routingNumber", ROUTING_NUMBER,
                "accountNumber", ACCOUNT_NUMBER,
                "isDeleted", "0"));
    }

    @Given("a UI account with a bank account is logged in")
    public void uiAccountWithBankAccountLoggedIn() {
        current = createAccount(0L, true);
        List<Map<String, Object>> accounts =
                database().awaitRowsInBoth("bankaccounts", "userId", current.id(), 1);
        bankAccountId = canonical(accounts.get(0).get("id"));
        uiLogin(current, true);
    }

    @When("the user deletes the bank account in the UI")
    public void userDeletesBankAccountInUi() {
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl() + "/bankaccounts");
        page.locator("[data-test='bankaccount-list-item-" + bankAccountId + "'] "
                + "[data-test='bankaccount-delete']").click();
        database().awaitRowInBoth("bankaccounts", bankAccountId,
                row -> Boolean.TRUE.equals(row.get("isDeleted")));
    }

    @Then("the bank account is marked deleted in both databases")
    public void bankAccountMarkedDeletedInBothDatabases() {
        database().assertFieldsInBoth("bankaccounts", bankAccountId, Map.of("isDeleted", "1"));
    }

    private Account createAccount(long balance, boolean createBankAccount) {
        CreateUserRequest request = new CreateUserRequest(balance);
        CreateUserResponse response = CucumberHooks.api.createUser(request);
        assertThat(response.getStatusCode())
                .as("User creation status")
                .isEqualTo(HttpStatus.CREATED.getCode());
        String id = response.getUser().getId();
        if (createBankAccount) {
            loginApi(request);
            CreateBankAccountResponse bankAccount = CucumberHooks.api.createBankAccount(
                    new CreateBankAccountRequest(id, "Setup Bank", ACCOUNT_NUMBER, ROUTING_NUMBER));
            assertThat(bankAccount.getErrors()).as("Bank account creation errors").isNull();
        }
        return new Account(request, id);
    }

    private void loginApi(Account account) {
        loginApi(account.request());
    }

    private void loginApi(CreateUserRequest request) {
        LoginResponse login = CucumberHooks.api.login(
                request.getUsername(), request.getPassword());
        assertThat(login.getStatusCode()).as("API login status").isEqualTo(HttpStatus.OK.getCode());
    }

    private void uiLogin(Account account, boolean waitForTransactionList) {
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl() + "/signin");
        page.locator("#username").fill(account.request().getUsername());
        page.getByLabel("Password").fill(account.request().getPassword());
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign In")).click();
        if (waitForTransactionList) {
            page.locator("[data-test='transaction-list']").waitFor();
        }
    }

    private void submitUiTransaction(
            Account other, String amount, String description, String submitButton) {
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl() + "/transaction/new");
        page.locator("[data-test='user-list-search-input']")
                .fill(other.request().getFirstName());
        page.locator("[data-test='user-list-item-" + other.id() + "']").click();
        page.locator("[data-test='transaction-create-amount-input'] input").fill(amount);
        page.locator("[data-test='transaction-create-description-input'] input").fill(description);
        page.locator("[data-test='transaction-create-" + submitButton + "']").click();
        page.locator("[data-test='new-transaction-return-to-transactions']").waitFor();
    }

    private String appUrl() {
        String configured = ConfigManager.get("base.url");
        return configured.startsWith("http://") || configured.startsWith("https://")
                ? configured
                : "http://" + configured;
    }

    private DualDatabase database() {
        return CucumberHooks.api.getDatabase();
    }
}
