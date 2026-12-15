package bdd.context;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Tracing;
import framework.config.ConfigManager;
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

    public void startNewBrowserSession() {
        context.close();
        context = browserManager.createContext();
        page = context.newPage();
        page.setDefaultTimeout(ConfigManager.getInt("timeout.default"));
        context.tracing().start(
                new Tracing.StartOptions()
                        .setScreenshots(true)
                        .setSnapshots(true)
                        .setSources(true));
    }
}