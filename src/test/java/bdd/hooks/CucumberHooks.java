package bdd.hooks;

import bdd.context.ApiBdd;
import bdd.context.UiBdd;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.PendingException;
import io.cucumber.java.Scenario;

public class CucumberHooks {

    public static final UiBdd ui = new UiBdd();
    public static final ApiBdd api = new ApiBdd();

    @Before(value = "@ignore", order = Integer.MIN_VALUE)
    public void skipIgnoredScenario(Scenario scenario) {
        throw new PendingException("Ignored scenario: " + scenario.getName());
    }

    @Before(value = "@api or @ui or @hybrid or @database or @dbonly", order = 100)
    public void startScenarioContexts(Scenario scenario) {
        var tags = scenario.getSourceTagNames();
        if (tags.contains("@api") || tags.contains("@database") || tags.contains("@hybrid")) {
            api.start();
        }
        if (tags.contains("@database") || tags.contains("@dbonly")) {
            api.startDatabase();
        }
        if (tags.contains("@ui") || tags.contains("@hybrid")) {
            ui.start();
        }
    }

    @After(value = "@api or @ui or @hybrid or @database or @dbonly", order = 100)
    public void stopScenarioContexts(Scenario scenario) {
        var tags = scenario.getSourceTagNames();
        if (tags.contains("@ui") || tags.contains("@hybrid")) {
            ui.stop();
        }
        if (tags.contains("@database") || tags.contains("@dbonly")) {
            api.stopDatabase();
        }
        if (tags.contains("@api") || tags.contains("@database") || tags.contains("@hybrid")) {
            api.stop();
        }
    }
}