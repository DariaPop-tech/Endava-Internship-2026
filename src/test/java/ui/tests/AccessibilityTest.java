package ui.tests;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import ui.base.BaseTest;

class AccessibilityTest extends BaseTest {

    @Test
    void signInFormHasAccessibleNamesForControls() {
        openLoginPage();

        assertTrue(page.getByRole(AriaRole.MAIN).isVisible(),
                "Sign-in page should have a main landmark");
        assertTrue(page.getByRole(
                        AriaRole.HEADING,
                        new Page.GetByRoleOptions().setName("Sign in"))
                        .isVisible(),
                "Sign-in heading should have an accessible name");
        assertTrue(page.getByLabel("Username").isVisible(),
                "Username field should have an accessible label");
        assertTrue(page.getByLabel("Password").isVisible(),
                "Password field should have an accessible label");
        assertTrue(page.getByRole(
                        AriaRole.CHECKBOX,
                        new Page.GetByRoleOptions().setName("Remember me"))
                        .isVisible(),
                "Remember me checkbox should have an accessible name");
        assertTrue(page.getByRole(
                        AriaRole.BUTTON,
                        new Page.GetByRoleOptions().setName("Sign In"))
                        .isVisible(),
                "Sign in button should have an accessible name");
    }

    @Test
    void homePageNavigationHasAccessibleNames() {
        loginWithConfiguredUser();

        assertTrue(page.getByRole(AriaRole.MAIN).isVisible(),
                "Home page should have a main landmark");
        assertTrue(page.getByRole(
                        AriaRole.LINK,
                        new Page.GetByRoleOptions().setName("My Account"))
                        .isVisible(),
                "My Account navigation link should have an accessible name");
        assertTrue(page.getByRole(
                        AriaRole.BUTTON,
                        new Page.GetByRoleOptions().setName("Logout"))
                        .isVisible(),
                "Logout control should have an accessible name");
        assertTrue(page.getByRole(
                        AriaRole.BUTTON,
                        new Page.GetByRoleOptions().setName("open drawer"))
                        .isVisible(),
                "Navigation drawer control should have an accessible name");
    }
}
