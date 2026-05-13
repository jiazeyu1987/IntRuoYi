-- DCC v1 backend foundation schema for MySQL.
-- Safe to run repeatedly: creates missing tables only and inserts only missing menu permissions.

CREATE TABLE IF NOT EXISTS `dcc_file_directory` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `parent_id` bigint DEFAULT NULL,
  `code` varchar(64) NOT NULL,
  `name` varchar(128) NOT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `sort` int NOT NULL DEFAULT 0,
  `remark` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_file_directory_parent_code` (`parent_id`, `code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鏂囦欢鐩綍';

CREATE TABLE IF NOT EXISTS `dcc_directory_access_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `directory_id` bigint NOT NULL,
  `subject_type` varchar(32) NOT NULL,
  `subject_id` bigint NOT NULL,
  `can_query` tinyint NOT NULL DEFAULT 0,
  `can_preview` tinyint NOT NULL DEFAULT 0,
  `can_download` tinyint NOT NULL DEFAULT 0,
  `active` tinyint NOT NULL DEFAULT 1,
  `change_reason` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_access_rule_directory` (`directory_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鐩綍璁块棶瑙勫垯';

CREATE TABLE IF NOT EXISTS `dcc_file_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(64) NOT NULL,
  `name` varchar(128) NOT NULL,
  `parent_id` bigint DEFAULT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `sort` int NOT NULL DEFAULT 0,
  `source` varchar(32) NOT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_file_category_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鏂囦欢鍒嗙被';

CREATE TABLE IF NOT EXISTS `dcc_category_directory_binding` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `directory_id` bigint NOT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_category_directory_binding` (`category_id`, `directory_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鍒嗙被鐩綍缁戝畾';

CREATE TABLE IF NOT EXISTS `dcc_approval_position` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(64) NOT NULL,
  `name` varchar(128) NOT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `source` varchar(32) NOT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_approval_position_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 瀹℃壒宀椾綅';

CREATE TABLE IF NOT EXISTS `dcc_position_assignment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `position_id` bigint NOT NULL,
  `assignment_type` varchar(32) NOT NULL,
  `system_post_id` bigint DEFAULT NULL,
  `user_id` bigint DEFAULT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `change_reason` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_position_assignment_position` (`position_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 宀椾綅鍒嗛厤';

CREATE TABLE IF NOT EXISTS `dcc_category_approval_route` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `version_no` int NOT NULL,
  `active` tinyint NOT NULL DEFAULT 1,
  `effective_time` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dcc_category_route_version` (`category_id`, `version_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鍒嗙被瀹℃壒璺嚎';

CREATE TABLE IF NOT EXISTS `dcc_category_approval_route_node` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `route_id` bigint NOT NULL,
  `stage_no` int NOT NULL,
  `stage_name` varchar(128) NOT NULL,
  `candidate_source_type` varchar(32) NOT NULL,
  `candidate_source_id` bigint DEFAULT NULL,
  `approve_method` varchar(32) NOT NULL,
  `approve_ratio` int DEFAULT NULL,
  `required` tinyint NOT NULL DEFAULT 1,
  `sort` int NOT NULL DEFAULT 0,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_route_node_route` (`route_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鍒嗙被瀹℃壒璺嚎鑺傜偣';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL,
  `directory_id` bigint NOT NULL,
  `original_file_id` bigint NOT NULL,
  `stamped_file_id` bigint DEFAULT NULL,
  `title` varchar(128) NOT NULL,
  `version_no` varchar(64) NOT NULL,
  `effective_date` date DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `status` varchar(32) NOT NULL,
  `requester_id` bigint NOT NULL,
  `process_instance_id` varchar(64) DEFAULT NULL,
  `process_definition_key` varchar(128) DEFAULT NULL,
  `submitted_time` datetime DEFAULT NULL,
  `approved_time` datetime DEFAULT NULL,
  `rejected_time` datetime DEFAULT NULL,
  `stamped_time` datetime DEFAULT NULL,
  `reject_reason` varchar(255) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_controlled_file_category` (`category_id`),
  KEY `idx_dcc_controlled_file_directory` (`directory_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鍙楁帶鏂囦欢';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_route_snapshot` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `controlled_file_id` bigint NOT NULL,
  `route_version_no` int NOT NULL,
  `stage_no` int NOT NULL,
  `candidate_source_type` varchar(32) NOT NULL,
  `candidate_source_id` bigint DEFAULT NULL,
  `resolved_user_ids` varchar(1000) DEFAULT NULL,
  `approve_method` varchar(32) NOT NULL,
  `approve_ratio` int DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_route_snapshot_file` (`controlled_file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鍙楁帶鏂囦欢璺嚎蹇収';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_stamp` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `controlled_file_id` bigint NOT NULL,
  `stamp_type` varchar(32) NOT NULL,
  `template_id` varchar(64) NOT NULL,
  `renderer_type` varchar(32) NOT NULL,
  `stamp_text` varchar(255) DEFAULT NULL,
  `output_format` varchar(32) NOT NULL,
  `page_positions_json` varchar(2000) DEFAULT NULL,
  `source_file_id` bigint NOT NULL,
  `output_file_id` bigint DEFAULT NULL,
  `status` varchar(32) NOT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_file_stamp_file` (`controlled_file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鍙楁帶鏂囦欢鐩栫珷璁板綍';

CREATE TABLE IF NOT EXISTS `dcc_controlled_file_access_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `controlled_file_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `action_type` varchar(32) NOT NULL,
  `result` varchar(32) NOT NULL,
  `reason` varchar(255) DEFAULT NULL,
  `source_ip` varchar(64) DEFAULT NULL,
  `tenant_id` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `creator` varchar(64) DEFAULT NULL,
  `updater` varchar(64) DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_dcc_access_log_file` (`controlled_file_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DCC 鍙楁帶鏂囦欢璁块棶鏃ュ織';

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6800, 'DCC文控中心', '', 1, 70, 0, '/dcc', 'ep:files', '', 'DccRoot', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 6800 OR `path` = '/dcc');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6801, 'DCC目录管理', 'dcc:controlled-file:directory:manage', 2, 1, 6800, 'controlled-file/directories', 'ep:folder', 'dcc/controlled-file/directories/index', 'DccControlledFileDirectories', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:directory:manage');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6802, 'DCC访问规则', 'dcc:controlled-file:access-rule:manage', 2, 2, 6800, 'controlled-file/access-rules', 'ep:lock', 'dcc/controlled-file/access-rules/index', 'DccControlledFileAccessRules', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:access-rule:manage');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6803, 'DCC文件类别', 'dcc:controlled-file:category:manage', 2, 3, 6800, 'controlled-file/categories', 'ep:collection-tag', 'dcc/controlled-file/categories/index', 'DccControlledFileCategories', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:category:manage');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6804, 'DCC岗位分配', 'dcc:controlled-file:position:manage', 2, 4, 6800, 'controlled-file/positions', 'ep:user', 'dcc/controlled-file/positions/index', 'DccControlledFilePositions', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:position:manage');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6805, 'DCC审批路线', 'dcc:controlled-file:route:manage', 2, 5, 6800, 'controlled-file/routes', 'ep:share', 'dcc/controlled-file/routes/index', 'DccControlledFileRoutes', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:route:manage');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6806, 'DCC受控上传', 'dcc:controlled-file:submit', 2, 6, 6800, 'controlled-file/upload', 'ep:upload', 'dcc/controlled-file/upload/index', 'DccControlledFileUpload', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:submit');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6807, 'DCC受控浏览', 'dcc:controlled-file:query', 2, 7, 6800, 'controlled-file/browser', 'ep:document', 'dcc/controlled-file/browser/index', 'DccControlledFileBrowser', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:query' AND `path` = 'controlled-file/browser');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6810, 'DCC受控预览', 'dcc:controlled-file:preview', 3, 1, 6807, '', '', '', '', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:preview');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6811, 'DCC受控下载', 'dcc:controlled-file:download', 3, 2, 6807, '', '', '', '', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:download');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6812, 'DCC盖章重试', 'dcc:controlled-file:stamp:retry', 3, 3, 6807, '', '', '', '', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'dcc:controlled-file:stamp:retry');
 
INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6813, 'DCC我的文件', 'dcc:controlled-file:query', 2, 8, 6800, 'controlled-file/mine', 'ep:files', 'dcc/controlled-file/mine/index', 'DccControlledFileMine', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `path` = 'controlled-file/mine');

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6814, 'DCC审批任务', 'dcc:controlled-file:query', 2, 9, 6800, 'controlled-file/approval-tasks', 'ep:checked', 'dcc/controlled-file/approval-tasks/index', 'DccControlledFileApprovalTasks', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `path` = 'controlled-file/approval-tasks');


