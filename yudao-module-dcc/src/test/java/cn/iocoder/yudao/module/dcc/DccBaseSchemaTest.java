package cn.iocoder.yudao.module.dcc;

import cn.iocoder.yudao.module.dcc.enums.DccControlledFileStatusEnum;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DccBaseSchemaTest {

    private static final Pattern TABLE_NAME_PATTERN = Pattern.compile(
            "@TableName\\s*\\(\\s*(?:value\\s*=\\s*)?\"([^\"]+)\"");
    private static final Pattern FIELD_PATTERN = Pattern.compile(
            "^\\s*private\\s+(?!static)(?:final\\s+)?[\\w<>?,\\s]+?\\s+([a-zA-Z][a-zA-Z0-9_]*)\\s*;",
            Pattern.MULTILINE);
    private static final List<String> BASE_COLUMNS = List.of(
            "create_time", "update_time", "creator", "updater", "deleted", "tenant_id");
    private static final Map<String, List<String>> REQUIRED_FOUNDATION_COLUMNS = Map.ofEntries(
            Map.entry("dcc_file_category", List.of("description", "distribution_required", "training_required")),
            Map.entry("dcc_file_category_permission_rule", List.of(
                    "category_id", "action_type", "subject_type", "subject_id", "active", "remark")),
            Map.entry("dcc_file_category_distribution_rule", List.of(
                    "category_id", "department_id", "distribution_medium", "active")),
            Map.entry("dcc_file_category_training_rule", List.of("category_id", "department_id", "active")),
            Map.entry("dcc_category_approval_route_node", List.of(
                    "stage_code", "stage_order", "candidate_source_ids", "require_all_approvals")),
            Map.entry("dcc_controlled_file_master", List.of(
                    "category_id", "file_name", "file_number", "current_active_controlled_file_id", "status")),
            Map.entry("dcc_controlled_file", List.of(
                    "master_id", "file_name", "file_number", "source_file_id", "published_file_id",
                    "submitter_id", "published_time", "obsoleted_by", "obsoleted_time",
                    "obsolete_reason", "superseded_by_file_id", "finalization_error")),
            Map.entry("dcc_controlled_file_route_snapshot", List.of(
                    "stage_code", "stage_name", "stage_order", "candidate_source_ids", "require_all_approvals")),
            Map.entry("dcc_controlled_file_signature", List.of(
                    "controlled_file_id", "task_id", "actor_id", "action_type",
                    "signature_mode", "password_verified", "comment", "signed_at")),
            Map.entry("dcc_electronic_signature_authorization", List.of(
                    "user_id", "electronic_signature_enabled")),
            Map.entry("dcc_controlled_file_distribution", List.of(
                    "controlled_file_id", "department_id", "distribution_medium", "status",
                    "acknowledged_by", "acknowledged_at")),
            Map.entry("dcc_controlled_file_distribution_recipient", List.of(
                    "distribution_id", "user_id", "message_job_id", "read_at", "acknowledged_at")),
            Map.entry("dcc_controlled_file_training", List.of("controlled_file_id", "department_id", "status")),
            Map.entry("dcc_controlled_file_training_assignment", List.of(
                    "training_id", "user_id", "message_job_id", "status", "acknowledged_at")),
            Map.entry("dcc_controlled_file_training_progress", List.of(
                    "controlled_file_id", "user_id", "required_view_seconds", "accumulated_view_seconds",
                    "first_viewed_at", "last_viewed_at", "acknowledged_at")),
            Map.entry("dcc_controlled_file_training_view_session", List.of(
                    "training_progress_id", "user_id", "client_session_id", "started_at",
                    "last_heartbeat_at", "ended_at", "accumulated_seconds")),
            Map.entry("dcc_controlled_file_message_job", List.of(
                    "business_type", "business_id", "template_code", "recipient_user_id",
                    "status", "error_message", "sent_at")),
            Map.entry("dcc_controlled_file_obsolete_audit", List.of(
                    "controlled_file_id", "operator_id", "obsolete_reason", "status_before", "status_after"))
    );
    private static final Set<String> REQUIRED_REVISION_STATUSES = Set.of(
            "DRAFT",
            "PENDING_DOC_CONTROL_REVIEW",
            "PENDING_MATRIX_REVIEW",
            "PENDING_MATRIX_APPROVAL",
            "PENDING_DOC_CONTROL_APPROVAL",
            "FINALIZING",
            "ACTIVE",
            "REJECTED",
            "WITHDRAWN",
            "OBSOLETE",
            "SUPERSEDED",
            "FINALIZATION_FAILED"
    );

    @Test
    void mysqlSchemaShouldCoverEveryDccDoTableAndColumn() throws Exception {
        Path projectDir = findProjectDir();
        Path runtimeSchemaFile = projectDir.resolve("sql/mysql/20260513_dcc_base_schema.sql");
        Path testSchemaFile = projectDir.resolve("yudao-module-dcc/src/test/resources/sql/create_tables.sql");

        assertTrue(Files.exists(runtimeSchemaFile), "DCC MySQL schema file must exist");
        assertTrue(Files.exists(testSchemaFile), "DCC test schema file must exist");

        String runtimeSchema = Files.readString(runtimeSchemaFile);
        String testSchema = Files.readString(testSchemaFile);
        assertSchemaIsNonDestructive(runtimeSchema, "runtime");
        assertSchemaIsNonDestructive(testSchema, "test");

        Path doRoot = projectDir.resolve(
                "yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/dal/dataobject");
        List<Path> doFiles;
        try (var stream = Files.walk(doRoot)) {
            doFiles = stream
                    .filter(path -> path.getFileName().toString().endsWith("DO.java"))
                    .sorted()
                    .toList();
        }

        int coveredTables = 0;
        for (Path doFile : doFiles) {
            String source = Files.readString(doFile);
            String tableName = parseTableName(source);
            if (tableName == null || !tableName.startsWith("dcc_")) {
                continue;
            }
            coveredTables++;
            assertSchemaBlockHasExpectedColumns(runtimeSchema, tableName, expectedColumns(source), "runtime");
            assertSchemaBlockHasExpectedColumns(testSchema, tableName, expectedColumns(source), "test");
        }

        assertTrue(coveredTables > 0, "DCC DO table scan must find tables");
        assertFoundationTables(runtimeSchema, "runtime");
        assertFoundationTables(testSchema, "test");
        assertRevisionLifecycleEnum();
    }

    @Test
    void mysqlSchemaShouldSeedMineAndApprovalTaskMenus() throws Exception {
        Path projectDir = findProjectDir();
        Path schemaFile = projectDir.resolve("sql/mysql/20260513_dcc_base_schema.sql");
        String schema = Files.readString(schemaFile);

        assertTrue(schema.contains("controlled-file/mine"),
                "DCC schema must seed the my-file menu path");
        assertTrue(schema.contains("dcc/controlled-file/mine/index"),
                "DCC schema must seed the my-file menu component");
        assertTrue(schema.contains("controlled-file/approval-tasks"),
                "DCC schema must seed the approval-task menu path");
        assertTrue(schema.contains("dcc/controlled-file/approval-tasks/index"),
                "DCC schema must seed the approval-task menu component");
        assertTrue(schema.contains("controlled-file/training-mine"),
                "DCC schema must seed the my-training menu path");
        assertTrue(schema.contains("dcc/controlled-file/training/mine/index"),
                "DCC schema must seed the my-training menu component");
    }

    @Test
    void mysqlRuntimeRepairSchemaShouldUpgradeLegacyDccTables() throws Exception {
        Path projectDir = findProjectDir();
        Path repairSchemaFile = projectDir.resolve("sql/mysql/20260515_dcc_runtime_schema_repair.sql");

        assertTrue(Files.exists(repairSchemaFile), "DCC runtime repair schema file must exist");

        String schema = Files.readString(repairSchemaFile);
        assertSchemaIsNonDestructive(schema, "runtime repair");
        assertTrue(schema.contains("CREATE PROCEDURE ensure_dcc_column"),
                "DCC runtime repair schema must use an idempotent column-repair helper");
        assertTrue(schema.contains("CALL ensure_dcc_column("),
                "DCC runtime repair schema must patch legacy runtime columns through the helper");
        assertTrue(schema.contains("'dcc_file_category'"),
                "DCC runtime repair schema must patch legacy dcc_file_category columns");
        assertTrue(schema.contains("'description'"),
                "DCC runtime repair schema must add the category description column");
        assertTrue(schema.contains("'dcc_controlled_file'"),
                "DCC runtime repair schema must patch legacy dcc_controlled_file columns");
        assertTrue(schema.contains("'master_id'"),
                "DCC runtime repair schema must add the controlled-file master reference");
        assertTrue(schema.contains("'dcc_category_approval_route_node'"),
                "DCC runtime repair schema must patch legacy route-node columns");
        assertTrue(schema.contains("'dcc_controlled_file_route_snapshot'"),
                "DCC runtime repair schema must patch legacy route-snapshot columns");
        assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS `dcc_controlled_file_master`"),
                "DCC runtime repair schema must create the controlled-file master table when absent");
        assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS `dcc_file_category_permission_rule`"),
                "DCC runtime repair schema must create missing category permission-rule tables");
        assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS `dcc_controlled_file_signature`"),
                "DCC runtime repair schema must create missing signature and lifecycle tables");
        assertTrue(schema.contains("CALL ensure_dcc_column("),
                "DCC runtime repair schema must keep using the idempotent column helper");
        assertTrue(schema.contains("'dcc_file_category_distribution_rule'"),
                "DCC runtime repair schema must patch category distribution-rule columns");
        assertTrue(schema.contains("'distribution_medium'"),
                "DCC runtime repair schema must add distribution medium columns");
        assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training_progress`"),
                "DCC runtime repair schema must create the training-progress table when absent");
        assertTrue(schema.contains("CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training_view_session`"),
                "DCC runtime repair schema must create the training-view-session table when absent");
    }

    @Test
    void mysqlRuntimeRepairSchemaShouldUndeleteReferencedControlledFiles() throws Exception {
        Path projectDir = findProjectDir();
        Path repairSchemaFile = projectDir.resolve("sql/mysql/20260515_dcc_runtime_schema_repair.sql");

        assertTrue(Files.exists(repairSchemaFile), "DCC runtime repair schema file must exist");

        String schema = Files.readString(repairSchemaFile);
        assertTrue(schema.contains("UPDATE `dcc_controlled_file`"),
                "DCC runtime repair schema must patch legacy controlled-file runtime data");
        assertTrue(schema.contains("SET `deleted` = 0"),
                "DCC runtime repair schema must restore logically deleted controlled-file records");
        assertTrue(schema.contains("`process_definition_key` = 'dcc-controlled-file-approval'"),
                "DCC runtime repair schema must scope undelete repair to DCC workflow records");
    }

    private static void assertSchemaIsNonDestructive(String schema, String schemaName) {
        assertFalse(Pattern.compile("\\b(DROP\\s+TABLE|TRUNCATE\\s+TABLE)\\b", Pattern.CASE_INSENSITIVE)
                        .matcher(schema).find(),
                "DCC " + schemaName + " schema must not contain destructive table operations");
        assertFalse(Pattern.compile("\\bDELETE\\s+FROM\\s+`?dcc_", Pattern.CASE_INSENSITIVE)
                        .matcher(schema).find(),
                "DCC " + schemaName + " schema must not delete DCC data");
    }

    private static void assertSchemaBlockHasExpectedColumns(String schema, String tableName, List<String> columns,
                                                            String schemaName) {
        String createBlock = findCreateBlock(schema, tableName);
        assertNotNull(createBlock, "Missing idempotent CREATE TABLE for " + tableName + " in " + schemaName + " schema");
        for (String column : columns) {
            assertColumnExists(createBlock, tableName, column, schemaName);
        }
    }

    private static void assertFoundationTables(String schema, String schemaName) {
        for (Map.Entry<String, List<String>> entry : REQUIRED_FOUNDATION_COLUMNS.entrySet()) {
            String tableName = entry.getKey();
            String createBlock = findCreateBlock(schema, tableName);
            assertNotNull(createBlock, "Missing foundation table " + tableName + " in " + schemaName + " schema");
            for (String column : entry.getValue()) {
                assertColumnExists(createBlock, tableName, column, schemaName);
            }
        }
    }

    private static void assertRevisionLifecycleEnum() {
        Set<String> actualStatuses = Set.of(DccControlledFileStatusEnum.ARRAYS);
        assertTrue(actualStatuses.containsAll(REQUIRED_REVISION_STATUSES),
                "DCC revision status enum must contain the approved lifecycle states");
    }

    private static void assertColumnExists(String createBlock, String tableName, String column, String schemaName) {
        assertTrue(Pattern.compile("`" + Pattern.quote(column) + "`\\s+", Pattern.CASE_INSENSITIVE)
                        .matcher(createBlock).find(),
                "Missing column " + tableName + "." + column + " in " + schemaName + " schema");
    }

    private static String parseTableName(String source) {
        Matcher matcher = TABLE_NAME_PATTERN.matcher(source);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static List<String> expectedColumns(String source) {
        List<String> columns = new ArrayList<>();
        Matcher matcher = FIELD_PATTERN.matcher(source);
        while (matcher.find()) {
            columns.add(camelToSnake(matcher.group(1)));
        }
        for (String column : BASE_COLUMNS) {
            if (!columns.contains(column)) {
                columns.add(column);
            }
        }
        return columns;
    }

    private static String findCreateBlock(String schema, String tableName) {
        Pattern pattern = Pattern.compile(
                "CREATE\\s+TABLE\\s+IF\\s+NOT\\s+EXISTS\\s+`?" + Pattern.quote(tableName)
                        + "`?\\s*\\(([^;]+?)\\)\\s*(?:ENGINE|;)",
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher matcher = pattern.matcher(schema);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String camelToSnake(String value) {
        return value.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }

    private static Path findProjectDir() {
        Path currentDir = Path.of(System.getProperty("user.dir"));
        return "yudao-module-dcc".equals(currentDir.getFileName().toString()) ? currentDir.getParent() : currentDir;
    }

}
