package ui.pages;

import api.model.response.LoginResponse;
import com.google.gson.Gson;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.Cookie;
import framework.apiConfigs.HttpStatus;
import framework.config.ConfigManager;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CommonPage {

    public CommonPage() {

    }
    public CommonPage(BrowserContext context,Page page, LoginResponse loginResponse) {
        String appUrl = toAbsoluteUrl(ConfigManager.get("base.url"));
        Cookie sessionCookie = toBrowserCookie(loginResponse.getConnectSidCookie(), appUrl);
        context.addCookies(List.of(sessionCookie));

        assertTrue(context.cookies(appUrl).stream()
                        .anyMatch(cookie -> cookie.name.equals("connect.sid")
                                && cookie.value.equals(sessionCookie.value)),
                "connect.sid must be present in the browser cookie store for " + appUrl);

        String authState = new Gson().toJson(Map.of(
                "value", "authorized",
                "context", Map.of("user", loginResponse.getUser()),
                "_event", Map.of(
                        "name", "xstate.init",
                        "data", Map.of("type", "xstate.init"))));
        page.addInitScript("localStorage.setItem('authState', "
                + new Gson().toJson(authState) + ");");
        page.navigate(appUrl + "/user/settings");

        String apiUrl = toAbsoluteUrl(System.getenv().getOrDefault(
                "API_BASE_URL", "http://localhost:3001"));
        Number checkAuthStatus = (Number) page.evaluate("async apiUrl => {"
                + "const response = await fetch(apiUrl + '/checkAuth', { credentials: 'include' });"
                + "return response.status;"
                + "}", apiUrl);
        assertEquals(HttpStatus.OK.getCode(), checkAuthStatus.intValue(),
                "The browser session cookie should authenticate /checkAuth");

    }

    private String toAbsoluteUrl(String configuredUrl) {
        return configuredUrl.startsWith("http://") || configuredUrl.startsWith("https://")
                ? configuredUrl
                : "http://" + configuredUrl;
    }

    private Cookie toBrowserCookie(String setCookieHeader, String appUrl) {
        String cookiePair = Arrays.stream(setCookieHeader.split(";"))
                .map(String::trim)
                .filter(part -> part.startsWith("connect.sid="))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Login Set-Cookie header did not contain connect.sid"));

        int separator = cookiePair.indexOf('=');
        String cookieValue = cookiePair.substring(separator + 1);
        assertTrue(!cookieValue.isBlank(), "Session cookie value should not be blank");
        return new Cookie("connect.sid", cookieValue).setUrl(appUrl);
    }
}
