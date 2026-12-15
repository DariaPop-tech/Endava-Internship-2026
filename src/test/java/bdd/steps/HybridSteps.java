package bdd.steps;

import api.model.request.CreateBankAccountRequest;
import api.model.request.CreateUserRequest;
import api.model.response.CreateBankAccountResponse;
import api.model.response.CreateUserResponse;
import api.model.response.CommentResponse;
import api.model.response.CreateTransactionResponse;
import api.model.response.LoginResponse;
import api.model.request.CommentRequest;
import api.model.request.CreateTransactionRequest;
import bdd.hooks.CucumberHooks;
import com.google.gson.Gson;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.Cookie;
import framework.apiConfigs.HttpStatus;
import framework.config.ConfigManager;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import ui.pages.HomePage;
import ui.pages.LoginPage;
import ui.pages.MyAccountPage;
import ui.pages.TransactionDetailPage;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class HybridSteps {

    private Account account;
    private LoginResponse loginResponse;
    private boolean browserAuthenticated;
    private MyAccountPage myAccountPage;
    private CreateUserRequest apiReceiverRequest;
    private CreateUserResponse apiReceiver;
    private CreateTransactionResponse apiTransactionResponse;
    private String apiTransactionDescription;
    private String apiComment;
    private CommentResponse apiCommentResponse;
    private TransactionDetailPage transactionDetailPage;

    private record Account(CreateUserRequest request, String id, LoginResponse loginResponse) {
    }

    @Given("a newly created account logs in through the API")
    public void createAndLoginAccount() {
        account = createAccount(0L);
        login(account);
    }

    @Given("a new account is created through the API")
    public void createNewAccountThroughApi() {
        account = createAccount(0L);
    }

    @When("the API login session is transferred to the browser")
    public void transferApiLoginSession() {
        transferLoginSession(loginResponse);
    }

    @And("the browser opens the My Account page directly")
    public void openMyAccountDirectly() {
        CucumberHooks.ui.currentPage().navigate(appUrl() + "/user/settings");
    }

    @And("the browser opens the home page")
    public void openHomePage() {
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl());
        page.locator("[data-test='transaction-list']").waitFor();
    }

    @When("the new account signs in through the UI")
    public void signInWithNewAccountThroughUi() {
        LoginPage loginPage = new LoginPage();
        loginPage.init(CucumberHooks.ui.currentPage());
        loginPage.openLoginPage(appUrl());
        HomePage homePage = loginPage.login(
                account.request().getUsername(), account.request().getPassword());
        assertThat(homePage.isHomePageVisible())
                .as("Home page after signing in with the API-created account")
                .isTrue();
    }

    @Then("the home page is displayed for the new account")
    public void validateNewAccountHomePage() {
        HomePage homePage = new HomePage();
        homePage.init(CucumberHooks.ui.currentPage());
        assertThat(homePage.isHomePageVisible())
                .as("Home page for the newly created account")
                .isTrue();
    }

    @And("the new account's logout button is displayed")
    public void validateLogoutButton() {
        HomePage homePage = new HomePage();
        homePage.init(CucumberHooks.ui.currentPage());
        assertThat(homePage.isLogoutButtonVisible())
                .as("logout button after successful sign-in")
                .isTrue();
    }

    @And("the browser navigates to My Account")
    public void navigateToMyAccount() {
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl() + "/user/settings");
        myAccountPage = new MyAccountPage();
        myAccountPage.init(page);
    }

    @Then("the browser is authenticated")
    public void validateBrowserAuthentication() {
        String apiUrl = System.getenv().getOrDefault("API_BASE_URL", "http://localhost:3001");
        Number status = (Number) CucumberHooks.ui.currentPage().evaluate(
                "async apiUrl => {"
                        + "const response = await fetch(apiUrl + '/checkAuth', { credentials: 'include' });"
                        + "return response.status;"
                        + "}",
                apiUrl);
        browserAuthenticated = status.intValue() == 200;
        assertThat(browserAuthenticated)
                .as("browser session should authenticate /checkAuth")
                .isTrue();
    }

    @And("the User Settings page is visible")
    public void validateUserSettings() {
        if (myAccountPage == null) {
            myAccountPage = new MyAccountPage();
            myAccountPage.init(CucumberHooks.ui.currentPage());
        }
        assertThat(myAccountPage.isMyAccountPageVisible())
                .as("My Account User Settings page")
                .isTrue();
    }

    @Given("the configured user and a new receiver are ready through the API")
    public void configuredUserAndReceiverReadyThroughApi() {
        String username = ConfigManager.get("login.username");
        String password = ConfigManager.get("login.password");
        loginResponse = CucumberHooks.api.login(username, password);
        assertThat(loginResponse.getStatusCode()).as("configured account login").isEqualTo(200);
        assertThat(loginResponse.getUser()).as("configured account").isNotNull();

        apiReceiverRequest = new CreateUserRequest();
        apiReceiver = CucumberHooks.api.createUser(apiReceiverRequest);
        assertThat(apiReceiver.getStatusCode()).as("receiver account creation").isEqualTo(201);
        assertThat(apiReceiver.getUser()).as("created receiver").isNotNull();
        apiTransactionDescription = "Hybrid API transaction " + apiReceiverRequest.getUsername();
    }

    @When("the sender creates a payment through the API")
    public void senderCreatesPaymentThroughApi() {
        CreateTransactionRequest request = new CreateTransactionRequest(
                "payment",
                "1",
                apiTransactionDescription,
                loginResponse.getUser().getId(),
                apiReceiver.getUser().getId());
        apiTransactionResponse = CucumberHooks.api.createTransaction(request);
        assertThat(apiTransactionResponse.getStatusCode()).as("transaction creation status").isEqualTo(200);
        assertThat(apiTransactionResponse.getTransaction()).as("created transaction").isNotNull();
        assertThat(apiTransactionResponse.getTransaction().getAmount())
                .as("transaction amount in cents").isEqualTo(100L);
    }

    @When("the sender adds a comment through the API")
    public void senderAddsCommentThroughApi() {
        apiComment = "API-created comment " + apiReceiverRequest.getUsername();
        apiCommentResponse = CucumberHooks.api.addComment(new CommentRequest(
                apiTransactionResponse.getTransaction().getId(), apiComment));
        assertThat(apiCommentResponse.getStatusCode()).as("comment creation status").isEqualTo(200);
        assertThat(apiCommentResponse.getMessage()).as("comment response").isNotBlank();
    }

    @When("the browser opens the sender's transactions")
    public void browserOpensSendersTransactions() {
        Page page = CucumberHooks.ui.currentPage();
        page.navigate(appUrl());
        page.locator("[data-test='transaction-list']").waitFor();
        HomePage homePage = new HomePage();
        homePage.init(page);
        homePage.selectMineTab();
        transactionDetailPage = homePage.openTransaction(apiTransactionDescription);
    }

    @Then("the API-created transaction is visible with its amount")
    public void apiCreatedTransactionVisibleWithAmount() {
        assertThat(transactionDetailPage.isTransactionVisible())
                .as("API-created transaction detail").isTrue();
        assertThat(transactionDetailPage.hasNote(apiTransactionDescription))
                .as("API-created transaction description").isTrue();
        assertThat(transactionDetailPage.hasAmount("$1.00"))
                .as("API-created transaction amount").isTrue();
    }

    @Then("the API-created transaction and comment are visible")
    public void apiCreatedTransactionAndCommentVisible() {
        assertThat(transactionDetailPage.isTransactionVisible())
                .as("API-created transaction detail").isTrue();
        assertThat(transactionDetailPage.hasNote(apiTransactionDescription))
                .as("API-created transaction description").isTrue();
        assertThat(transactionDetailPage.hasAmount("$1.00"))
                .as("API-created transaction amount").isTrue();
        assertThat(transactionDetailPage.hasComment(apiComment))
                .as("API-created comment").isTrue();
    }

    private Account createAccount(long balance) {
        CreateUserRequest request = new CreateUserRequest(balance);
        CreateUserResponse response = CucumberHooks.api.createUser(request);
        assertThat(response.getStatusCode())
                .as("create user status")
                .isEqualTo(HttpStatus.CREATED.getCode());
        assertThat(response.getUser())
                .as("created user")
                .isNotNull();

        LoginResponse accountLogin = CucumberHooks.api.login(
                request.getUsername(), request.getPassword());
        assertThat(accountLogin.getStatusCode())
                .as("account setup login status")
                .isEqualTo(HttpStatus.OK.getCode());
        assertThat(accountLogin.getConnectSidCookie())
                .as("account setup login session cookie")
                .isNotBlank();

        CreateBankAccountResponse bankAccount =
                CucumberHooks.api.createBankAccount(
                        new CreateBankAccountRequest(
                                response.getUser().getId(),
                                "Hybrid Setup Bank",
                                "123456789",
                                "987654321"));
        assertThat(bankAccount.getErrors())
                .as("bank account setup errors")
                .isNull();
        return new Account(request, response.getUser().getId(), accountLogin);
    }

    private void login(Account target) {
        loginResponse = target.loginResponse();
    }

    private void transferLoginSession(LoginResponse login) {
        BrowserContext context = CucumberHooks.ui.currentContext();
        Page page = CucumberHooks.ui.currentPage();
        String absoluteAppUrl = appUrl();

        String cookiePair = Arrays.stream(login.getConnectSidCookie().split(";"))
                .map(String::trim)
                .filter(part -> part.startsWith("connect.sid="))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Login Set-Cookie header did not contain connect.sid"));

        String cookieValue = cookiePair.substring(cookiePair.indexOf('=') + 1);
        context.addCookies(List.of(
                new Cookie("connect.sid", cookieValue).setUrl(absoluteAppUrl)));

        String authState = new Gson().toJson(Map.of(
                "value", "authorized",
                "context", Map.of("user", login.getUser()),
                "_event", Map.of(
                        "name", "xstate.init",
                        "data", Map.of("type", "xstate.init"))));
        page.addInitScript("localStorage.setItem('authState', "
                + new Gson().toJson(authState) + ");");
    }

    private String appUrl() {
        String configuredUrl = ConfigManager.get("base.url");
        return configuredUrl.startsWith("http://") || configuredUrl.startsWith("https://")
                ? configuredUrl
                : "http://" + configuredUrl;
    }
}
