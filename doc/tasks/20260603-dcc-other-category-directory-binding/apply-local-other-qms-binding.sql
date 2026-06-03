SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

DROP PROCEDURE IF EXISTS repair_dcc_other_qms_binding;
DELIMITER $$
CREATE PROCEDURE repair_dcc_other_qms_binding()
BEGIN
  DECLARE target_tenant_id BIGINT DEFAULT 1;
  DECLARE target_category_id BIGINT DEFAULT 906104;
  DECLARE target_directory_name VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
    DEFAULT '1. QMS documents';
  DECLARE target_directory_code VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
  DECLARE category_count INT DEFAULT 0;
  DECLARE active_directory_count INT DEFAULT 0;
  DECLARE active_target_root_count INT DEFAULT 0;
  DECLARE active_binding_count INT DEFAULT 0;
  DECLARE conflicting_binding_count INT DEFAULT 0;
  DECLARE target_directory_id BIGINT DEFAULT NULL;

  SET target_directory_code = CONCAT('NASDIR-', UPPER(SHA1(target_directory_name)));

  SELECT COUNT(*)
    INTO category_count
    FROM dcc_file_category
   WHERE id = target_category_id
     AND tenant_id = target_tenant_id
     AND name = _utf8mb4'其他' COLLATE utf8mb4_unicode_ci
     AND active = 1
     AND deleted = 0;

  IF category_count <> 1 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Missing active local DCC category: 906104 / other';
  END IF;

  SELECT COUNT(*)
    INTO active_directory_count
    FROM dcc_file_directory
   WHERE tenant_id = target_tenant_id
     AND deleted = 0;

  SELECT COUNT(*)
    INTO active_target_root_count
    FROM dcc_file_directory
   WHERE tenant_id = target_tenant_id
     AND parent_id IS NULL
     AND name = target_directory_name
     AND active = 1
     AND deleted = 0;

  IF active_target_root_count > 1 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Ambiguous active DCC root directory: 1. QMS documents';
  END IF;

  IF active_target_root_count = 0 AND active_directory_count > 0 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Cannot infer DCC target root because active directories already exist';
  END IF;

  IF active_target_root_count = 0 THEN
    INSERT INTO dcc_file_directory (
      parent_id, code, name, active, sort, remark,
      tenant_id, create_time, update_time, creator, updater, deleted
    ) VALUES (
      NULL, target_directory_code, target_directory_name, 1, 1,
      'Created to bind category 906104 for NAS transfer root',
      target_tenant_id, NOW(), NOW(), 'dcc-other-qms-binding-fix', 'dcc-other-qms-binding-fix', 0
    );
    SET target_directory_id = LAST_INSERT_ID();
  ELSE
    SELECT id
      INTO target_directory_id
      FROM dcc_file_directory
     WHERE tenant_id = target_tenant_id
       AND parent_id IS NULL
       AND name = target_directory_name
       AND active = 1
       AND deleted = 0
     LIMIT 1;
  END IF;

  SELECT COUNT(*)
    INTO active_binding_count
    FROM dcc_category_directory_binding
   WHERE category_id = target_category_id
     AND active = 1
     AND deleted = 0;

  IF active_binding_count > 1 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Ambiguous active DCC category binding: 906104';
  END IF;

  IF active_binding_count = 1 THEN
    SELECT COUNT(*)
      INTO conflicting_binding_count
      FROM dcc_category_directory_binding
     WHERE category_id = target_category_id
       AND active = 1
       AND deleted = 0
       AND directory_id <> target_directory_id;

    IF conflicting_binding_count <> 0 THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'DCC category 906104 is already bound to a different directory';
    END IF;
  ELSE
    INSERT INTO dcc_category_directory_binding (
      category_id, directory_id, active,
      tenant_id, create_time, update_time, creator, updater, deleted
    ) VALUES (
      target_category_id, target_directory_id, 1,
      target_tenant_id, NOW(), NOW(), 'dcc-other-qms-binding-fix', 'dcc-other-qms-binding-fix', 0
    )
    ON DUPLICATE KEY UPDATE
      active = VALUES(active),
      tenant_id = VALUES(tenant_id),
      deleted = 0,
      update_time = NOW(),
      updater = 'dcc-other-qms-binding-fix';
  END IF;

  SELECT COUNT(*)
    INTO active_binding_count
    FROM dcc_category_directory_binding
   WHERE category_id = target_category_id
     AND directory_id = target_directory_id
     AND active = 1
     AND deleted = 0;

  IF active_binding_count <> 1 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Failed to verify DCC category 906104 binding';
  END IF;

  SELECT target_category_id AS category_id,
         target_directory_id AS directory_id,
         target_directory_name AS directory_name;
END$$
DELIMITER ;

CALL repair_dcc_other_qms_binding();

DROP PROCEDURE IF EXISTS repair_dcc_other_qms_binding;
