-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=20260614_mes_edhr_work_task_candidate_pool; type=permission; riskLevel=low
-- scope: grant only query/update abilities required to open and complete batch-record execution work.

SET NAMES utf8mb4;
START TRANSACTION;

SET @CANDIDATE_SOURCE_TYPE_USER = 'USER';
SET @CANDIDATE_SOURCE_TYPE_ROLE_GROUP = 'ROLE_GROUP';
SET @EDHR_FILLER_ROLE_CODE = 'edhr_filler_minimal';
SET @EDHR_FILLER_ROLE_NAME = 'eDHR填写人最小权限';

DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_required_permission;
CREATE TEMPORARY TABLE tmp_edhr_filler_required_permission (
    permission varchar(128) NOT NULL PRIMARY KEY
) ENGINE = MEMORY;

INSERT INTO tmp_edhr_filler_required_permission(permission) VALUES
    ('mes:pro-edhr-batch-execution:query'),
    ('mes:pro-edhr-batch-execution:update'),
    ('mes:pro-batch-record-execution:query'),
    ('mes:pro-batch-record-execution:update');

DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_permission_menu;
CREATE TEMPORARY TABLE tmp_edhr_filler_permission_menu AS
SELECT p.permission, m.id AS menu_id
  FROM tmp_edhr_filler_required_permission p
  LEFT JOIN system_menu m
    ON m.permission = p.permission
   AND m.deleted = b'0';

DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_user_rule;
CREATE TEMPORARY TABLE tmp_edhr_filler_user_rule AS
SELECT DISTINCT r.tenant_id,
       COALESCE(r.candidate_source_id, r.assignee_user_id) AS user_id
  FROM mes_pro_edhr_work_task_assignment_rule r
 WHERE r.deleted = b'0'
   AND r.enabled = b'1'
   AND r.task_type IN ('FILL', 'REWORK')
   AND r.candidate_source_type = @CANDIDATE_SOURCE_TYPE_USER
   AND COALESCE(r.candidate_source_id, r.assignee_user_id) IS NOT NULL;

DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_role_group_rule;
CREATE TEMPORARY TABLE tmp_edhr_filler_role_group_rule AS
SELECT DISTINCT r.tenant_id,
       r.candidate_source_id AS role_id
  FROM mes_pro_edhr_work_task_assignment_rule r
 WHERE r.deleted = b'0'
   AND r.enabled = b'1'
   AND r.task_type IN ('FILL', 'REWORK')
   AND r.candidate_source_type = @CANDIDATE_SOURCE_TYPE_ROLE_GROUP
   AND r.candidate_source_id IS NOT NULL;

DROP PROCEDURE IF EXISTS ensure_edhr_filler_min_permissions_ready;
DELIMITER $$
CREATE PROCEDURE ensure_edhr_filler_min_permissions_ready()
BEGIN
    IF EXISTS (SELECT 1 FROM tmp_edhr_filler_permission_menu WHERE menu_id IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Missing eDHR filler permission menu';
    END IF;

    IF EXISTS (
        SELECT 1
          FROM tmp_edhr_filler_user_rule ur
          LEFT JOIN system_users u
            ON u.id = ur.user_id
           AND u.tenant_id = ur.tenant_id
           AND u.deleted = b'0'
           AND u.status = 0
         WHERE u.id IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Missing or disabled eDHR filler user';
    END IF;

    IF EXISTS (
        SELECT 1
          FROM tmp_edhr_filler_role_group_rule rg
          LEFT JOIN system_role r
            ON r.id = rg.role_id
           AND r.tenant_id = rg.tenant_id
           AND r.deleted = b'0'
           AND r.status = 0
         WHERE r.id IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Missing or disabled eDHR filler role group';
    END IF;
END$$
DELIMITER ;

CALL ensure_edhr_filler_min_permissions_ready();
DROP PROCEDURE ensure_edhr_filler_min_permissions_ready;

INSERT INTO system_role (
    name, code, sort, category_id, data_scope, data_scope_dept_ids,
    status, type, remark, creator, create_time, updater, update_time, deleted, tenant_id
)
SELECT @EDHR_FILLER_ROLE_NAME,
       @EDHR_FILLER_ROLE_CODE,
       68,
       (
           SELECT c.id
             FROM system_role_category c
            WHERE c.code = 'batch-record'
              AND c.tenant_id = s.tenant_id
              AND c.deleted = b'0'
            LIMIT 1
       ),
       1,
       '',
       0,
       2,
       '批记录填写人打开、保存、提交批记录执行的最小权限角色',
       'system',
       NOW(),
       'system',
       NOW(),
       b'0',
       s.tenant_id
  FROM (SELECT DISTINCT tenant_id FROM tmp_edhr_filler_user_rule) s
 WHERE NOT EXISTS (
       SELECT 1
         FROM system_role r
        WHERE r.code = @EDHR_FILLER_ROLE_CODE
          AND r.tenant_id = s.tenant_id
          AND r.deleted = b'0'
 );

DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_direct_role_user;
CREATE TEMPORARY TABLE tmp_edhr_filler_direct_role_user AS
SELECT DISTINCT ur.tenant_id, ur.user_id, r.id AS role_id
  FROM tmp_edhr_filler_user_rule ur
  JOIN system_role r
    ON r.code = @EDHR_FILLER_ROLE_CODE
   AND r.tenant_id = ur.tenant_id
   AND r.deleted = b'0';

UPDATE system_user_role sur
  JOIN tmp_edhr_filler_direct_role_user ru
    ON ru.tenant_id = sur.tenant_id
   AND ru.user_id = sur.user_id
   AND ru.role_id = sur.role_id
   SET sur.deleted = b'0',
       sur.updater = 'system',
       sur.update_time = NOW();

INSERT INTO system_user_role (
    user_id, role_id, creator, create_time, updater, update_time, deleted, tenant_id
)
SELECT ru.user_id,
       ru.role_id,
       'system',
       NOW(),
       'system',
       NOW(),
       b'0',
       ru.tenant_id
  FROM tmp_edhr_filler_direct_role_user ru
 WHERE NOT EXISTS (
       SELECT 1
         FROM system_user_role sur
        WHERE sur.tenant_id = ru.tenant_id
          AND sur.user_id = ru.user_id
          AND sur.role_id = ru.role_id
          AND sur.deleted = b'0'
 );

DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_target_role;
CREATE TEMPORARY TABLE tmp_edhr_filler_target_role AS
SELECT DISTINCT tenant_id, role_id
  FROM tmp_edhr_filler_direct_role_user
UNION
SELECT DISTINCT rg.tenant_id, rg.role_id
  FROM tmp_edhr_filler_role_group_rule rg;

UPDATE system_role_menu srm
  JOIN tmp_edhr_filler_target_role tr
    ON tr.tenant_id = srm.tenant_id
   AND tr.role_id = srm.role_id
  JOIN tmp_edhr_filler_permission_menu pm
    ON pm.menu_id = srm.menu_id
   SET srm.deleted = b'0',
       srm.updater = 'system',
       srm.update_time = NOW();

INSERT INTO system_role_menu (
    role_id, menu_id, creator, create_time, updater, update_time, deleted, tenant_id
)
SELECT tr.role_id,
       pm.menu_id,
       'system',
       NOW(),
       'system',
       NOW(),
       b'0',
       tr.tenant_id
  FROM tmp_edhr_filler_target_role tr
 CROSS JOIN tmp_edhr_filler_permission_menu pm
 WHERE NOT EXISTS (
       SELECT 1
         FROM system_role_menu srm
        WHERE srm.tenant_id = tr.tenant_id
          AND srm.role_id = tr.role_id
          AND srm.menu_id = pm.menu_id
          AND srm.deleted = b'0'
 );

DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_target_role;
DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_direct_role_user;
DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_role_group_rule;
DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_user_rule;
DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_permission_menu;
DROP TEMPORARY TABLE IF EXISTS tmp_edhr_filler_required_permission;

COMMIT;
