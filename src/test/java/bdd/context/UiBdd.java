package bdd.context;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.BrowserContext;
import ui.base.BaseTest;

public class UiBdd extends BaseTest {

    public void start() {
        setUp();   // from BaseTest
    }

    public void stop() {
        tearDown(); // from BaseTest
    }

    public Page currentPage() {
        return page;
    }

    public BrowserContext currentContext() {
        return context;
    }
}