-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=20260520_dcc_signature_menu_restore.sql,20260526_edhr_approval_archive_schema_contract.sql,20260528_signature_governance_menu.sql; type=menu; riskLevel=medium
-- 统一电子签名一级菜单。前置条件：旧文件签名菜单 6815、批记录签名菜单 900026 以及 signature-governance 权限项已存在或将由历史迁移创建。

SET @unified_signature_menu_id := 900218;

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

UPDATE `system_menu`
SET `name` = '文件签名记录',
    `type` = 3,
    `sort` = 1,
    `parent_id` = 900218,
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
    `sort` = 2,
    `parent_id` = 900218,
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
SET `parent_id` = 900218,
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
  AND `id` <> @unified_signature_menu_id;

INSERT INTO `system_role_menu`
(`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT DISTINCT src.`role_id`, @unified_signature_menu_id, 'unified-signature', NOW(), 'unified-signature', NOW(), b'0', src.`tenant_id`
FROM `system_role_menu` src
JOIN `system_menu` menu
  ON menu.`id` = src.`menu_id`
 AND menu.`deleted` = b'0'
WHERE src.`deleted` = b'0'
  AND (
      src.`menu_id` IN (6815, 900026)
      OR menu.`permission` IN (
          'dcc:controlled-file:signature:manage',
          'mes:pro-batch-record-execution:signature-query',
          'signature-governance:policy:query',
          'signature-governance:policy:manage',
          'signature-governance:retention:query',
          'signature-governance:retention:manage',
          'signature-governance:periodic-review:query',
          'signature-governance:periodic-review:manage',
          'signature-governance:csv-package:query',
          'signature-governance:csv-package:manage'
      )
  )
  AND NOT EXISTS (
      SELECT 1
      FROM `system_role_menu` existing
      WHERE existing.`role_id` = src.`role_id`
        AND existing.`menu_id` = @unified_signature_menu_id
        AND existing.`tenant_id` = src.`tenant_id`
        AND existing.`deleted` = b'0'
  );
