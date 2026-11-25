package database;

import framework.sqlDatabase.support.DualDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Structure checks: the SQLite database must expose the same tables and fields as the JSON database.
 */
@Tag("database")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("JSON and SQLite structure validation")
class SqlConnectionValidationTest {

    /** Reference columns that must be declared as foreign keys in SQLite, per table. */
    private static final Map<String, Set<String>> EXPECTED_FOREIGN_KEYS = Map.of(
            "bankaccounts", Set.of("userId"),
            "contacts", Set.of("userId", "contactUserId"),
            "transactions", Set.of("senderId", "receiverId"),
            "likes", Set.of("userId", "transactionId"),
            "comments", Set.of("userId", "transactionId"),
            "notifications", Set.of("userId", "transactionId", "likeId", "commentId"),
            "banktransfers", Set.of("userId", "transactionId"));

    private DualDatabase db;

    static List<String> tables() {
        return DualDatabase.TABLES;
    }

    static List<String> tablesWithForeignKeys() {
        return new ArrayList<>(EXPECTED_FOREIGN_KEYS.keySet());
    }

    @BeforeAll
    void connect() {
        db = new DualDatabase();
    }

    @AfterAll
    void disconnect() {
        db.close();
    }

    @Test
    @DisplayName("SQLite connection pool is established and answers queries")
    void sqliteConnectionIsEstablished() throws SQLException {
        assertThat(db.sqlConnection().isConnected()).as("SQLite connection state").isTrue();
        assertThat(db.sqlConnection().getConnectionInfo()).contains("SQLite Connection Pool");
        try (Connection connection = db.sqlConnection().getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT 1")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getInt(1)).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("The JSON file can be read and exposes the expected collections")
    void jsonDatabaseExposesTheExpectedCollections() {
        assertThat(db.json().getTableNames()).containsExactlyInAnyOrderElementsOf(DualDatabase.TABLES);
    }

    @Test
    @DisplayName("JSON collections and SQLite tables have the same names")
    void jsonCollectionsAndSqliteTablesHaveTheSameNames() throws SQLException {
        assertThat(db.sqlConnection().getTableNames()).containsExactlyInAnyOrderElementsOf(db.json().getTableNames());
    }

    @Test
    @DisplayName("Several pooled connections read the same data")
    void pooledConnectionsReadTheSameData() {
        try (DualDatabase other = new DualDatabase()) {
            for (String table : DualDatabase.TABLES) {
                assertThat(other.sqlCount(table)).as("%s count from a second connection", table)
                        .isEqualTo(db.sqlCount(table));
            }
        }
    }

    @ParameterizedTest(name = "{0}: SQLite columns are exactly the JSON fields")
    @MethodSource("tables")
    void sqliteColumnsMatchJsonFields(String table) throws SQLException {
        Set<String> jsonFields = db.jsonRows(table).stream()
                .flatMap(row -> row.keySet().stream())
                .collect(Collectors.toCollection(TreeSet::new));
        Set<String> sqliteColumns = new TreeSet<>(db.sqlConnection().getColumnNames(table));

        assertThat(sqliteColumns)
                .as("Columns of SQLite table %s compared with the fields used in the JSON collection", table)
                .isEqualTo(jsonFields);
    }

    @ParameterizedTest(name = "{0}: JSON and SQLite hold the same number of rows")
    @MethodSource("tables")
    void rowCountsMatch(String table) {
        db.await("row counts of " + table + " must match", () ->
                db.jsonCount(table) == db.sqlCount(table)
                        ? List.of()
                        : List.of("JSON=" + db.jsonCount(table) + " SQLite=" + db.sqlCount(table)));
        assertThat(db.sqlCount(table)).isEqualTo(db.jsonCount(table));
    }

    @ParameterizedTest(name = "{0}: SQLite declares the reference columns as foreign keys")
    @MethodSource("tablesWithForeignKeys")
    void foreignKeysAreDeclared(String table) throws SQLException {
        Set<String> declared = new LinkedHashSet<>();
        try (Connection connection = db.sqlConnection().getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA foreign_key_list(" + table + ")")) {
            while (result.next()) {
                declared.add(result.getString("from"));
            }
        }
        assertThat(declared).containsExactlyInAnyOrderElementsOf(EXPECTED_FOREIGN_KEYS.get(table));
    }
}
