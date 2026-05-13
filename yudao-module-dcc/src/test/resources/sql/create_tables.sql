CREATE TABLE IF NOT EXISTS `dcc_file_directory` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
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
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `directory_id` BIGINT NOT NULL,
  `subject_type` VARCHAR(32) NOT NULL,
  `subject_id` BIGINT NOT NULL,
  `can_query` TINYINT NOT NULL DEFAULT 0,
  `can_preview` TINYINT NOT NULL DEFAULT 0,
  `can_download` TINYINT NOT NULL DEFAULT 0,
  `active` TINYINT NOT NULL DEFAULT 1,
  `change_reason` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_file_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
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
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_id` BIGINT NOT NULL,
  `directory_id` BIGINT NOT NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_approval_position` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL,
  `name` VARCHAR(128) NOT NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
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

CREATE TABLE IF NOT EXISTS `dcc_position_assignment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `position_id` BIGINT NOT NULL,
  `assignment_type` VARCHAR(32) NOT NULL,
  `system_post_id` BIGINT NULL,
  `user_id` BIGINT NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
  `change_reason` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_category_approval_route` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_id` BIGINT NOT NULL,
  `version_no` INT NOT NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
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

CREATE TABLE IF NOT EXISTS `dcc_category_approval_route_node` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `route_id` BIGINT NOT NULL,
  `stage_no` INT NOT NULL,
  `stage_name` VARCHAR(128) NOT NULL,
  `candidate_source_type` VARCHAR(32) NOT NULL,
  `candidate_source_id` BIGINT NULL,
  `approve_method` VARCHAR(32) NOT NULL,
  `approve_ratio` INT NULL,
  `sort` INT NOT NULL DEFAULT 0,
  `required` TINYINT NOT NULL DEFAULT 1,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_id` BIGINT NOT NULL,
  `directory_id` BIGINT NOT NULL,
  `original_file_id` BIGINT NOT NULL,
  `stamped_file_id` BIGINT NULL,
  `title` VARCHAR(128) NOT NULL,
  `version_no` VARCHAR(64) NOT NULL,
  `effective_date` DATE NULL,
  `remark` VARCHAR(255) NULL,
  `status` VARCHAR(32) NOT NULL,
  `requester_id` BIGINT NOT NULL,
  `process_instance_id` VARCHAR(64) NULL,
  `process_definition_key` VARCHAR(128) NULL,
  `submitted_time` DATETIME NULL,
  `approved_time` DATETIME NULL,
  `rejected_time` DATETIME NULL,
  `stamped_time` DATETIME NULL,
  `reject_reason` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_route_snapshot` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `route_version_no` INT NOT NULL,
  `stage_no` INT NOT NULL,
  `candidate_source_type` VARCHAR(32) NOT NULL,
  `candidate_source_id` BIGINT NULL,
  `resolved_user_ids` VARCHAR(1000) NULL,
  `approve_method` VARCHAR(32) NOT NULL,
  `approve_ratio` INT NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_stamp` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `stamp_type` VARCHAR(32) NOT NULL,
  `template_id` VARCHAR(64) NOT NULL,
  `renderer_type` VARCHAR(32) NOT NULL,
  `stamp_text` VARCHAR(255) NULL,
  `output_format` VARCHAR(32) NOT NULL,
  `page_positions_json` VARCHAR(2000) NULL,
  `source_file_id` BIGINT NOT NULL,
  `output_file_id` BIGINT NULL,
  `status` VARCHAR(32) NOT NULL,
  `error_message` VARCHAR(500) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_access_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `action_type` VARCHAR(32) NOT NULL,
  `result` VARCHAR(32) NOT NULL,
  `reason` VARCHAR(255) NULL,
  `source_ip` VARCHAR(64) NULL,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);
