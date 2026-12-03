package ui.pages;

import api.model.response.LoginResponse;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class HomePage extends CommonPage {

    private Page page;

    // Locators
    private Locator logoutButton;
    private Locator transactionList;
    private Locator myAccountLink;

    public HomePage() {

    }

    public HomePage(BrowserContext context, Page page, LoginResponse loginResponse) {
        super(context, page, loginResponse);
    }

    public void init(Page page) {
        this.page = page;
        logoutButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Logout"));
        transactionList = page.locator("//div[@data-test='transaction-list']");
        myAccountLink = page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("My Account"));
        transactionList.isVisible();
    }

    public void init() {
        init(page);
    }

    public boolean isLogoutButtonVisible() {
        return logoutButton.isVisible();
    }

    public boolean isHomePageVisible() {
        return transactionList.isVisible();
    }

    public boolean isTransactionVisible(String transactionId, String description) {
        return page.locator("[data-test='transaction-item-" + transactionId + "']")
                .getByText(description, new com.microsoft.playwright.Locator.GetByTextOptions().setExact(true))
                .isVisible();
    }

    public MyAccountPage navigateToMyAccount() {
        myAccountLink.click();
        MyAccountPage myAccountPage = new MyAccountPage();
        myAccountPage.init(page);
        return myAccountPage;
    }

}




