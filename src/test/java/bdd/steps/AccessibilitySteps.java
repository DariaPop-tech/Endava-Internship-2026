package bdd.steps;

import bdd.hooks.CucumberHooks;
import io.cucumber.java.en.Then;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import static org.assertj.core.api.Assertions.assertThat;

public class AccessibilitySteps {

    @Then("the sign-in form controls have accessible names")
    public void signInFormControlsHaveAccessibleNames() {
        Page page = CucumberHooks.ui.currentPage();
        assertThat(page.getByRole(AriaRole.MAIN).isVisible())
                .as("Sign-in main landmark").isTrue();
        assertThat(page.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Sign in")).isVisible())
                .as("Sign-in heading").isTrue();
        assertThat(page.getByLabel("Username").isVisible())
                .as("Username field").isTrue();
        assertThat(page.getByLabel("Password").isVisible())
                .as("Password field").isTrue();
        assertThat(page.getByRole(AriaRole.CHECKBOX,
                new Page.GetByRoleOptions().setName("Remember me")).isVisible())
                .as("Remember me checkbox").isTrue();
        assertThat(page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Sign In")).isVisible())
                .as("Sign-in button").isTrue();
    }

    @Then("the home navigation controls have accessible names")
    public void homeNavigationControlsHaveAccessibleNames() {
        Page page = CucumberHooks.ui.currentPage();
        assertThat(page.getByRole(AriaRole.MAIN).isVisible())
                .as("Home main landmark").isTrue();
        assertThat(page.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("My Account")).isVisible())
                .as("My Account navigation link").isTrue();
        assertThat(page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Logout")).isVisible())
                .as("Logout control").isTrue();
        assertThat(page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("open drawer")).isVisible())
                .as("Navigation drawer control").isTrue();
    }
}
