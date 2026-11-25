package bdd.context;

import com.microsoft.playwright.Page;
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
}