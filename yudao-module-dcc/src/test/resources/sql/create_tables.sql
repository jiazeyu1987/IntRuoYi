CREATE TABLE IF NOT EXISTS `dcc_file_directory` (
  `id` BIGINT NOT NULL,
  `parent_id` BIGINT NULL,
  `code` VARCHAR(64) NOT NULL,
  `name` VARCHAR(128) NOT NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
  `sort` INT NOT NULL DEFAULT 0,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_directory_access_rule` (
  `id` BIGINT NOT NULL,
  `directory_id` BIGINT NOT NULL,
  `subject_type` INT NOT NULL,
  `subject_id` BIGINT NOT NULL,
  `access_level` INT NOT NULL,
  `inherit_flag` TINYINT NOT NULL DEFAULT 0,
  `status` INT NOT NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_file_category` (
  `id` BIGINT NOT NULL,
  `code` VARCHAR(64) NOT NULL,
  `name` VARCHAR(128) NOT NULL,
  `parent_id` BIGINT NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
  `sort` INT NOT NULL DEFAULT 0,
  `source` VARCHAR(32) NOT NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_category_directory_binding` (
  `id` BIGINT NOT NULL,
  `category_id` BIGINT NOT NULL,
  `directory_id` BIGINT NOT NULL,
  `binding_type` INT NOT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_approval_position` (
  `id` BIGINT NOT NULL,
  `code` VARCHAR(64) NOT NULL,
  `name` VARCHAR(128) NOT NULL,
  `dept_id` BIGINT NULL,
  `status` INT NOT NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_position_assignment` (
  `id` BIGINT NOT NULL,
  `position_id` BIGINT NOT NULL,
  `user_id` BIGINT NULL,
  `dept_id` BIGINT NULL,
  `primary_assignment` TINYINT NOT NULL DEFAULT 0,
  `status` INT NOT NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_category_approval_route` (
  `id` BIGINT NOT NULL,
  `category_id` BIGINT NOT NULL,
  `route_code` VARCHAR(64) NOT NULL,
  `route_name` VARCHAR(128) NOT NULL,
  `version` INT NOT NULL,
  `status` INT NOT NULL,
  `default_flag` TINYINT NOT NULL DEFAULT 0,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_category_approval_route_node` (
  `id` BIGINT NOT NULL,
  `route_id` BIGINT NOT NULL,
  `node_key` VARCHAR(64) NOT NULL,
  `node_name` VARCHAR(128) NOT NULL,
  `approval_mode` INT NOT NULL,
  `approver_type` INT NOT NULL,
  `approver_ref_id` BIGINT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `required_flag` TINYINT NOT NULL DEFAULT 1,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file` (
  `id` BIGINT NOT NULL,
  `file_code` VARCHAR(64) NOT NULL,
  `file_name` VARCHAR(255) NOT NULL,
  `category_id` BIGINT NOT NULL,
  `directory_id` BIGINT NOT NULL,
  `route_id` BIGINT NULL,
  `route_snapshot_id` BIGINT NULL,
  `source_file_path` VARCHAR(500) NOT NULL,
  `version` INT NOT NULL,
  `status` INT NOT NULL,
  `submitter_id` BIGINT NOT NULL,
  `current_approval_node_key` VARCHAR(64) NULL,
  `published_at` DATETIME NULL,
  `effective_time` DATETIME NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_route_snapshot` (
  `id` BIGINT NOT NULL,
  `file_id` BIGINT NOT NULL,
  `route_id` BIGINT NOT NULL,
  `route_version` INT NOT NULL,
  `snapshot_json` VARCHAR(4000) NOT NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_stamp` (
  `id` BIGINT NOT NULL,
  `file_id` BIGINT NOT NULL,
  `stamp_type` INT NOT NULL,
  `stamp_status` INT NOT NULL,
  `template_code` VARCHAR(64) NOT NULL,
  `retry_count` INT NOT NULL DEFAULT 0,
  `last_retry_time` DATETIME NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_access_log` (
  `id` BIGINT NOT NULL,
  `file_id` BIGINT NOT NULL,
  `directory_id` BIGINT NOT NULL,
  `access_type` INT NOT NULL,
  `access_result` INT NOT NULL,
  `operator_id` BIGINT NOT NULL,
  `operator_ip` VARCHAR(64) NULL,
  `operator_user_agent` VARCHAR(255) NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);
