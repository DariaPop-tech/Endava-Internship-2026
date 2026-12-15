package bdd.runners;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CucumberResultVerifier {

    private CucumberResultVerifier() {
    }

    public static void main(String[] args) throws IOException {
        Path report = Path.of("target", "cucumber", "cucumber.json");
        if (!Files.isRegularFile(report)) {
            throw new IllegalStateException("Cucumber JSON report was not generated: " + report);
        }

        JsonArray features = JsonParser.parseString(Files.readString(report)).getAsJsonArray();
        int scenarioCount = 0;
        int passed = 0;
        int skipped = 0;
        List<String> failures = new ArrayList<>();

        for (JsonElement featureElement : features) {
            JsonObject feature = featureElement.getAsJsonObject();
            String featureName = feature.get("name").getAsString();
            JsonArray elements = feature.getAsJsonArray("elements");
            for (JsonElement element : elements) {
                JsonObject scenario = element.getAsJsonObject();
                if (!"scenario".equals(scenario.get("type").getAsString())) {
                    continue;
                }

                scenarioCount++;
                boolean ignored = hasIgnoreTag(scenario);
                boolean failed = false;
                boolean skippedOrPending = false;

                for (String section : List.of("before", "steps", "after")) {
                    JsonArray results = scenario.getAsJsonArray(section);
                    if (results == null) {
                        continue;
                    }
                    for (JsonElement resultElement : results) {
                        JsonObject result = resultElement.getAsJsonObject()
                                .getAsJsonObject("result");
                        if (result == null) {
                            continue;
                        }
                        String status = result.get("status").getAsString();
                        if ("failed".equals(status) || "undefined".equals(status)
                                || ("pending".equals(status) && !ignored)) {
                            failed = true;
                        }
                        if ("skipped".equals(status) || "pending".equals(status)) {
                            skippedOrPending = true;
                        }
                    }
                }

                if (failed) {
                    failures.add(featureName + " / " + scenario.get("name").getAsString());
                } else if (ignored || skippedOrPending) {
                    skipped++;
                } else {
                    passed++;
                }
            }
        }

        System.out.printf(
                "Cucumber scenarios: %d total, %d passed, %d skipped, %d failed%n",
                scenarioCount, passed, skipped, failures.size());

        if (scenarioCount == 0) {
            throw new IllegalStateException("Cucumber did not discover any scenarios");
        }
        if (!failures.isEmpty()) {
            throw new IllegalStateException("Cucumber scenarios failed: " + String.join("; ", failures));
        }
    }

    private static boolean hasIgnoreTag(JsonObject scenario) {
        JsonArray tags = scenario.getAsJsonArray("tags");
        if (tags == null) {
            return false;
        }
        for (JsonElement tagElement : tags) {
            if ("@ignore".equals(tagElement.getAsJsonObject().get("name").getAsString())) {
                return true;
            }
        }
        return false;
    }
}
