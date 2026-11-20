package ui.pages;

import api.model.response.LoginResponse;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class MyAccountPage extends CommonPage {

    private Page page;

    // Locators
    private Locator userSettingsText;

    public void init(Page page) {
        this.page = page;
        userSettingsText = page.getByText("User Settings");
    }

    public void init() {
        init(page);
    }

    public MyAccountPage(BrowserContext context, Page page, LoginResponse loginResponse) {
        super(context, page, loginResponse);
        this.page = page;
    }

    public MyAccountPage() {

    }

    public boolean isMyAccountPageVisible() {
        return userSettingsText.isVisible();
    }
}
