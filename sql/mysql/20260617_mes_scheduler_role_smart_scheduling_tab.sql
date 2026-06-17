-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=20260615_mes_scheduler_workbench_only_summary; type=schema; riskLevel=medium
SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS ensure_mes_scheduler_role_smart_scheduling_tab;

DELIMITER //
CREATE PROCEDURE ensure_mes_scheduler_role_smart_scheduling_tab()
BEGIN
  IF EXISTS (
    SELECT 1
    FROM `system_tenant_package`
    WHERE `deleted` = b'0'
      AND NOT JSON_VALID(`menu_ids`)
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Invalid system_tenant_package.menu_ids JSON; cannot grant MES scheduler role smart scheduling tab';
  END IF;

  IF (
    SELECT COUNT(*)
    FROM `system_menu`
    WHERE `id` IN (900120, 5590, 5580, 5262, 5540)
      AND `deleted` = b'0'
      AND `status` = 0
      AND `visible` = b'1'
  ) <> 5 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing MES smart scheduling core menu ids 900120/5590/5580/5262/5540; cannot grant scheduler role tab';
  END IF;

  DROP TEMPORARY TABLE IF EXISTS `tmp_mes_scheduler_role_targets`;
  CREATE TEMPORARY TABLE `tmp_mes_scheduler_role_targets` (
    `role_id` bigint NOT NULL,
    `tenant_id` bigint NOT NULL,
    `role_name` varchar(64) NOT NULL,
    `role_code` varchar(64) NOT NULL,
    PRIMARY KEY (`role_id`, `tenant_id`)
  );

  INSERT IGNORE INTO `tmp_mes_scheduler_role_targets` (
    `role_id`, `tenant_id`, `role_name`, `role_code`
  )
  SELECT
    `role`.`id`,
    `role`.`tenant_id`,
    `role`.`name`,
    `role`.`code`
  FROM `system_role` AS `role`
  JOIN `system_tenant` AS `tenant`
    ON `tenant`.`id` = `role`.`tenant_id`
   AND `tenant`.`deleted` = b'0'
  JOIN `system_tenant_package` AS `tenant_package`
    ON `tenant_package`.`id` = `tenant`.`package_id`
   AND `tenant_package`.`deleted` = b'0'
   AND JSON_VALID(`tenant_package`.`menu_ids`)
  WHERE `role`.`deleted` = b'0'
    AND `role`.`status` = 0
    AND (
      `role`.`name` IN ('排产员', '计划员', '生产计划员', '排产员/计划员')
      OR `role`.`code` IN ('planner', 'scheduler', 'mes_planner', 'mes_scheduler', 'production_planner', 'production_scheduler')
    )
    AND JSON_CONTAINS(CAST(`tenant_package`.`menu_ids` AS JSON), CAST('900120' AS JSON), '$');

  IF NOT EXISTS (
    SELECT 1
    FROM `tmp_mes_scheduler_role_targets`
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing enabled MES scheduler/planner role with smart scheduling tenant package; cannot grant scheduler role tab';
  END IF;

  IF EXISTS (
    SELECT 1
    FROM `tmp_mes_scheduler_role_targets` AS `target_role`
    JOIN `system_tenant` AS `tenant`
      ON `tenant`.`id` = `target_role`.`tenant_id`
     AND `tenant`.`deleted` = b'0'
    JOIN `system_tenant_package` AS `tenant_package`
      ON `tenant_package`.`id` = `tenant`.`package_id`
     AND `tenant_package`.`deleted` = b'0'
     AND JSON_VALID(`tenant_package`.`menu_ids`)
    JOIN `system_menu` AS `smart_menu`
      ON `smart_menu`.`id` IN (900120, 5590, 5580, 5262, 5540)
     AND `smart_menu`.`deleted` = b'0'
    WHERE NOT JSON_CONTAINS(CAST(`tenant_package`.`menu_ids` AS JSON), CAST(CONCAT('', `smart_menu`.`id`) AS JSON), '$')
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing MES smart scheduling core menu in tenant package; cannot grant scheduler role tab';
  END IF;

  INSERT INTO `system_role_menu` (
    `role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`
  )
  SELECT
    `target_role`.`role_id`,
    `smart_menu`.`id`,
    '1',
    NOW(),
    '1',
    NOW(),
    b'0',
    `target_role`.`tenant_id`
  FROM `tmp_mes_scheduler_role_targets` AS `target_role`
  JOIN `system_tenant` AS `tenant`
    ON `tenant`.`id` = `target_role`.`tenant_id`
   AND `tenant`.`deleted` = b'0'
  JOIN `system_tenant_package` AS `tenant_package`
    ON `tenant_package`.`id` = `tenant`.`package_id`
   AND `tenant_package`.`deleted` = b'0'
   AND JSON_VALID(`tenant_package`.`menu_ids`)
  JOIN `system_menu` AS `smart_menu`
    ON `smart_menu`.`id` IN (900120, 5590, 5580, 5262, 5540)
   AND `smart_menu`.`deleted` = b'0'
  WHERE JSON_CONTAINS(CAST(`tenant_package`.`menu_ids` AS JSON), CAST(CONCAT('', `smart_menu`.`id`) AS JSON), '$')
    AND NOT EXISTS (
      SELECT 1
      FROM `system_role_menu` AS `existing`
      WHERE `existing`.`role_id` = `target_role`.`role_id`
        AND `existing`.`menu_id` = `smart_menu`.`id`
        AND `existing`.`tenant_id` = `target_role`.`tenant_id`
        AND `existing`.`deleted` = b'0'
    );

  DROP TEMPORARY TABLE IF EXISTS `tmp_mes_scheduler_role_targets`;
END//
DELIMITER ;

CALL ensure_mes_scheduler_role_smart_scheduling_tab();

DROP PROCEDURE IF EXISTS ensure_mes_scheduler_role_smart_scheduling_tab;
