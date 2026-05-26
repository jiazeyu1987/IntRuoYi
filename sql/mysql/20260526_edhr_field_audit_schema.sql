-- eDHR field-level append-only audit schema.
-- Missing prerequisites fail fast; historical audit rows are never rewritten.

DROP PROCEDURE IF EXISTS ensure_edhr_field_audit_schema;
DELIMITER $$
CREATE PROCEDURE ensure_edhr_field_audit_schema()
BEGIN
  IF NOT EXISTS (
      SELECT 1 FROM information_schema.TABLES
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'mes_pro_batch_record_execution'
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing mes_pro_batch_record_execution; apply base eDHR schema first';
  END IF;

  IF NOT EXISTS (
      SELECT 1 FROM information_schema.TABLES
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'mes_pro_batch_record_execution_signature'
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing mes_pro_batch_record_execution_signature; apply eDHR signature schema first';
  END IF;

  IF NOT EXISTS (
      SELECT 1 FROM information_schema.TABLES
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'mes_pro_batch_record_execution_archive'
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing mes_pro_batch_record_execution_archive; apply sql/mysql/20260525_edhr_archive_schema.sql first';
  END IF;

  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution' AND COLUMN_NAME = 'cell_values_hash') THEN
    ALTER TABLE `mes_pro_batch_record_execution` ADD COLUMN `cell_values_hash` char(64) DEFAULT NULL COMMENT 'Current canonical cell_values_json SHA-256' AFTER `cell_values_json`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution' AND COLUMN_NAME = 'field_audit_revision') THEN
    ALTER TABLE `mes_pro_batch_record_execution` ADD COLUMN `field_audit_revision` bigint DEFAULT NULL COMMENT 'Field audit revision' AFTER `cell_values_hash`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution' AND COLUMN_NAME = 'field_audit_head_hash') THEN
    ALTER TABLE `mes_pro_batch_record_execution` ADD COLUMN `field_audit_head_hash` char(64) DEFAULT NULL COMMENT 'Field audit head hash' AFTER `field_audit_revision`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution' AND COLUMN_NAME = 'field_audit_last_batch_id') THEN
    ALTER TABLE `mes_pro_batch_record_execution` ADD COLUMN `field_audit_last_batch_id` bigint DEFAULT NULL COMMENT 'Last field audit batch ID' AFTER `field_audit_head_hash`;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution_signature' AND COLUMN_NAME = 'reason_category') THEN
    ALTER TABLE `mes_pro_batch_record_execution_signature` ADD COLUMN `reason_category` varchar(64) DEFAULT NULL COMMENT 'Field change reason category' AFTER `actor_name`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution_signature' AND COLUMN_NAME = 'audit_batch_id') THEN
    ALTER TABLE `mes_pro_batch_record_execution_signature` ADD COLUMN `audit_batch_id` bigint DEFAULT NULL COMMENT 'Field audit batch ID' AFTER `reason_category`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution_signature' AND COLUMN_NAME = 'signature_challenge_hash') THEN
    ALTER TABLE `mes_pro_batch_record_execution_signature` ADD COLUMN `signature_challenge_hash` char(64) DEFAULT NULL COMMENT 'Field change signature challenge hash' AFTER `audit_batch_id`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution_signature' AND COLUMN_NAME = 'field_audit_revision') THEN
    ALTER TABLE `mes_pro_batch_record_execution_signature` ADD COLUMN `field_audit_revision` bigint DEFAULT NULL COMMENT 'Bound field audit revision' AFTER `signature_challenge_hash`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution_signature' AND COLUMN_NAME = 'field_audit_head_hash') THEN
    ALTER TABLE `mes_pro_batch_record_execution_signature` ADD COLUMN `field_audit_head_hash` char(64) DEFAULT NULL COMMENT 'Bound field audit head hash' AFTER `field_audit_revision`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution_signature' AND COLUMN_NAME = 'cell_values_hash') THEN
    ALTER TABLE `mes_pro_batch_record_execution_signature` ADD COLUMN `cell_values_hash` char(64) DEFAULT NULL COMMENT 'Bound cell values hash' AFTER `field_audit_head_hash`;
  END IF;

  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution_archive' AND COLUMN_NAME = 'field_audit_revision') THEN
    ALTER TABLE `mes_pro_batch_record_execution_archive` ADD COLUMN `field_audit_revision` bigint DEFAULT NULL COMMENT 'Bound field audit revision' AFTER `cell_values_hash`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mes_pro_batch_record_execution_archive' AND COLUMN_NAME = 'field_audit_head_hash') THEN
    ALTER TABLE `mes_pro_batch_record_execution_archive` ADD COLUMN `field_audit_head_hash` char(64) DEFAULT NULL COMMENT 'Bound field audit head hash' AFTER `field_audit_revision`;
  END IF;

  CREATE TABLE IF NOT EXISTS `mes_pro_batch_record_execution_field_audit_batch` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `execution_id` bigint NOT NULL COMMENT 'eDHR execution ID',
    `idempotency_key` varchar(64) NOT NULL COMMENT 'Request idempotency key',
    `request_hash` char(64) NOT NULL COMMENT 'Canonical request hash without password plaintext',
    `action_type` varchar(32) NOT NULL COMMENT 'FIELD_CHANGE or BASELINE_ANCHOR',
    `reason_category` varchar(64) NOT NULL COMMENT 'Reason category',
    `reason_text` varchar(500) NOT NULL COMMENT 'Reason text',
    `field_count` int NOT NULL COMMENT 'Changed field count',
    `actor_id` bigint NOT NULL COMMENT 'Actor ID',
    `actor_name` varchar(64) NOT NULL COMMENT 'Actor name snapshot',
    `signature_id` bigint NOT NULL COMMENT 'FIELD_CHANGE signature ID',
    `signature_challenge_hash` char(64) NOT NULL COMMENT 'Pre-sign challenge hash',
    `signature_projection_hash` char(64) NOT NULL COMMENT 'Persisted signature projection hash',
    `base_cell_values_hash` char(64) NOT NULL COMMENT 'Request base cell values hash',
    `before_cell_values_hash` char(64) NOT NULL COMMENT 'Before transaction cell values hash',
    `after_cell_values_hash` char(64) NOT NULL COMMENT 'After transaction cell values hash',
    `base_field_audit_revision` bigint NOT NULL COMMENT 'Request base field audit revision',
    `before_field_audit_revision` bigint NOT NULL COMMENT 'Before transaction field audit revision',
    `after_field_audit_revision` bigint NOT NULL COMMENT 'After transaction field audit revision',
    `base_field_audit_head_hash` char(64) NOT NULL COMMENT 'Request base field audit head hash',
    `previous_head_hash` char(64) NOT NULL COMMENT 'Previous head hash',
    `new_head_hash` char(64) NOT NULL COMMENT 'New head hash',
    `hash_verification_json` text NOT NULL COMMENT 'Hash verification summary',
    `changed_at` datetime NOT NULL COMMENT 'Server change time',
    `client_ip` varchar(64) DEFAULT NULL COMMENT 'Client IP',
    `user_agent` varchar(512) DEFAULT NULL COMMENT 'User-Agent',
    `creator` varchar(64) DEFAULT '' COMMENT 'Creator',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
    `updater` varchar(64) DEFAULT '' COMMENT 'Updater',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT 'Deleted flag',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT 'Tenant ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_field_audit_batch_idempotency` (`tenant_id`, `execution_id`, `idempotency_key`),
    UNIQUE KEY `uk_field_audit_batch_signature` (`tenant_id`, `signature_id`),
    KEY `idx_field_audit_batch_execution_revision` (`tenant_id`, `execution_id`, `after_field_audit_revision`),
    KEY `idx_field_audit_batch_execution_time` (`tenant_id`, `execution_id`, `changed_at`)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='MES eDHR field audit batch';

  CREATE TABLE IF NOT EXISTS `mes_pro_batch_record_execution_field_audit_item` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `audit_batch_id` bigint NOT NULL COMMENT 'Field audit batch ID',
    `execution_id` bigint NOT NULL COMMENT 'eDHR execution ID',
    `field_audit_revision` bigint NOT NULL COMMENT 'Revision after this item',
    `batch_item_index` int NOT NULL COMMENT 'Item index in batch, starts from 1',
    `field_path` varchar(512) NOT NULL COMMENT 'Field path',
    `field_key` varchar(128) NOT NULL COMMENT 'Field key',
    `field_label` varchar(255) NOT NULL COMMENT 'Field label snapshot',
    `row_index` int NOT NULL COMMENT 'Row index',
    `column_index` int NOT NULL COMMENT 'Column index',
    `component` varchar(64) DEFAULT NULL COMMENT 'Component snapshot',
    `value_type` varchar(32) NOT NULL COMMENT 'Typed JSON value type',
    `old_value_json` longtext NOT NULL COMMENT 'Canonical old typed value JSON',
    `old_value_display` varchar(1000) NOT NULL COMMENT 'Old display value',
    `old_value_hash` char(64) NOT NULL COMMENT 'Old value hash',
    `new_value_json` longtext NOT NULL COMMENT 'Canonical new typed value JSON',
    `new_value_display` varchar(1000) NOT NULL COMMENT 'New display value',
    `new_value_hash` char(64) NOT NULL COMMENT 'New value hash',
    `reason_category` varchar(64) NOT NULL COMMENT 'Reason category',
    `reason_text` varchar(500) NOT NULL COMMENT 'Reason text',
    `actor_id` bigint NOT NULL COMMENT 'Actor ID',
    `actor_name` varchar(64) NOT NULL COMMENT 'Actor name snapshot',
    `signature_id` bigint NOT NULL COMMENT 'FIELD_CHANGE signature ID',
    `signature_projection_hash` char(64) NOT NULL COMMENT 'Signature projection hash',
    `previous_hash` char(64) NOT NULL COMMENT 'Previous item hash',
    `audit_hash` char(64) NOT NULL COMMENT 'This item hash',
    `before_cell_values_hash` char(64) NOT NULL COMMENT 'Batch before cell values hash',
    `after_cell_values_hash` char(64) NOT NULL COMMENT 'Batch after cell values hash',
    `execution_snapshot_hash` char(64) NOT NULL COMMENT 'Execution snapshot hash',
    `changed_at` datetime NOT NULL COMMENT 'Server change time',
    `creator` varchar(64) DEFAULT '' COMMENT 'Creator',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
    `updater` varchar(64) DEFAULT '' COMMENT 'Updater',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT 'Deleted flag',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT 'Tenant ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_field_audit_item_revision` (`tenant_id`, `execution_id`, `field_audit_revision`),
    UNIQUE KEY `uk_field_audit_item_hash` (`tenant_id`, `audit_hash`),
    KEY `idx_field_audit_item_field` (`tenant_id`, `execution_id`, `field_path`, `field_key`, `changed_at`),
    KEY `idx_field_audit_item_actor_time` (`tenant_id`, `actor_id`, `changed_at`),
    KEY `idx_field_audit_item_batch` (`tenant_id`, `audit_batch_id`)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='MES eDHR field audit item';

  INSERT INTO `system_menu`
    (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
  SELECT 900027, 'eDHR字段审计保存', 'mes:pro-batch-record-execution:field-audit-update', 3, 271, 900002, '', '', '', '', 0, b'1', b'1', b'1', 'system', NOW(), 'system', NOW(), b'0'
  WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'mes:pro-batch-record-execution:field-audit-update');
  INSERT INTO `system_menu`
    (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
  SELECT 900028, 'eDHR字段审计查询', 'mes:pro-batch-record-execution:field-audit-query', 3, 272, 900002, '', '', '', '', 0, b'1', b'1', b'1', 'system', NOW(), 'system', NOW(), b'0'
  WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'mes:pro-batch-record-execution:field-audit-query');
  INSERT INTO `system_menu`
    (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
  SELECT 900029, 'eDHR字段审计校验', 'mes:pro-batch-record-execution:field-audit-verify', 3, 273, 900002, '', '', '', '', 0, b'1', b'1', b'1', 'system', NOW(), 'system', NOW(), b'0'
  WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'mes:pro-batch-record-execution:field-audit-verify');
  INSERT INTO `system_menu`
    (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
  SELECT 900030, 'eDHR字段审计导出', 'mes:pro-batch-record-execution:field-audit-export', 3, 274, 900002, '', '', '', '', 0, b'1', b'1', b'1', 'system', NOW(), 'system', NOW(), b'0'
  WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'mes:pro-batch-record-execution:field-audit-export');
END$$
DELIMITER ;
CALL ensure_edhr_field_audit_schema();
DROP PROCEDURE IF EXISTS ensure_edhr_field_audit_schema;

DROP TRIGGER IF EXISTS `trg_field_audit_batch_no_update`;
DROP TRIGGER IF EXISTS `trg_field_audit_batch_no_delete`;
DROP TRIGGER IF EXISTS `trg_field_audit_item_no_update`;
DROP TRIGGER IF EXISTS `trg_field_audit_item_no_delete`;
DELIMITER $$
CREATE TRIGGER `trg_field_audit_batch_no_update`
BEFORE UPDATE ON `mes_pro_batch_record_execution_field_audit_batch`
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'eDHR field audit batch is append-only';
END$$
CREATE TRIGGER `trg_field_audit_batch_no_delete`
BEFORE DELETE ON `mes_pro_batch_record_execution_field_audit_batch`
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'eDHR field audit batch is append-only';
END$$
CREATE TRIGGER `trg_field_audit_item_no_update`
BEFORE UPDATE ON `mes_pro_batch_record_execution_field_audit_item`
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'eDHR field audit item is append-only';
END$$
CREATE TRIGGER `trg_field_audit_item_no_delete`
BEFORE DELETE ON `mes_pro_batch_record_execution_field_audit_item`
FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'eDHR field audit item is append-only';
END$$
DELIMITER ;
