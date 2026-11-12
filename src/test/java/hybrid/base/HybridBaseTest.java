package hybrid.base;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import framework.browser.BrowserManager;
import framework.config.ConfigManager;
import api.base.BaseApiTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/** Shared API and browser lifecycle for tests that exercise both layers. */
public abstract class HybridBaseTest extends BaseApiTest {

    protected BrowserManager browserManager;
    protected BrowserContext context;
    protected Page page;

    @BeforeEach
    protected void setUpBrowser() {
        browserManager = new BrowserManager();
        context = browserManager.createContext();
        page = context.newPage();
        page.setDefaultTimeout(ConfigManager.getInt("timeout.default"));
    }

    @AfterEach
    protected void tearDownBrowser() {
        try {
            if (context != null) {
                context.close();
            }
        } finally {
            if (browserManager != null) {
                browserManager.close();
            }
        }
    }
}
