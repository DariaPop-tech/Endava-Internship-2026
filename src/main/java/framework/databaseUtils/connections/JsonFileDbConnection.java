package framework.databaseUtils.connections;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class JsonFileDbConnection implements IDbConnection {
    private final Path databasePath;
    private final Gson gson;

    public JsonFileDbConnection(Path databasePath) {
        this.databasePath = Objects.requireNonNull(databasePath, "databasePath must not be null");
        this.gson = new Gson();
    }

    @Override
    public <T> List<T> getRowsForId(String tableName, String column, String id, Class<T> rowType) {
        Objects.requireNonNull(tableName, "tableName must not be null");
        Objects.requireNonNull(column, "column must not be null");
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(rowType, "rowType must not be null");
        if (column.isBlank()) {
            throw new IllegalArgumentException("column must not be blank");
        }

        JsonObject database = readDatabase();
        JsonElement tableElement = database.get(tableName);
        if (tableElement == null || !tableElement.isJsonArray()) {
            throw new IllegalArgumentException("No JSON table named '" + tableName + "'");
        }

        JsonArray rows = tableElement.getAsJsonArray();
        List<T> matchingRows = new ArrayList<>();
        for (JsonElement rowElement : rows) {
            if (!rowElement.isJsonObject()) {
                continue;
            }

            JsonObject row = rowElement.getAsJsonObject();
            JsonElement columnValue = row.get(column);
            if (columnValue != null && !columnValue.isJsonNull()
                    && id.equals(columnValue.getAsString())) {
                matchingRows.add(gson.fromJson(row, rowType));
            }
        }
        return matchingRows;
    }

    private JsonObject readDatabase() {
        try {
            return JsonParser.parseString(Files.readString(databasePath)).getAsJsonObject();
        } catch (IOException | IllegalStateException e) {
            throw new IllegalStateException("Could not read database JSON at " + databasePath, e);
        }
    }
}
