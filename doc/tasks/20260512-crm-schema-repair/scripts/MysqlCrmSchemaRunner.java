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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MysqlCrmSchemaRunner {

    private static final Pattern TABLE_PATTERN = Pattern.compile(
            "(?is)CREATE\\s+TABLE\\s+IF\\s+NOT\\s+EXISTS\\s+`?([a-zA-Z0-9_]+)`?");

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            throw new IllegalArgumentException("Usage: java MysqlCrmSchemaRunner.java <jdbcUrl> <username> <password> <sqlFile> [sqlFile...]");
        }
        String jdbcUrl = args[0];
        String username = args[1];
        String password = args[2];
        List<Path> sqlFiles = new ArrayList<>();
        for (int i = 3; i < args.length; i++) {
            sqlFiles.add(Path.of(args[i]));
        }

        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password)) {
            connection.setAutoCommit(true);
            Set<String> expectedTables = new LinkedHashSet<>();
            for (Path sqlFile : sqlFiles) {
                String sql = Files.readString(sqlFile, StandardCharsets.UTF_8);
                expectedTables.addAll(parseTables(sql));
                executeSql(connection, sqlFile, sql);
            }
            verifyTables(connection, expectedTables);
            System.out.printf("MySQL CRM schema applied and verified: %d table(s).%n", expectedTables.size());
        }
    }

    private static Set<String> parseTables(String sql) {
        Set<String> tables = new LinkedHashSet<>();
        Matcher matcher = TABLE_PATTERN.matcher(sql);
        while (matcher.find()) {
            String table = matcher.group(1);
            if (table.startsWith("crm_")) {
                tables.add(table);
            }
        }
        return tables;
    }

    private static void executeSql(Connection connection, Path sqlFile, String sql) throws SQLException {
        List<String> statements = splitStatements(stripLineComments(sql));
        try (Statement statement = connection.createStatement()) {
            for (String item : statements) {
                String trimmed = item.trim();
                if (!trimmed.isEmpty()) {
                    statement.execute(trimmed);
                }
            }
        } catch (SQLException ex) {
            throw new SQLException("Failed to execute " + sqlFile + ": " + ex.getMessage(), ex);
        }
    }

    private static String stripLineComments(String sql) {
        StringBuilder builder = new StringBuilder();
        for (String line : sql.lines().toList()) {
            if (!line.trim().startsWith("--")) {
                builder.append(line).append('\n');
            }
        }
        return builder.toString();
    }

    private static List<String> splitStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inBacktick = false;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            char previous = i > 0 ? sql.charAt(i - 1) : '\0';
            if (c == '\'' && !inDoubleQuote && !inBacktick && previous != '\\') {
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote && !inBacktick && previous != '\\') {
                inDoubleQuote = !inDoubleQuote;
            } else if (c == '`' && !inSingleQuote && !inDoubleQuote) {
                inBacktick = !inBacktick;
            }
            if (c == ';' && !inSingleQuote && !inDoubleQuote && !inBacktick) {
                statements.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (!current.toString().trim().isEmpty()) {
            statements.add(current.toString());
        }
        return statements;
    }

    private static void verifyTables(Connection connection, Set<String> expectedTables) throws SQLException {
        if (expectedTables.isEmpty()) {
            throw new SQLException("No crm_ tables found in schema SQL");
        }
        for (String table : expectedTables) {
            if (!exists(connection, "information_schema.tables", "table_name", table)) {
                throw new SQLException("Missing table after migration: " + table);
            }
            if (!columnExists(connection, table, "tenant_id")) {
                throw new SQLException("Missing tenant_id column after migration: " + table);
            }
        }
    }

    private static boolean exists(Connection connection, String metadataTable, String columnName, String value) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + metadataTable + " WHERE table_schema = DATABASE() AND " + columnName + " = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1) > 0;
            }
        }
    }

    private static boolean columnExists(Connection connection, String table, String column) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table);
            statement.setString(2, column);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1) > 0;
            }
        }
    }
}
