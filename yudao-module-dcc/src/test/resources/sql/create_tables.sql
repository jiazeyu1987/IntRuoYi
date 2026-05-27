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
  `description` VARCHAR(255) NULL,
  `distribution_required` TINYINT NOT NULL DEFAULT 0,
  `training_required` TINYINT NOT NULL DEFAULT 0,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_file_category_permission_rule` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_id` BIGINT NOT NULL,
  `action_type` VARCHAR(32) NOT NULL,
  `subject_type` VARCHAR(32) NOT NULL,
  `subject_id` BIGINT NOT NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
  `remark` VARCHAR(255) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_file_category_distribution_rule` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_id` BIGINT NOT NULL,
  `department_id` BIGINT NOT NULL,
  `distribution_medium` VARCHAR(32) NOT NULL DEFAULT 'PUBLIC_FOLDER',
  `active` TINYINT NOT NULL DEFAULT 1,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  CONSTRAINT `uk_dcc_category_distribution_department` UNIQUE (`category_id`, `department_id`)
);

CREATE TABLE IF NOT EXISTS `dcc_file_category_training_rule` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_id` BIGINT NOT NULL,
  `department_id` BIGINT NOT NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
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
  PRIMARY KEY (`id`),
  CONSTRAINT `uk_dcc_category_directory_binding` UNIQUE (`category_id`, `directory_id`)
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
  `role_id` BIGINT NULL,
  `post_id` BIGINT NULL,
  `department_id` BIGINT NULL,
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
  `stage_code` VARCHAR(64) NULL,
  `stage_name` VARCHAR(128) NOT NULL,
  `stage_order` INT NULL,
  `candidate_source_type` VARCHAR(32) NOT NULL,
  `candidate_source_id` BIGINT NULL,
  `candidate_source_ids` VARCHAR(1000) NULL,
  `approve_method` VARCHAR(32) NOT NULL,
  `approve_ratio` INT NULL,
  `require_all_approvals` TINYINT NOT NULL DEFAULT 0,
  `required` TINYINT NOT NULL DEFAULT 1,
  `sort` INT NOT NULL DEFAULT 0,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_master` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category_id` BIGINT NOT NULL,
  `file_name` VARCHAR(128) NOT NULL,
  `file_number` VARCHAR(64) NOT NULL,
  `current_active_controlled_file_id` BIGINT NULL,
  `status` VARCHAR(32) NOT NULL,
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
  `master_id` BIGINT NOT NULL,
  `category_id` BIGINT NOT NULL,
  `directory_id` BIGINT NOT NULL,
  `source_file_id` BIGINT NOT NULL,
  `original_file_id` BIGINT NOT NULL,
  `drawing_pdf_file_id` BIGINT NULL,
  `training_record_file_id` BIGINT NULL,
  `published_file_id` BIGINT NULL,
  `stamped_file_id` BIGINT NULL,
  `file_name` VARCHAR(128) NOT NULL,
  `title` VARCHAR(128) NOT NULL,
  `file_number` VARCHAR(64) NOT NULL,
  `product_code` VARCHAR(32) NULL,
  `need_training` BIT NOT NULL DEFAULT 0,
  `process_type` VARCHAR(32) NOT NULL DEFAULT 'CONTROLLED_FILE',
  `version_no` VARCHAR(64) NOT NULL,
  `effective_date` DATE NULL,
  `remark` VARCHAR(255) NULL,
  `status` VARCHAR(64) NOT NULL,
  `submitter_id` BIGINT NOT NULL,
  `requester_id` BIGINT NOT NULL,
  `process_instance_id` VARCHAR(64) NULL,
  `process_definition_key` VARCHAR(128) NULL,
  `submitted_time` DATETIME NULL,
  `approved_time` DATETIME NULL,
  `published_time` DATETIME NULL,
  `rejected_time` DATETIME NULL,
  `stamped_time` DATETIME NULL,
  `obsoleted_by` BIGINT NULL,
  `obsoleted_time` DATETIME NULL,
  `obsolete_reason` VARCHAR(255) NULL,
  `superseded_by_file_id` BIGINT NULL,
  `reject_reason` VARCHAR(255) NULL,
  `finalization_error` VARCHAR(500) NULL,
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
  `stage_code` VARCHAR(64) NULL,
  `stage_name` VARCHAR(128) NULL,
  `stage_order` INT NULL,
  `candidate_source_type` VARCHAR(32) NOT NULL,
  `candidate_source_id` BIGINT NULL,
  `candidate_source_ids` VARCHAR(1000) NULL,
  `resolved_user_ids` VARCHAR(1000) NULL,
  `approve_method` VARCHAR(32) NOT NULL,
  `approve_ratio` INT NULL,
  `require_all_approvals` TINYINT NOT NULL DEFAULT 0,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_external_file_review` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `external_source` VARCHAR(128) NOT NULL,
  `external_owner` VARCHAR(128) NOT NULL,
  `review_reason` VARCHAR(500) NOT NULL,
  `participant_user_ids` VARCHAR(500) NOT NULL,
  `review_conclusion` VARCHAR(64) NULL,
  `conclusion_comment` VARCHAR(1000) NULL,
  `output_file_id` BIGINT NULL,
  `closed_time` DATETIME NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_signature` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `task_id` VARCHAR(64) NOT NULL,
  `actor_id` BIGINT NOT NULL,
  `action_type` VARCHAR(32) NOT NULL,
  `signature_mode` VARCHAR(32) NOT NULL,
  `password_verified` TINYINT NOT NULL DEFAULT 0,
  `comment` VARCHAR(500) NULL,
  `signed_at` DATETIME NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_approval_print_template` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `template_file_id` BIGINT NOT NULL,
  `template_file_name` VARCHAR(255) NOT NULL,
  `template_file_content_type` VARCHAR(255) NULL,
  `active` TINYINT NOT NULL DEFAULT 1,
  `remark` VARCHAR(500) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_electronic_signature_authorization` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `electronic_signature_enabled` TINYINT NOT NULL DEFAULT 1,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_distribution` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `department_id` BIGINT NOT NULL,
  `distribution_medium` VARCHAR(32) NOT NULL DEFAULT 'PUBLIC_FOLDER',
  `status` VARCHAR(32) NOT NULL,
  `acknowledged_by` BIGINT NULL,
  `acknowledged_at` DATETIME NULL,
  `recovered_by` BIGINT NULL,
  `recovered_at` DATETIME NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_distribution_recipient` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `distribution_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `message_job_id` BIGINT NULL,
  `read_at` DATETIME NULL,
  `acknowledged_at` DATETIME NULL,
  `ack_comment` VARCHAR(1000) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `department_id` BIGINT NOT NULL,
  `status` VARCHAR(32) NOT NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training_assignment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `training_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `message_job_id` BIGINT NULL,
  `status` VARCHAR(32) NOT NULL,
  `acknowledged_at` DATETIME NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training_progress` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `required_view_seconds` INT NOT NULL DEFAULT 600,
  `accumulated_view_seconds` INT NOT NULL DEFAULT 0,
  `first_viewed_at` DATETIME NULL,
  `last_viewed_at` DATETIME NULL,
  `acknowledged_at` DATETIME NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_training_view_session` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `training_progress_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `client_session_id` VARCHAR(64) NOT NULL,
  `started_at` DATETIME NOT NULL,
  `last_heartbeat_at` DATETIME NULL,
  `ended_at` DATETIME NULL,
  `accumulated_seconds` INT NOT NULL DEFAULT 0,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_message_job` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `business_type` VARCHAR(32) NOT NULL,
  `business_id` BIGINT NOT NULL,
  `template_code` VARCHAR(64) NOT NULL,
  `recipient_user_id` BIGINT NOT NULL,
  `status` VARCHAR(32) NOT NULL,
  `error_message` VARCHAR(500) NULL,
  `sent_at` DATETIME NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_nas_transfer_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `operator_user_id` BIGINT NOT NULL,
  `template_category_id` BIGINT NOT NULL,
  `effective_date` DATE NOT NULL,
  `selected_nas_paths_json` LONGTEXT NOT NULL,
  `status` VARCHAR(32) NOT NULL,
  `next_check_at` DATETIME NULL,
  `last_run_at` DATETIME NULL,
  `completed_at` DATETIME NULL,
  `last_failure_message` VARCHAR(512) NULL,
  `failure_report_path` VARCHAR(512) NULL,
  `failure_report_generated_at` VARCHAR(64) NULL,
  `failure_report_error` VARCHAR(512) NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_nas_transfer_task_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `task_id` BIGINT NOT NULL,
  `parent_item_id` BIGINT NULL,
  `item_type` VARCHAR(16) NOT NULL,
  `nas_path` VARCHAR(512) NOT NULL,
  `item_name` VARCHAR(255) NOT NULL,
  `status` VARCHAR(32) NOT NULL,
  `attempt_count` INT NOT NULL DEFAULT 0,
  `failure_stage` VARCHAR(32) NULL,
  `last_error` VARCHAR(512) NULL,
  `resolved_directory_id` BIGINT NULL,
  `resolved_category_id` BIGINT NULL,
  `directory_outcome` VARCHAR(16) NULL,
  `category_outcome` VARCHAR(16) NULL,
  `preview_download_only` BIT NOT NULL DEFAULT 0,
  `last_attempt_at` DATETIME NULL,
  `completed_at` DATETIME NULL,
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_obsolete_audit` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `controlled_file_id` BIGINT NOT NULL,
  `operator_id` BIGINT NOT NULL,
  `obsolete_reason` VARCHAR(255) NOT NULL,
  `status_before` VARCHAR(32) NOT NULL,
  `status_after` VARCHAR(32) NOT NULL,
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
  `tenant_id` BIGINT NOT NULL DEFAULT 0,
  `create_time` DATETIME NULL,
  `update_time` DATETIME NULL,
  `creator` VARCHAR(64) NULL,
  `updater` VARCHAR(64) NULL,
  `deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
);
