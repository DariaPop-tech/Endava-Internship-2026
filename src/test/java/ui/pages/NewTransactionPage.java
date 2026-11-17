package ui.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class NewTransactionPage {

    private Page page;
    private Locator users;
    private Locator userSearchInput;
    private Locator amountInput;
    private Locator noteInput;
    private Locator payButton;
    private Locator paymentConfirmation;
    private Locator createAnotherTransactionButton;

    public void init(Page page) {
        this.page = page;
        users = page.locator("[data-test^='user-list-item-']");
        userSearchInput = page.locator("[data-test='user-list-search-input']");
        amountInput = page.locator("[data-test='transaction-create-amount-input'] input");
        noteInput = page.locator("[data-test='transaction-create-description-input'] input");
        payButton = page.locator("[data-test='transaction-create-submit-payment']");
        paymentConfirmation = page.locator("[data-test='new-transaction-return-to-transactions']");
        createAnotherTransactionButton =
                page.locator("[data-test='new-transaction-create-another-transaction']");
    }

    public void selectFirstUser() {
        users.first().click();
        amountInput.waitFor();
    }

    public void selectUser(String name) {
        userSearchInput.fill(name);
        users.filter(new Locator.FilterOptions().setHasText(name)).first().click();
        amountInput.waitFor();
    }

    public void pay(String amount, String note) {
        amountInput.fill(amount);
        noteInput.fill(note);
        payButton.click();
        paymentConfirmation.waitFor();
    }

    public boolean isReturnToTransactionsVisible() {
        return paymentConfirmation.isVisible();
    }

    public boolean isCreateAnotherTransactionVisible() {
        return createAnotherTransactionButton.isVisible();
    }

    public boolean isOnTransactionPage() {
        return page.url().contains("transaction");
    }
}
