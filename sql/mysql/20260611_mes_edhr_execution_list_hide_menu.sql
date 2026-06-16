-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=; type=menu; riskLevel=low
SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS ensure_mes_edhr_execution_list_hide_menu;

DELIMITER //
CREATE PROCEDURE ensure_mes_edhr_execution_list_hide_menu()
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM `system_menu`
    WHERE `id` = 900220
      AND `name` = 'eDHR批处理'
      AND `deleted` = b'0'
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing eDHR batch processing parent menu 900220; cannot hide eDHR execution list menu';
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM `system_menu`
    WHERE `id` = 900023
      AND `deleted` = b'0'
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing eDHR execution list menu 900023; cannot hide menu entry while preserving route';
  END IF;

  IF EXISTS (
    SELECT 1
    FROM `system_menu`
    WHERE `id` = 900023
      AND `deleted` = b'0'
      AND (
        `name` NOT IN ('eDHR执行列表', '电子批记录执行查询')
        OR `path` <> '/mes/pro/feedback/edhr-execution'
        OR `permission` <> 'mes:pro-batch-record-execution:query'
        OR `component` <> 'mes/pro/edhr/ExecutionListPage'
        OR `component_name` <> 'MesProFeedbackEdhrExecutionListPage'
      )
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Unexpected eDHR execution list menu 900023 contract; refusing to hide unrelated menu';
  END IF;

  IF (
    SELECT COUNT(*)
    FROM `system_menu`
    WHERE `id` IN (900002, 900024, 900025, 900026, 900033)
      AND `deleted` = b'0'
  ) <> 5 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing visible eDHR batch processing child menus; cannot reorder visible tabs';
  END IF;

  UPDATE `system_menu`
  SET `name` = 'eDHR执行列表',
      `permission` = 'mes:pro-batch-record-execution:query',
      `type` = 2,
      `sort` = 99,
      `parent_id` = 900220,
      `path` = '/mes/pro/feedback/edhr-execution',
      `icon` = 'ep:list',
      `component` = 'mes/pro/edhr/ExecutionListPage',
      `component_name` = 'MesProFeedbackEdhrExecutionListPage',
      `status` = 0,
      `visible` = b'0',
      `keep_alive` = b'1',
      `always_show` = b'0',
      `deleted` = b'0',
      `updater` = '1',
      `update_time` = NOW()
  WHERE `id` = 900023;

  UPDATE `system_menu`
  SET `sort` = 0,
      `parent_id` = 900220,
      `visible` = b'1',
      `updater` = '1',
      `update_time` = NOW()
  WHERE `id` = 900002;

  UPDATE `system_menu`
  SET `sort` = 1,
      `parent_id` = 900220,
      `visible` = b'1',
      `updater` = '1',
      `update_time` = NOW()
  WHERE `id` = 900024;

  UPDATE `system_menu`
  SET `sort` = 2,
      `parent_id` = 900220,
      `visible` = b'1',
      `updater` = '1',
      `update_time` = NOW()
  WHERE `id` = 900025;

  UPDATE `system_menu`
  SET `sort` = 3,
      `parent_id` = 900220,
      `visible` = b'1',
      `updater` = '1',
      `update_time` = NOW()
  WHERE `id` = 900026;

  UPDATE `system_menu`
  SET `sort` = 4,
      `parent_id` = 900220,
      `visible` = b'1',
      `updater` = '1',
      `update_time` = NOW()
  WHERE `id` = 900033;

  IF EXISTS (
    SELECT 1
    FROM `system_menu`
    WHERE `id` IN (900002, 900023, 900024, 900025, 900026, 900033)
      AND `deleted` = b'0'
      AND `permission` = ''
  ) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'eDHR batch processing menus must retain permissions after hiding execution list';
  END IF;
END//
DELIMITER ;

CALL ensure_mes_edhr_execution_list_hide_menu();

DROP PROCEDURE IF EXISTS ensure_mes_edhr_execution_list_hide_menu;
