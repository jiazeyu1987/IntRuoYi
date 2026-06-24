-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=20260520_dcc_signature_menu_restore.sql,20260526_edhr_approval_archive_schema_contract.sql,20260528_signature_governance_menu.sql; type=menu; riskLevel=medium
-- 统一电子签名一级菜单。前置条件：旧文件签名菜单 6815、批记录签名菜单 900026 以及 signature-governance 权限项已存在或将由历史迁移创建。

SET NAMES utf8mb4;

SET @unified_signature_menu_id := 900218;
SET @unified_signature_overview_menu_id := 900410;
SET @unified_signature_file_menu_id := 900411;
SET @unified_signature_batch_menu_id := 900412;
SET @unified_signature_authorization_menu_id := 900413;
SET @unified_signature_retention_menu_id := 900414;
SET @unified_signature_periodic_review_menu_id := 900415;
SET @unified_signature_csv_package_menu_id := 900416;
SET @unified_signature_policy_menu_id := 900417;

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`,
 `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT @unified_signature_menu_id, '电子签名', 'signature-governance:policy:query', 2, 68, 0,
       '/signature-governance', 'ep:edit-pen', 'signature-governance/index', 'SignatureGovernanceWorkbench',
       0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0'
WHERE NOT EXISTS (
    SELECT 1
    FROM `system_menu`
    WHERE `deleted` = b'0'
      AND (`id` = @unified_signature_menu_id OR `path` = '/signature-governance')
);

UPDATE `system_menu`
SET `name` = '电子签名',
    `type` = 2,
    `sort` = 68,
    `parent_id` = 0,
    `path` = '/signature-governance',
    `icon` = 'ep:edit-pen',
    `component` = 'signature-governance/index',
    `component_name` = 'SignatureGovernanceWorkbench',
    `visible` = b'1',
    `updater` = 'unified-signature',
    `update_time` = NOW()
WHERE `id` = @unified_signature_menu_id
  AND `deleted` = b'0';

DROP PROCEDURE IF EXISTS `_unified_signature_menu_require_parent`;
DELIMITER //
CREATE PROCEDURE `_unified_signature_menu_require_parent`()
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM `system_menu`
        WHERE `deleted` = b'0'
          AND `id` = @unified_signature_menu_id
          AND `path` = '/signature-governance'
          AND `component` = 'signature-governance/index'
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Missing unified electronic signature menu 900218 /signature-governance';
    END IF;
END//
DELIMITER ;
CALL `_unified_signature_menu_require_parent`();
DROP PROCEDURE `_unified_signature_menu_require_parent`;

DROP PROCEDURE IF EXISTS `_unified_signature_menu_require_children`;
DELIMITER //
CREATE PROCEDURE `_unified_signature_menu_require_children`()
BEGIN
    IF EXISTS (
        SELECT 1
        FROM `system_menu`
        WHERE `deleted` = b'0'
          AND (
              (`id` = @unified_signature_overview_menu_id AND (`name` <> '总览' OR `path` <> 'overview' OR COALESCE(`component`, '') <> 'signature-governance/index' OR COALESCE(`component_name`, '') <> 'SignatureGovernanceOverview'))
              OR (`id` = @unified_signature_file_menu_id AND (`name` <> '文件签名记录' OR `path` <> 'file-signatures' OR COALESCE(`component`, '') <> 'signature-governance/index' OR COALESCE(`component_name`, '') <> 'SignatureGovernanceFileSignatures'))
              OR (`id` = @unified_signature_batch_menu_id AND (`name` <> '批记录签名记录' OR `path` <> 'batch-signatures' OR COALESCE(`component`, '') <> 'signature-governance/index' OR COALESCE(`component_name`, '') <> 'SignatureGovernanceBatchSignatures'))
              OR (`id` = @unified_signature_authorization_menu_id AND (`name` <> '用户授权' OR `path` <> 'authorizations' OR COALESCE(`component`, '') <> 'signature-governance/index' OR COALESCE(`component_name`, '') <> 'SignatureGovernanceAuthorizations'))
              OR (`id` = @unified_signature_retention_menu_id AND (`name` <> '长期留存' OR `path` <> 'retention' OR COALESCE(`component`, '') <> 'signature-governance/index' OR COALESCE(`component_name`, '') <> 'SignatureGovernanceRetention'))
              OR (`id` = @unified_signature_periodic_review_menu_id AND (`name` <> '周期复核' OR `path` <> 'periodic-review' OR COALESCE(`component`, '') <> 'signature-governance/index' OR COALESCE(`component_name`, '') <> 'SignatureGovernancePeriodicReview'))
              OR (`id` = @unified_signature_csv_package_menu_id AND (`name` <> 'CSV质量包' OR `path` <> 'csv-package' OR COALESCE(`component`, '') <> 'signature-governance/index' OR COALESCE(`component_name`, '') <> 'SignatureGovernanceCsvPackage'))
              OR (`id` = @unified_signature_policy_menu_id AND (`name` <> '统一策略' OR `path` <> 'policy' OR COALESCE(`component`, '') <> 'signature-governance/index' OR COALESCE(`component_name`, '') <> 'SignatureGovernancePolicy'))
          )
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Menu ids 900410-900417 are already used by another menu; cannot create unified electronic signature child menus';
    END IF;
END//
DELIMITER ;
CALL `_unified_signature_menu_require_children`();
DROP PROCEDURE `_unified_signature_menu_require_children`;

DROP TEMPORARY TABLE IF EXISTS `tmp_unified_signature_child_menu_ids`;
CREATE TEMPORARY TABLE `tmp_unified_signature_child_menu_ids` (
    `menu_id` BIGINT NOT NULL,
    PRIMARY KEY (`menu_id`)
);

INSERT INTO `tmp_unified_signature_child_menu_ids` (`menu_id`)
VALUES
    (@unified_signature_overview_menu_id),
    (@unified_signature_file_menu_id),
    (@unified_signature_batch_menu_id),
    (@unified_signature_authorization_menu_id),
    (@unified_signature_retention_menu_id),
    (@unified_signature_periodic_review_menu_id),
    (@unified_signature_csv_package_menu_id),
    (@unified_signature_policy_menu_id);

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`,
 `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES
  (@unified_signature_overview_menu_id, '总览', 'signature-governance:policy:query', 2, 1, @unified_signature_menu_id,
   'overview', 'ep:data-analysis', 'signature-governance/index', 'SignatureGovernanceOverview',
   0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0'),
  (@unified_signature_file_menu_id, '文件签名记录', 'dcc:controlled-file:signature:manage', 2, 2, @unified_signature_menu_id,
   'file-signatures', 'ep:document-checked', 'signature-governance/index', 'SignatureGovernanceFileSignatures',
   0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0'),
  (@unified_signature_batch_menu_id, '批记录签名记录', 'mes:pro-batch-record-execution:signature-query', 2, 3, @unified_signature_menu_id,
   'batch-signatures', 'ep:list', 'signature-governance/index', 'SignatureGovernanceBatchSignatures',
   0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0'),
  (@unified_signature_authorization_menu_id, '用户授权', 'dcc:controlled-file:signature:manage', 2, 4, @unified_signature_menu_id,
   'authorizations', 'ep:user', 'signature-governance/index', 'SignatureGovernanceAuthorizations',
   0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0'),
  (@unified_signature_retention_menu_id, '长期留存', 'signature-governance:retention:query', 2, 5, @unified_signature_menu_id,
   'retention', 'ep:collection', 'signature-governance/index', 'SignatureGovernanceRetention',
   0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0'),
  (@unified_signature_periodic_review_menu_id, '周期复核', 'signature-governance:periodic-review:query', 2, 6, @unified_signature_menu_id,
   'periodic-review', 'ep:refresh', 'signature-governance/index', 'SignatureGovernancePeriodicReview',
   0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0'),
  (@unified_signature_csv_package_menu_id, 'CSV质量包', 'signature-governance:csv-package:query', 2, 7, @unified_signature_menu_id,
   'csv-package', 'ep:document-copy', 'signature-governance/index', 'SignatureGovernanceCsvPackage',
   0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0'),
  (@unified_signature_policy_menu_id, '统一策略', 'signature-governance:policy:query', 2, 8, @unified_signature_menu_id,
   'policy', 'ep:setting', 'signature-governance/index', 'SignatureGovernancePolicy',
   0, b'1', b'1', b'1', 'unified-signature', NOW(), 'unified-signature', NOW(), b'0')
ON DUPLICATE KEY UPDATE
  `name` = VALUES(`name`),
  `permission` = VALUES(`permission`),
  `type` = VALUES(`type`),
  `sort` = VALUES(`sort`),
  `parent_id` = VALUES(`parent_id`),
  `path` = VALUES(`path`),
  `icon` = VALUES(`icon`),
  `component` = VALUES(`component`),
  `component_name` = VALUES(`component_name`),
  `status` = VALUES(`status`),
  `visible` = VALUES(`visible`),
  `keep_alive` = VALUES(`keep_alive`),
  `always_show` = VALUES(`always_show`),
  `updater` = VALUES(`updater`),
  `update_time` = VALUES(`update_time`),
  `deleted` = VALUES(`deleted`);

UPDATE `system_menu`
SET `name` = '文件签名记录',
    `type` = 3,
    `sort` = 1,
    `parent_id` = @unified_signature_file_menu_id,
    `path` = '',
    `icon` = '',
    `component` = '',
    `component_name` = '',
    `visible` = b'1',
    `updater` = 'unified-signature',
    `update_time` = NOW()
WHERE `id` = 6815
  AND `permission` = 'dcc:controlled-file:signature:manage'
  AND `deleted` = b'0';

UPDATE `system_menu`
SET `name` = '批记录签名记录',
    `type` = 3,
    `sort` = 1,
    `parent_id` = @unified_signature_batch_menu_id,
    `path` = '',
    `icon` = '',
    `component` = '',
    `component_name` = '',
    `visible` = b'1',
    `updater` = 'unified-signature',
    `update_time` = NOW()
WHERE `id` = 900026
  AND `permission` = 'mes:pro-batch-record-execution:signature-query'
  AND `deleted` = b'0';

UPDATE `system_menu`
SET `parent_id` = CASE
        WHEN `permission` IN ('signature-governance:policy:query', 'signature-governance:policy:manage') THEN @unified_signature_policy_menu_id
        WHEN `permission` IN ('signature-governance:retention:query', 'signature-governance:retention:manage') THEN @unified_signature_retention_menu_id
        WHEN `permission` IN ('signature-governance:periodic-review:query', 'signature-governance:periodic-review:manage') THEN @unified_signature_periodic_review_menu_id
        WHEN `permission` IN ('signature-governance:csv-package:query', 'signature-governance:csv-package:manage') THEN @unified_signature_csv_package_menu_id
        ELSE `parent_id`
    END,
    `updater` = 'unified-signature',
    `update_time` = NOW()
WHERE `permission` IN (
    'signature-governance:policy:query',
    'signature-governance:policy:manage',
    'signature-governance:retention:query',
    'signature-governance:retention:manage',
    'signature-governance:periodic-review:query',
    'signature-governance:periodic-review:manage',
    'signature-governance:csv-package:query',
    'signature-governance:csv-package:manage'
)
  AND `deleted` = b'0'
  AND `type` = 3
  AND `id` <> @unified_signature_menu_id
  AND `id` NOT IN (
      @unified_signature_overview_menu_id,
      @unified_signature_file_menu_id,
      @unified_signature_batch_menu_id,
      @unified_signature_authorization_menu_id,
      @unified_signature_retention_menu_id,
      @unified_signature_periodic_review_menu_id,
      @unified_signature_csv_package_menu_id,
      @unified_signature_policy_menu_id
  );

INSERT INTO `system_role_menu`
(`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT DISTINCT
    src.`role_id`,
    child.`menu_id`,
    'unified-signature',
    NOW(),
    'unified-signature',
    NOW(),
    b'0',
    src.`tenant_id`
FROM `system_role_menu` src
CROSS JOIN `tmp_unified_signature_child_menu_ids` child
WHERE src.`deleted` = b'0'
  AND src.`menu_id` = @unified_signature_menu_id
  AND NOT EXISTS (
      SELECT 1
      FROM `system_role_menu` existing
      WHERE existing.`role_id` = src.`role_id`
        AND existing.`menu_id` = child.`menu_id`
        AND existing.`tenant_id` = src.`tenant_id`
        AND existing.`deleted` = b'0'
  );

DROP TEMPORARY TABLE IF EXISTS `tmp_unified_signature_child_menu_ids`;
