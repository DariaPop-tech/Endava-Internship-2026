package ui.tests;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import ui.base.BaseTest;
import ui.pages.HomePage;
import ui.pages.MyAccountPage;

class HomePageTest extends BaseTest {

    @Test
    void userCanNavigateToMyAccount() {
        HomePage homePage = loginWithConfiguredUser();
        MyAccountPage myAccountPage = homePage.navigateToMyAccount();

        assertTrue(myAccountPage.isMyAccountPageVisible(),
                "My Account page should be visible after navigation");
    }
}