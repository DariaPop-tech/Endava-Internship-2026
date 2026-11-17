package hybrid;

import api.model.response.LoginResponse;
import framework.config.ConfigManager;
import hybrid.base.HybridBaseTest;
import hybrid.utils.ApiUtils;
import org.junit.jupiter.api.Test;
import ui.pages.MyAccountPage;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class MyAccountDirectPageValidationTests extends HybridBaseTest {

    @Test
    void createdAccountCanLoadMyAccountUsingApiLoginCookie() {

        ApiUtils apiUtils = new ApiUtils(userApi, loginApi);
        LoginResponse loginResponse = apiUtils.login(ConfigManager.get("login.username"), ConfigManager.get("login.password"));

        MyAccountPage myAccountPage = new MyAccountPage(context, page, loginResponse);
        myAccountPage.init();

        assertTrue(myAccountPage.isMyAccountPageVisible(),
                "My Account page should be visible with the API login session");
    }


}
