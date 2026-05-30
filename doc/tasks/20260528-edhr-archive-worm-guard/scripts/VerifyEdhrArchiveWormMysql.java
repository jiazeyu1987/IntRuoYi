import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VerifyEdhrArchiveWormMysql {

    private static final long TEST_TENANT_ID = 122L;
    private static final String TEMP_DATABASE_PREFIX = "worm_guard_verify_";

    public static void main(String[] args) throws Exception {
        if (args.length != 5) {
            throw new IllegalArgumentException(
                    "Usage: java VerifyEdhrArchiveWormMysql.java <jdbcUrl> <username> <password> <archiveSchemaSql> <wormGuardSql>");
        }

        String jdbcUrl = args[0];
        String username = args[1];
        String password = args[2];
        Path archiveSchemaSql = Path.of(args[3]);
        Path wormGuardSql = Path.of(args[4]);

        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password)) {
            connection.setAutoCommit(true);
            executeMysqlScript(connection, archiveSchemaSql);
            executeMysqlScript(connection, wormGuardSql);
            verifyTriggers(connection);
            verifyWormBehavior(connection);
            verifyMissingTableFailFast(connection, archiveSchemaSql, wormGuardSql);
            System.out.println("PASS: eDHR archive WORM MySQL verifier completed.");
        }
    }

    private static void executeMysqlScript(Connection connection, Path sqlFile) throws Exception {
        String sql = Files.readString(sqlFile, StandardCharsets.UTF_8);
        try (Statement statement = connection.createStatement()) {
            for (String item : splitMysqlStatements(sql)) {
                if (!item.isBlank()) {
                    statement.execute(item);
                }
            }
        } catch (SQLException ex) {
            throw new SQLException("Failed to execute " + sqlFile + ": " + ex.getMessage(), ex);
        }
    }

    private static void verifyMissingTableFailFast(Connection connection, Path archiveSchemaSql,
                                                   Path wormGuardSql) throws Exception {
        String originalDatabase = currentDatabase(connection);
        String tempDatabase = TEMP_DATABASE_PREFIX + System.currentTimeMillis();
        if (!tempDatabase.matches("[a-zA-Z0-9_]+")) {
            throw new SQLException("Unsafe temporary database name: " + tempDatabase);
        }

        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE `" + tempDatabase + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
        try {
            useDatabase(connection, tempDatabase);
            executeMysqlScript(connection, archiveSchemaSql);
            dropTable(connection, "mes_pro_batch_record_execution_archive");
            expectScriptSqlState45000(connection, wormGuardSql,
                    "worm guard migration must reject database missing archive table");

            dropDatabase(connection, tempDatabase);
            createDatabase(connection, tempDatabase);
            useDatabase(connection, tempDatabase);
            executeMysqlScript(connection, archiveSchemaSql);
            dropTable(connection, "mes_pro_batch_record_execution_archive_event");
            expectScriptSqlState45000(connection, wormGuardSql,
                    "worm guard migration must reject database missing archive event table");
        } finally {
            if (originalDatabase != null && !originalDatabase.isBlank()) {
                useDatabase(connection, originalDatabase);
            }
            dropDatabase(connection, tempDatabase);
        }

        System.out.println("Missing-table fail-fast verifier: SQLSTATE 45000 confirmed for both prerequisite tables.");
    }

    private static String currentDatabase(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT DATABASE()")) {
            resultSet.next();
            return resultSet.getString(1);
        }
    }

    private static void createDatabase(Connection connection, String databaseName) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE `" + databaseName + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
    }

    private static void dropDatabase(Connection connection, String databaseName) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS `" + databaseName + "`");
        }
    }

    private static void useDatabase(Connection connection, String databaseName) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("USE `" + databaseName + "`");
        }
    }

    private static void dropTable(Connection connection, String tableName) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE `" + tableName + "`");
        }
    }

    private static void expectScriptSqlState45000(Connection connection, Path sqlFile, String label) throws Exception {
        try {
            executeMysqlScript(connection, sqlFile);
        } catch (SQLException ex) {
            if ("45000".equals(findSqlState(ex))) {
                return;
            }
            throw new SQLException(label + " returned unexpected SQLState " + findSqlState(ex)
                    + ": " + ex.getMessage(), ex);
        }
        throw new SQLException(label + " unexpectedly succeeded");
    }

    private static String findSqlState(SQLException ex) {
        SQLException current = ex;
        while (current != null) {
            if (current.getSQLState() != null) {
                return current.getSQLState();
            }
            Throwable cause = current.getCause();
            current = cause instanceof SQLException ? (SQLException) cause : null;
        }
        return null;
    }

    private static List<String> splitMysqlStatements(String sql) {
        List<String> statements = new ArrayList<>();
        String delimiter = ";";
        StringBuilder current = new StringBuilder();
        for (String line : sql.lines().toList()) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--") || trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.toUpperCase(Locale.ROOT).startsWith("DELIMITER ")) {
                delimiter = trimmed.substring("DELIMITER ".length()).trim();
                continue;
            }
            current.append(line).append('\n');
            String candidate = current.toString().trim();
            if (candidate.endsWith(delimiter)) {
                String statement = candidate.substring(0, candidate.length() - delimiter.length()).trim();
                if (!statement.isEmpty()) {
                    statements.add(statement);
                }
                current.setLength(0);
            }
        }
        if (!current.toString().isBlank()) {
            statements.add(current.toString().trim());
        }
        return statements;
    }

    private static void verifyTriggers(Connection connection) throws SQLException {
        for (String trigger : List.of(
                "trg_execution_archive_sealed_no_update",
                "trg_execution_archive_sealed_no_delete",
                "trg_execution_archive_event_no_update",
                "trg_execution_archive_event_no_delete")) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM information_schema.TRIGGERS "
                            + "WHERE TRIGGER_SCHEMA = DATABASE() AND TRIGGER_NAME = ?")) {
                statement.setString(1, trigger);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    if (resultSet.getInt(1) != 1) {
                        throw new SQLException("Missing WORM trigger: " + trigger);
                    }
                }
            }
        }
    }

    private static void verifyWormBehavior(Connection connection) throws SQLException {
        String archiveCode = "WORM-VERIFY-" + System.currentTimeMillis();
        connection.setAutoCommit(false);
        long archiveId = -1L;
        long eventId = -1L;
        try {
            archiveId = insertGeneratingArchive(connection, archiveCode);
            updateArchiveRemark(connection, archiveId, "non-sealed update allowed");
            updateArchiveStatus(connection, archiveId, "SEALED");

            expectSqlState45000(connection, "SEALED archive update must be rejected",
                    "UPDATE mes_pro_batch_record_execution_archive SET remark = 'tampered' WHERE id = " + archiveId);
            expectSqlState45000(connection, "SEALED archive delete must be rejected",
                    "DELETE FROM mes_pro_batch_record_execution_archive WHERE id = " + archiveId);

            eventId = insertArchiveEvent(connection, archiveId);
            expectSqlState45000(connection, "archive event update must be rejected",
                    "UPDATE mes_pro_batch_record_execution_archive_event SET message = 'tampered' WHERE id = " + eventId);
            expectSqlState45000(connection, "archive event delete must be rejected",
                    "DELETE FROM mes_pro_batch_record_execution_archive_event WHERE id = " + eventId);
        } finally {
            connection.rollback();
            connection.setAutoCommit(true);
        }

        if (archiveId > 0 && countArchiveRows(connection, archiveCode) != 0) {
            throw new SQLException("Verifier rollback failed for archiveCode=" + archiveCode);
        }
        System.out.printf(
                "WORM verifier details: tenantId=%d, archiveCode=%s, archiveId=%d, eventId=%d, generated->sealed update=PASS, SEALED update/delete=REJECTED, event update/delete=REJECTED, rollback=PASS%n",
                TEST_TENANT_ID, archiveCode, archiveId, eventId);
    }

    private static long insertGeneratingArchive(Connection connection, String archiveCode) throws SQLException {
        String sql = """
                INSERT INTO mes_pro_batch_record_execution_archive
                  (execution_id, archive_code, archive_version, artifact_type, archive_status,
                   generated_by, remark, tenant_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, 9_900_001L);
            statement.setString(2, archiveCode);
            statement.setInt(3, 1);
            statement.setString(4, "PDF");
            statement.setString(5, "GENERATING");
            statement.setLong(6, 1L);
            statement.setString(7, "WORM verifier transient archive");
            statement.setLong(8, TEST_TENANT_ID);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Missing generated archive id");
                }
                return keys.getLong(1);
            }
        }
    }

    private static void updateArchiveRemark(Connection connection, long archiveId, String remark) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE mes_pro_batch_record_execution_archive SET remark = ? WHERE id = ?")) {
            statement.setString(1, remark);
            statement.setLong(2, archiveId);
            requireOne(statement.executeUpdate(), "non-SEALED archive update");
        }
    }

    private static void updateArchiveStatus(Connection connection, long archiveId, String status) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE mes_pro_batch_record_execution_archive SET archive_status = ?, sealed_by = ?, sealed_at = NOW() WHERE id = ?")) {
            statement.setString(1, status);
            statement.setLong(2, 1L);
            statement.setLong(3, archiveId);
            requireOne(statement.executeUpdate(), "GENERATING to SEALED update");
        }
    }

    private static long insertArchiveEvent(Connection connection, long archiveId) throws SQLException {
        String sql = """
                INSERT INTO mes_pro_batch_record_execution_archive_event
                  (archive_id, execution_id, event_type, actor_id, message, tenant_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, archiveId);
            statement.setLong(2, 9_900_001L);
            statement.setString(3, "WORM_VERIFY");
            statement.setLong(4, 1L);
            statement.setString(5, "WORM verifier transient event");
            statement.setLong(6, TEST_TENANT_ID);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Missing generated archive event id");
                }
                return keys.getLong(1);
            }
        }
    }

    private static int countArchiveRows(Connection connection, String archiveCode) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM mes_pro_batch_record_execution_archive WHERE archive_code = ?")) {
            statement.setString(1, archiveCode);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private static void expectSqlState45000(Connection connection, String label, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException ex) {
            if ("45000".equals(ex.getSQLState())) {
                return;
            }
            throw new SQLException(label + " returned unexpected SQLState " + ex.getSQLState()
                    + ": " + ex.getMessage(), ex);
        }
        throw new SQLException(label + " unexpectedly succeeded");
    }

    private static void requireOne(int affectedRows, String label) throws SQLException {
        if (affectedRows != 1) {
            throw new SQLException(label + " affected " + affectedRows + " rows, expected 1");
        }
    }
}
