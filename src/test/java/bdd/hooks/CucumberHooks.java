package bdd.hooks;

import bdd.context.ApiBdd;
import bdd.context.UiBdd;
import io.cucumber.java.After;
import io.cucumber.java.Before;

public class CucumberHooks {

    public static final UiBdd ui = new UiBdd();
    public static final ApiBdd api = new ApiBdd();

    @Before("@ui")
    public void beforeUiScenario() {
        ui.start();
    }

    @After("@ui")
    public void afterUiScenario() {
        ui.stop();
    }

    @Before("@api")
    public void beforeApiScenario() {
        api.start();
    }

    @After("@api")
    public void afterApiScenario() {
        api.stop();
    }

    @Before("@database")
    public void beforeDatabaseScenario() {
        api.start();
        api.startDatabase();
    }

    @After("@database")
    public void afterDatabaseScenario() {
        api.stopDatabase();
        api.stop();
    }

    @Before("@hybrid")
    public void beforeHybridScenario() {
        api.start();
        ui.start();
    }

    @After("@hybrid")
    public void afterHybridScenario() {
        ui.stop();
        api.stop();
    }
}