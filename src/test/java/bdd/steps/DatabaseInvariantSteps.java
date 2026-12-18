package bdd.steps;

import bdd.hooks.CucumberHooks;
import framework.sqlDatabase.support.DualDatabase;
import framework.sqlDatabase.utils.RowComparisonUtils;
import io.cucumber.java.en.Then;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DatabaseInvariantSteps {

    private static final Map<String, Set<String>> EXPECTED_FOREIGN_KEYS = Map.of(
            "bankaccounts", Set.of("userId"),
            "contacts", Set.of("userId", "contactUserId"),
            "transactions", Set.of("senderId", "receiverId"),
            "likes", Set.of("userId", "transactionId"),
            "comments", Set.of("userId", "transactionId"),
            "notifications", Set.of("userId", "transactionId", "likeId", "commentId"),
            "banktransfers", Set.of("userId", "transactionId"));

    @Then("the SQLite connection pool answers queries")
    public void sqliteConnectionPoolAnswersQueries() throws SQLException {
        var connectionPool = database().sqlConnection();
        assertThat(connectionPool.isConnected()).as("SQLite connection state").isTrue();
        assertThat(connectionPool.getConnectionInfo()).contains("SQLite Connection Pool");
        try (Connection connection = connectionPool.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT 1")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getInt(1)).isEqualTo(1);
        }
    }

    @Then("the JSON database exposes the expected collections")
    public void jsonDatabaseExposesExpectedCollections() {
        assertThat(database().json().getTableNames())
                .containsExactlyInAnyOrderElementsOf(DualDatabase.TABLES);
    }

    @Then("the JSON collection and SQLite table names match")
    public void jsonCollectionAndSqliteTableNamesMatch() throws SQLException {
        DualDatabase db = database();
        assertThat(db.sqlConnection().getTableNames())
                .containsExactlyInAnyOrderElementsOf(db.json().getTableNames());
    }

    @Then("pooled SQLite connections read the same row counts")
    public void pooledConnectionsReadSameRowCounts() {
        DualDatabase db = database();
        try (DualDatabase other = new DualDatabase()) {
            for (String table : DualDatabase.TABLES) {
                assertThat(other.sqlCount(table))
                        .as("%s count from a second connection", table)
                        .isEqualTo(db.sqlCount(table));
            }
        }
    }

    @Then("SQLite columns for {string} match the JSON fields")
    public void sqliteColumnsMatchJsonFields(String table) throws SQLException {
        DualDatabase db = database();
        Set<String> jsonFields = db.jsonRows(table).stream()
                .flatMap(row -> row.keySet().stream())
                .collect(Collectors.toCollection(TreeSet::new));
        Set<String> sqliteColumns = new TreeSet<>(db.sqlConnection().getColumnNames(table));
        assertThat(sqliteColumns)
                .as("Columns of SQLite table %s compared with JSON fields", table)
                .isEqualTo(jsonFields);
    }

    @Then("the SQLite foreign keys for {string} are declared correctly")
    public void sqliteForeignKeysAreDeclared(String table) throws SQLException {
        Set<String> declared = new LinkedHashSet<>();
        try (Connection connection = database().sqlConnection().getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA foreign_key_list(" + table + ")")) {
            while (result.next()) {
                declared.add(result.getString("from"));
            }
        }
        assertThat(declared)
                .as("Foreign key columns for %s", table)
                .containsExactlyInAnyOrderElementsOf(EXPECTED_FOREIGN_KEYS.get(table));
    }

    @Then("the {string} rows match between JSON and SQLite")
    public void rowsMatchBetweenJsonAndSqlite(String table) {
        database().awaitTableInSync(table);
    }

    @Then("IDs in {string} are unique in both databases")
    public void idsAreUniqueInBothDatabases(String table) {
        DualDatabase db = database();
        List<Object> jsonIds = db.jsonRows(table).stream().map(row -> row.get("id")).collect(Collectors.toList());
        List<Object> sqlIds = db.sqlRows(table).stream().map(row -> row.get("id")).collect(Collectors.toList());
        assertThat(jsonIds).as("IDs in JSON %s", table).doesNotHaveDuplicates().doesNotContainNull();
        assertThat(sqlIds).as("IDs in SQLite %s", table).doesNotHaveDuplicates().doesNotContainNull();
    }

    @Then("the {string} table's {string} values reference existing {string} rows")
    public void referencesPointToExistingRows(String childTable, String column, String parentTable)
            throws SQLException {
        DualDatabase db = database();
        Set<Object> parentIds = db.jsonRows(parentTable).stream()
                .map(row -> row.get("id"))
                .collect(Collectors.toCollection(HashSet::new));
        long jsonOrphans = db.jsonRows(childTable).stream()
                .map(row -> row.get(column))
                .filter(value -> value != null && !value.toString().isEmpty())
                .filter(value -> !parentIds.contains(value))
                .count();
        long sqlOrphans = db.sql().countOrphans(childTable, column, parentTable, "id");
        assertThat(jsonOrphans).as("JSON %s.%s orphan count", childTable, column).isZero();
        assertThat(sqlOrphans).as("SQLite %s.%s orphan count", childTable, column).isZero();
    }

    @Then("each notification has exactly one kind in both databases")
    public void notificationsHaveExactlyOneKind() {
        DualDatabase db = database();
        for (List<Map<String, Object>> rows : List.of(
                db.jsonRows("notifications"), db.sqlRows("notifications"))) {
            for (Map<String, Object> notification : rows) {
                long kinds = Stream.of("status", "likeId", "commentId")
                        .filter(field -> notification.get(field) != null
                                && !notification.get(field).toString().isEmpty())
                        .count();
                assertThat(kinds)
                        .as("Kinds set on notification %s", notification.get("id"))
                        .isEqualTo(1);
            }
        }
    }

    @Then("bank account and notification boolean fields are consistent")
    public void booleanFieldsAreConsistent() {
        DualDatabase db = database();
        for (String[] field : new String[][]{
                {"bankaccounts", "isDeleted"},
                {"notifications", "isRead"}}) {
            assertThat(db.jsonRows(field[0]))
                    .as("JSON %s.%s", field[0], field[1])
                    .allSatisfy(row -> assertThat(row.get(field[1])).isInstanceOf(Boolean.class));
            assertThat(db.sqlRows(field[0]))
                    .as("SQLite %s.%s", field[0], field[1])
                    .allSatisfy(row -> assertThat(RowComparisonUtils.canonical(row.get(field[1])))
                            .isIn("0", "1"));
        }
    }

    private DualDatabase database() {
        return CucumberHooks.api.getDatabase();
    }
}
