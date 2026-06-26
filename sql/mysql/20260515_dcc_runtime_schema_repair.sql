-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=; type=schema; riskLevel=medium
-- Repair legacy DCC runtime schemas that were created before the current v1 table contract landed.
-- Safe to run repeatedly: create missing tables, add missing columns, and backfill legacy rows in place.

DROP PROCEDURE IF EXISTS ensure_dcc_column;
DELIMITER $$
CREATE PROCEDURE ensure_dcc_column(IN target_table VARCHAR(64), IN target_column VARCHAR(64), IN ddl_statement TEXT)
BEGIN
  IF NOT EXISTS (
      SELECT 1
      FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = target_table
        AND COLUMN_NAME = target_column
  ) THEN
    SET @ddl_statement = ddl_statement;
    PREPARE stmt FROM @ddl_statement;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
  END IF;
END$$
DELIMITER ;

CALL ensure_dcc_column(
  'dcc_file_directory',
  'access_rule_manually_bound',
  'ALTER TABLE `dcc_file_directory` ADD COLUMN `access_rule_manually_bound` tinyint NOT NULL DEFAULT 0 AFTER `remark`'
);
CALL ensure_dcc_column(
  'dcc_file_category',
  'description',
  'ALTER TABLE `dcc_file_category` ADD COLUMN `description` varchar(255) DEFAULT NULL AFTER `remark`'
);
CALL ensure_dcc_column(
  'dcc_file_category',
  'distribution_required',
  'ALTER TABLE `dcc_file_category` ADD COLUMN `distribution_required` tinyint NOT NULL DEFAULT 0 AFTER `description`'
);
CALL ensure_dcc_column(
  'dcc_file_category',
  'training_required',
  'ALTER TABLE `dcc_file_category` ADD COLUMN `training_required` tinyint NOT NULL DEFAULT 0 AFTER `distribution_required`'
);

CREATE TABLE IF NOT EXISTS `dcc_file_category_permission_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `action_type` varchar(32) NOT NULL,
  `subject_type` varchar(32) NOT NULL,
  `subject_id` bigint NOT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `remark` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_category_permission_subject` (`category_id`, `action_type`, `subject_type`, `subject_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC file category permission rule';

CREATE TABLE IF NOT EXISTS `dcc_category_view_matrix_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `excel_file_name` varchar(255) DEFAULT NULL,
  `excel_row_no` int DEFAULT NULL,
  `excel_column_letter` varchar(16) DEFAULT NULL,
  `subject_label` varchar(255) DEFAULT NULL,
  `subject_top_header` varchar(128) DEFAULT NULL,
  `subject_sub_header` varchar(128) DEFAULT NULL,
  `marker` varchar(8) DEFAULT NULL,
  `scope_type` varchar(32) NOT NULL,
  `subject_type` varchar(32) NOT NULL,
  `subject_id` bigint DEFAULT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `remark` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC category view matrix rule';

CREATE TABLE IF NOT EXISTS `dcc_file_category_distribution_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `department_id` bigint NOT NULL,
  `distribution_medium` varchar(32) NOT NULL DEFAULT 'PUBLIC_FOLDER',
  `active` tinyint NOT NULL DEFAULT 1,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_category_distribution_department` (`category_id`, `department_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC file category distribution rule';

CALL ensure_dcc_column(
  'dcc_file_category_distribution_rule',
  'distribution_medium',
  'ALTER TABLE `dcc_file_category_distribution_rule` ADD COLUMN `distribution_medium` varchar(32) NOT NULL DEFAULT ''PUBLIC_FOLDER'' AFTER `department_id`'
);

UPDATE `dcc_file_category_distribution_rule`
SET `distribution_medium` = 'PUBLIC_FOLDER'
WHERE COALESCE(`distribution_medium`, '') = '';

CREATE TABLE IF NOT EXISTS `dcc_file_category_training_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `department_id` bigint NOT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_category_training_department` (`category_id`, `department_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC file category training rule';

CREATE TABLE IF NOT EXISTS `dcc_electronic_signature_authorization` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `electronic_signature_enabled` tinyint NOT NULL DEFAULT 1,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_esign_authorization_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC electronic signature authorization';

CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'stage_code',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `stage_code` varchar(64) DEFAULT NULL AFTER `stage_no`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'stage_order',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `stage_order` int DEFAULT NULL AFTER `stage_name`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'candidate_source_ids',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `candidate_source_ids` varchar(1000) DEFAULT NULL AFTER `candidate_source_id`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'require_all_approvals',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `require_all_approvals` tinyint NOT NULL DEFAULT 0 AFTER `approve_ratio`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'stage_type',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `stage_type` varchar(32) DEFAULT NULL COMMENT ''规则阶段类型：DOC_CONTROL/SIGNOFF/APPROVAL'' AFTER `sort`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'subject_label',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `subject_label` varchar(255) DEFAULT NULL COMMENT ''主体标签'' AFTER `stage_type`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'marker',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `marker` varchar(32) DEFAULT NULL COMMENT ''标记'' AFTER `subject_label`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'subject_type',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `subject_type` varchar(32) DEFAULT NULL COMMENT ''主体类型'' AFTER `marker`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'subject_id',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `subject_id` bigint DEFAULT NULL COMMENT ''主体ID'' AFTER `subject_type`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'subject_name',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `subject_name` varchar(255) DEFAULT NULL COMMENT ''主体名称'' AFTER `subject_id`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'subject_department_path',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `subject_department_path` varchar(500) DEFAULT NULL COMMENT ''对应部门路径'' AFTER `subject_name`'
);
CALL ensure_dcc_column(
  'dcc_category_approval_route_node',
  'rule_remark',
  'ALTER TABLE `dcc_category_approval_route_node` ADD COLUMN `rule_remark` varchar(255) DEFAULT NULL COMMENT ''规则备注'' AFTER `subject_department_path`'
);

UPDATE `dcc_category_approval_route_node`
SET `stage_code` = CASE `stage_no`
                       WHEN 1 THEN 'DOC_CONTROL_REVIEW'
                       WHEN 2 THEN 'MATRIX_REVIEW'
                       WHEN 3 THEN 'MATRIX_APPROVAL'
                       WHEN 4 THEN 'DOC_CONTROL_APPROVAL'
                       ELSE `stage_code`
                   END
WHERE (`stage_code` IS NULL OR `stage_code` = '');

UPDATE `dcc_category_approval_route_node`
SET `stage_name` = CASE `stage_no`
                       WHEN 1 THEN 'Document Control Review'
                       WHEN 2 THEN 'Matrix Review'
                       WHEN 3 THEN 'Matrix Approval'
                       WHEN 4 THEN 'Document Control Approval'
                       ELSE `stage_name`
                   END
WHERE (`stage_name` IS NULL OR `stage_name` = '');

UPDATE `dcc_category_approval_route_node`
SET `stage_order` = COALESCE(`stage_order`, `stage_no`)
WHERE `stage_order` IS NULL;

UPDATE `dcc_category_approval_route_node`
SET `require_all_approvals` = CASE
                                  WHEN UPPER(COALESCE(`approve_method`, '')) = 'ALL' THEN 1
                                  WHEN COALESCE(`approve_ratio`, 0) >= 100 THEN 1
                                  ELSE 0
                              END;

UPDATE `dcc_category_approval_route_node`
SET `candidate_source_ids` = CAST(`candidate_source_id` AS CHAR)
WHERE (`candidate_source_ids` IS NULL OR `candidate_source_ids` = '')
  AND `candidate_source_id` IS NOT NULL;

UPDATE `dcc_category_approval_route_node`
SET `approve_method` = 'ANY',
    `approve_ratio` = NULL,
    `require_all_approvals` = 0
WHERE `stage_code` = 'MATRIX_APPROVAL';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_master` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `directory_id` bigint DEFAULT NULL COMMENT 'DCC directory for this logical document chain',
  `file_name` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `file_number` varchar(64) NOT NULL,
  `current_active_controlled_file_id` bigint DEFAULT NULL,
  `status` varchar(32) NOT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_controlled_file_master_chain` (`category_id`, `directory_id`, `file_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC logical document chain';

CALL ensure_dcc_column(
  'dcc_controlled_file_master',
  'directory_id',
  'ALTER TABLE `dcc_controlled_file_master` ADD COLUMN `directory_id` bigint DEFAULT NULL COMMENT ''DCC directory for this logical document chain'' AFTER `category_id`'
);

CALL ensure_dcc_column(
  'dcc_controlled_file',
  'master_id',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `master_id` bigint DEFAULT NULL AFTER `id`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'source_file_id',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `source_file_id` bigint DEFAULT NULL AFTER `directory_id`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'published_file_id',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `published_file_id` bigint DEFAULT NULL AFTER `original_file_id`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'file_name',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `file_name` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL AFTER `stamped_file_id`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'file_number',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `file_number` varchar(64) DEFAULT NULL AFTER `title`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'product_name',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `product_name` varchar(255) DEFAULT NULL AFTER `product_code`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'submitter_id',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `submitter_id` bigint DEFAULT NULL AFTER `status`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'published_time',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `published_time` datetime DEFAULT NULL AFTER `approved_time`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'obsoleted_by',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `obsoleted_by` bigint DEFAULT NULL AFTER `stamped_time`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'obsoleted_time',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `obsoleted_time` datetime DEFAULT NULL AFTER `obsoleted_by`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'obsolete_reason',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `obsolete_reason` varchar(255) DEFAULT NULL AFTER `obsoleted_time`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'superseded_by_file_id',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `superseded_by_file_id` bigint DEFAULT NULL AFTER `obsolete_reason`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file',
  'finalization_error',
  'ALTER TABLE `dcc_controlled_file` ADD COLUMN `finalization_error` varchar(500) DEFAULT NULL AFTER `reject_reason`'
);

UPDATE `dcc_controlled_file`
SET `master_id` = COALESCE(NULLIF(`master_id`, 0), `id`),
    `source_file_id` = COALESCE(`source_file_id`, `original_file_id`),
    `published_file_id` = COALESCE(`published_file_id`, NULLIF(`stamped_file_id`, 0)),
    `file_name` = COALESCE(NULLIF(`file_name`, ''), NULLIF(`title`, ''), CONCAT('DCC-FILE-', `id`)),
    `file_number` = COALESCE(NULLIF(`file_number`, ''), NULLIF(`title`, ''), CONCAT('DCC-FILE-', `id`)),
    `submitter_id` = COALESCE(`submitter_id`, `requester_id`),
    `published_time` = COALESCE(`published_time`, `stamped_time`, `approved_time`)
WHERE `deleted` = 0;

INSERT IGNORE INTO `dcc_controlled_file_master`
(`id`, `category_id`, `directory_id`, `file_name`, `file_number`, `current_active_controlled_file_id`, `status`,
 `tenant_id`, `create_time`, `update_time`, `creator`, `updater`, `deleted`)
SELECT `master_id`,
       `category_id`,
       `directory_id`,
       `file_name`,
       `file_number`,
       CASE
           WHEN `status` IN ('ACTIVE', 'APPROVED', 'STAMPED', 'SUPERSEDED') THEN `id`
           ELSE NULL
       END,
       CASE
           WHEN `status` = 'OBSOLETE' THEN 'OBSOLETE_CHAIN'
           ELSE 'ACTIVE_CHAIN'
       END,
       `tenant_id`,
       `create_time`,
       `update_time`,
       `creator`,
       `updater`,
       `deleted`
FROM `dcc_controlled_file`
WHERE `master_id` IS NOT NULL;

UPDATE `dcc_controlled_file_master` master_record
LEFT JOIN `dcc_controlled_file` current_file
  ON current_file.`id` = master_record.`current_active_controlled_file_id`
LEFT JOIN (
  SELECT `master_id`,
         MAX(CASE WHEN `deleted` = 0 THEN `directory_id` ELSE NULL END) AS `active_directory_id`,
         MAX(`directory_id`) AS `any_directory_id`
  FROM `dcc_controlled_file`
  WHERE `master_id` IS NOT NULL
  GROUP BY `master_id`
) controlled_file
  ON controlled_file.`master_id` = master_record.`id`
SET master_record.`directory_id` = COALESCE(
  current_file.`directory_id`,
  controlled_file.`active_directory_id`,
  controlled_file.`any_directory_id`
)
WHERE master_record.`directory_id` IS NULL
  AND COALESCE(current_file.`directory_id`, controlled_file.`active_directory_id`,
               controlled_file.`any_directory_id`) IS NOT NULL;

CALL ensure_dcc_column(
  'dcc_controlled_file_route_snapshot',
  'stage_code',
  'ALTER TABLE `dcc_controlled_file_route_snapshot` ADD COLUMN `stage_code` varchar(64) DEFAULT NULL AFTER `stage_no`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file_route_snapshot',
  'stage_name',
  'ALTER TABLE `dcc_controlled_file_route_snapshot` ADD COLUMN `stage_name` varchar(128) DEFAULT NULL AFTER `stage_code`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file_route_snapshot',
  'stage_order',
  'ALTER TABLE `dcc_controlled_file_route_snapshot` ADD COLUMN `stage_order` int DEFAULT NULL AFTER `stage_name`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file_route_snapshot',
  'candidate_source_ids',
  'ALTER TABLE `dcc_controlled_file_route_snapshot` ADD COLUMN `candidate_source_ids` varchar(1000) DEFAULT NULL AFTER `candidate_source_id`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file_route_snapshot',
  'require_all_approvals',
  'ALTER TABLE `dcc_controlled_file_route_snapshot` ADD COLUMN `require_all_approvals` tinyint NOT NULL DEFAULT 0 AFTER `approve_ratio`'
);

UPDATE `dcc_controlled_file_route_snapshot`
SET `stage_code` = CASE `stage_no`
                       WHEN 1 THEN 'DOC_CONTROL_REVIEW'
                       WHEN 2 THEN 'MATRIX_REVIEW'
                       WHEN 3 THEN 'MATRIX_APPROVAL'
                       WHEN 4 THEN 'DOC_CONTROL_APPROVAL'
                       ELSE `stage_code`
                   END
WHERE (`stage_code` IS NULL OR `stage_code` = '');

UPDATE `dcc_controlled_file_route_snapshot`
SET `stage_name` = CASE `stage_no`
                       WHEN 1 THEN 'Document Control Review'
                       WHEN 2 THEN 'Matrix Review'
                       WHEN 3 THEN 'Matrix Approval'
                       WHEN 4 THEN 'Document Control Approval'
                       ELSE `stage_name`
                   END
WHERE (`stage_name` IS NULL OR `stage_name` = '');

UPDATE `dcc_controlled_file_route_snapshot`
SET `stage_order` = COALESCE(`stage_order`, `stage_no`)
WHERE `stage_order` IS NULL;

UPDATE `dcc_controlled_file_route_snapshot`
SET `require_all_approvals` = CASE
                                  WHEN UPPER(COALESCE(`approve_method`, '')) = 'ALL' THEN 1
                                  WHEN COALESCE(`approve_ratio`, 0) >= 100 THEN 1
                                  ELSE 0
                              END;

UPDATE `dcc_controlled_file_route_snapshot`
SET `candidate_source_ids` = CAST(`candidate_source_id` AS CHAR)
WHERE (`candidate_source_ids` IS NULL OR `candidate_source_ids` = '')
  AND `candidate_source_id` IS NOT NULL;

UPDATE `dcc_controlled_file_route_snapshot`
SET `approve_method` = 'ANY',
    `approve_ratio` = NULL,
    `require_all_approvals` = 0
WHERE `stage_code` = 'MATRIX_APPROVAL';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_signature` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `controlled_file_id` bigint NOT NULL,
  `task_id` varchar(64) NOT NULL,
  `actor_id` bigint NOT NULL,
  `action_type` varchar(32) NOT NULL,
  `signature_mode` varchar(32) NOT NULL,
  `password_verified` tinyint NOT NULL DEFAULT 0,
  `comment` varchar(500) DEFAULT NULL,
  `signed_at` datetime DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_signature_file` (`controlled_file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file signature evidence';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_distribution` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `controlled_file_id` bigint NOT NULL,
  `department_id` bigint NOT NULL,
  `distribution_medium` varchar(32) NOT NULL DEFAULT 'PUBLIC_FOLDER',
  `status` varchar(32) NOT NULL,
  `acknowledged_by` bigint DEFAULT NULL,
  `acknowledged_at` datetime DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_distribution_file` (`controlled_file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file distribution';

CALL ensure_dcc_column(
  'dcc_controlled_file_distribution',
  'distribution_medium',
  'ALTER TABLE `dcc_controlled_file_distribution` ADD COLUMN `distribution_medium` varchar(32) NOT NULL DEFAULT ''PUBLIC_FOLDER'' AFTER `department_id`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file_distribution',
  'acknowledged_by',
  'ALTER TABLE `dcc_controlled_file_distribution` ADD COLUMN `acknowledged_by` bigint DEFAULT NULL AFTER `status`'
);
CALL ensure_dcc_column(
  'dcc_controlled_file_distribution',
  'acknowledged_at',
  'ALTER TABLE `dcc_controlled_file_distribution` ADD COLUMN `acknowledged_at` datetime DEFAULT NULL AFTER `acknowledged_by`'
);

UPDATE `dcc_controlled_file_distribution`
SET `distribution_medium` = 'PUBLIC_FOLDER'
WHERE COALESCE(`distribution_medium`, '') = '';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_distribution_recipient` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `distribution_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `message_job_id` bigint DEFAULT NULL,
  `read_at` datetime DEFAULT NULL,
  `acknowledged_at` datetime DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_distribution_recipient_distribution` (`distribution_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file distribution recipient';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `controlled_file_id` bigint NOT NULL,
  `department_id` bigint NOT NULL,
  `status` varchar(32) NOT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_training_file` (`controlled_file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file training';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training_assignment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `training_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `message_job_id` bigint DEFAULT NULL,
  `status` varchar(32) NOT NULL,
  `acknowledged_at` datetime DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_training_assignment_training` (`training_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file training assignment';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training_progress` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `controlled_file_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `required_view_seconds` int NOT NULL DEFAULT 600,
  `accumulated_view_seconds` int NOT NULL DEFAULT 0,
  `first_viewed_at` datetime DEFAULT NULL,
  `last_viewed_at` datetime DEFAULT NULL,
  `acknowledged_at` datetime DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file user training progress';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training_view_session` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `training_progress_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `client_session_id` varchar(64) NOT NULL,
  `started_at` datetime NOT NULL,
  `last_heartbeat_at` datetime DEFAULT NULL,
  `ended_at` datetime DEFAULT NULL,
  `accumulated_seconds` int NOT NULL DEFAULT 0,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file training focused-view sessions';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_message_job` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `business_type` varchar(32) NOT NULL,
  `business_id` bigint NOT NULL,
  `template_code` varchar(64) NOT NULL,
  `recipient_user_id` bigint NOT NULL,
  `status` varchar(32) NOT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `sent_at` datetime DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_message_job_business` (`business_type`, `business_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file message job';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_obsolete_audit` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `controlled_file_id` bigint NOT NULL,
  `operator_id` bigint NOT NULL,
  `obsolete_reason` varchar(255) NOT NULL,
  `status_before` varchar(32) NOT NULL,
  `status_after` varchar(32) NOT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_obsolete_audit_file` (`controlled_file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC controlled file obsolete audit';

UPDATE `dcc_controlled_file`
SET `deleted` = 0
WHERE `deleted` = 1
  AND `process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_master` master_record
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`master_id` = master_record.`id`
SET master_record.`deleted` = 0
WHERE master_record.`deleted` = 1
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_route_snapshot` route_snapshot
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`id` = route_snapshot.`controlled_file_id`
SET route_snapshot.`deleted` = 0
WHERE route_snapshot.`deleted` = 1
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_stamp` stamp_record
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`id` = stamp_record.`controlled_file_id`
SET stamp_record.`deleted` = 0
WHERE stamp_record.`deleted` = 1
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_signature` signature_record
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`id` = signature_record.`controlled_file_id`
SET signature_record.`deleted` = 0
WHERE signature_record.`deleted` = 1
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_distribution` distribution_record
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`id` = distribution_record.`controlled_file_id`
SET distribution_record.`deleted` = 0
WHERE distribution_record.`deleted` = 1
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_distribution_recipient` recipient_record
JOIN `dcc_controlled_file_distribution` distribution_record
  ON distribution_record.`id` = recipient_record.`distribution_id`
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`id` = distribution_record.`controlled_file_id`
SET recipient_record.`deleted` = 0,
    distribution_record.`deleted` = 0
WHERE (recipient_record.`deleted` = 1 OR distribution_record.`deleted` = 1)
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_training` training_record
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`id` = training_record.`controlled_file_id`
SET training_record.`deleted` = 0
WHERE training_record.`deleted` = 1
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_training_assignment` assignment_record
JOIN `dcc_controlled_file_training` training_record
  ON training_record.`id` = assignment_record.`training_id`
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`id` = training_record.`controlled_file_id`
SET assignment_record.`deleted` = 0,
    training_record.`deleted` = 0
WHERE (assignment_record.`deleted` = 1 OR training_record.`deleted` = 1)
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

UPDATE `dcc_controlled_file_obsolete_audit` audit_record
JOIN `dcc_controlled_file` controlled_file
  ON controlled_file.`id` = audit_record.`controlled_file_id`
SET audit_record.`deleted` = 0
WHERE audit_record.`deleted` = 1
  AND controlled_file.`process_definition_key` = 'dcc-controlled-file-approval';

DROP PROCEDURE IF EXISTS ensure_dcc_column;
