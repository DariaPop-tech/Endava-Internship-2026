package ui.tests;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import ui.base.BaseTest;

/**
 * Module 6 refactoring exercise.
 * These scenarios intentionally contain maintainability problems.
 */
class LegacyTransactionTest extends BaseTest {

    @Test
    void test1() {
        page.navigate("http://localhost:3000/signin");
        page.locator("#username").fill("Heath93");
        page.getByLabel("Password").fill("s3cret");
        page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON,
                new com.microsoft.playwright.Page.GetByRoleOptions().setName("Sign In")).click();
        page.locator("[data-test='transaction-list']").waitFor();

        page.navigate("http://localhost:3000/transaction/new");
        page.locator("[data-test='user-list-search-input']").fill("Darrel");
        page.locator("[data-test='user-list-item-_XblMqbuoP']").click();
        page.locator("[data-test='transaction-create-amount-input'] input").fill("25");
        page.locator("[data-test='transaction-create-description-input'] input").fill("Lunch payment");
        page.locator("[data-test='transaction-create-submit-payment']").click();

        assertTrue(page.locator("[data-test='new-transaction-return-to-transactions']").isVisible());
        System.out.println("Done");
    }

    @Test
    void test2() {
        page.navigate("http://localhost:3000/signin");
        page.locator("#username").fill("Heath93");
        page.getByLabel("Password").fill("s3cret");
        page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON,
                new com.microsoft.playwright.Page.GetByRoleOptions().setName("Sign In")).click();
        page.locator("[data-test='transaction-list']").waitFor();

        page.navigate("http://localhost:3000/transaction/new");
        page.locator("[data-test='user-list-search-input']").fill("Darrel");
        page.locator("[data-test='user-list-item-_XblMqbuoP']").click();
        page.locator("[data-test='transaction-create-amount-input']").fill("50");
        page.locator("[data-test='transaction-create-description-input']").fill("Dinner payment");
        page.locator("[data-test='transaction-create-submit-payment']").click();

        assertTrue(page.url().contains("transaction"));
        System.out.println("Everything works");
    }

    @Test
    void test3() {
        page.navigate("http://localhost:3000/signin");
        page.locator("#username").fill("Heath93");
        page.getByLabel("Password").fill("s3cret");
        page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON,
                new com.microsoft.playwright.Page.GetByRoleOptions().setName("Sign In")).click();
        page.locator("[data-test='transaction-list']").waitFor();

        page.navigate("http://localhost:3000/transaction/new");
        page.locator("[data-test='user-list-search-input']").fill("Darrel");
        page.locator("[data-test='user-list-item-_XblMqbuoP']").click();
        page.locator("[data-test='transaction-create-amount-input']").fill("75");
        page.locator("[data-test='transaction-create-description-input']").fill("Shared expenses");
        page.locator("[data-test='transaction-create-submit-payment']").click();

        assertTrue(page.locator("[data-test='new-transaction-create-another-transaction']").count() > 0);
        System.out.println("Success");
    }
}
