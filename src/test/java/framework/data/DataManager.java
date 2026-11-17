package framework.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DataManager {
    private static final String TEST_DATA_DIRECTORY = "/testdata/";

    private DataManager() {
    }

    public static Map<String, String> getData(String testName, String csvFileName) {
        String resourcePath = TEST_DATA_DIRECTORY + csvFileName;
        InputStream resource = DataManager.class.getResourceAsStream(resourcePath);
        if (resource == null) {
            throw new IllegalStateException("Could not find test data file: " + resourcePath);
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IllegalStateException("Test data file is empty: " + resourcePath);
            }

            String[] headers = headerLine.split(",", -1);
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }

                String[] values = line.split(",", -1);
                if (!values[0].equals(testName)) {
                    continue;
                }
                if (values.length != headers.length) {
                    throw new IllegalStateException(
                            "Invalid column count in " + resourcePath + " at line " + lineNumber
                    );
                }

                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < headers.length; i++) {
                    row.put(headers[i], values[i]);
                }
                return Map.copyOf(row);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read test data file: " + resourcePath, e);
        }

        throw new IllegalStateException(
                "No test data found for " + testName + " in " + resourcePath
        );
    }
}
