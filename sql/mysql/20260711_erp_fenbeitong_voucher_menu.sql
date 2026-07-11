-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=20260711_erp_fenbeitong_voucher_process,20260711_erp_fenbeitong_voucher_config; type=menu; riskLevel=medium
-- Fenbeitong to Kingdee draft voucher page menu seed.

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 991200, '分贝通凭证', 'erp:fenbeitong-voucher:query', 2, 90, 2645, 'fenbeitong-voucher', 'ep:tickets', 'erp/finance/fenbeitong-voucher/index', 'ErpFenbeitongVoucher', 0, b'1', b'1', b'1', '', NOW(), '', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 991200);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 991201, '分贝通凭证查询', 'erp:fenbeitong-voucher:query', 3, 1, 991200, '', '', '', NULL, 0, b'1', b'1', b'1', '', NOW(), '', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 991201);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 991202, '分贝通凭证配置', 'erp:fenbeitong-voucher:config', 3, 2, 991200, '', '', '', NULL, 0, b'1', b'1', b'1', '', NOW(), '', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 991202);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 991203, '分贝通凭证保存', 'erp:fenbeitong-voucher:save', 3, 3, 991200, '', '', '', NULL, 0, b'1', b'1', b'1', '', NOW(), '', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 991203);

INSERT INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT DISTINCT rm.role_id, 991200, '', NOW(), '', NOW(), b'0', rm.tenant_id
FROM `system_role_menu` rm
WHERE rm.menu_id = 2645
  AND NOT EXISTS (
    SELECT 1 FROM `system_role_menu` ex WHERE ex.role_id = rm.role_id AND ex.menu_id = 991200 AND ex.deleted = b'0'
  );

INSERT INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT DISTINCT rm.role_id, 991201, '', NOW(), '', NOW(), b'0', rm.tenant_id
FROM `system_role_menu` rm
WHERE rm.menu_id = 2645
  AND NOT EXISTS (
    SELECT 1 FROM `system_role_menu` ex WHERE ex.role_id = rm.role_id AND ex.menu_id = 991201 AND ex.deleted = b'0'
  );

INSERT INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT DISTINCT rm.role_id, 991202, '', NOW(), '', NOW(), b'0', rm.tenant_id
FROM `system_role_menu` rm
WHERE rm.menu_id = 2645
  AND NOT EXISTS (
    SELECT 1 FROM `system_role_menu` ex WHERE ex.role_id = rm.role_id AND ex.menu_id = 991202 AND ex.deleted = b'0'
  );

INSERT INTO `system_role_menu` (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT DISTINCT rm.role_id, 991203, '', NOW(), '', NOW(), b'0', rm.tenant_id
FROM `system_role_menu` rm
WHERE rm.menu_id = 2645
  AND NOT EXISTS (
    SELECT 1 FROM `system_role_menu` ex WHERE ex.role_id = rm.role_id AND ex.menu_id = 991203 AND ex.deleted = b'0'
  );

UPDATE `system_tenant_package`
SET `menu_ids` = CAST(JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 991200) AS CHAR)
WHERE JSON_CONTAINS(CAST(`menu_ids` AS JSON), CAST('2645' AS JSON), '$')
  AND NOT JSON_CONTAINS(CAST(`menu_ids` AS JSON), CAST('991200' AS JSON), '$');

UPDATE `system_tenant_package`
SET `menu_ids` = CAST(JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 991201) AS CHAR)
WHERE JSON_CONTAINS(CAST(`menu_ids` AS JSON), CAST('2645' AS JSON), '$')
  AND NOT JSON_CONTAINS(CAST(`menu_ids` AS JSON), CAST('991201' AS JSON), '$');

UPDATE `system_tenant_package`
SET `menu_ids` = CAST(JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 991202) AS CHAR)
WHERE JSON_CONTAINS(CAST(`menu_ids` AS JSON), CAST('2645' AS JSON), '$')
  AND NOT JSON_CONTAINS(CAST(`menu_ids` AS JSON), CAST('991202' AS JSON), '$');

UPDATE `system_tenant_package`
SET `menu_ids` = CAST(JSON_ARRAY_APPEND(CAST(`menu_ids` AS JSON), '$', 991203) AS CHAR)
WHERE JSON_CONTAINS(CAST(`menu_ids` AS JSON), CAST('2645' AS JSON), '$')
  AND NOT JSON_CONTAINS(CAST(`menu_ids` AS JSON), CAST('991203' AS JSON), '$');
