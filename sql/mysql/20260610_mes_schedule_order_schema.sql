-- MES 排产工单池 M1 schema。
-- 排产工单承接排产员决策；生产工单继续作为 ERP 同步镜像。

CREATE TABLE IF NOT EXISTS mes_pro_schedule_order (
  id bigint NOT NULL AUTO_INCREMENT COMMENT '排产工单ID',
  code varchar(64) NOT NULL COMMENT '排产工单编码',
  source_work_order_id bigint NOT NULL COMMENT '来源生产工单ID',
  source_work_order_code varchar(64) NOT NULL COMMENT '来源生产工单编码快照',
  source_order_code varchar(64) DEFAULT NULL COMMENT 'ERP来源单据编码快照',
  product_id bigint NOT NULL COMMENT '产品ID快照',
  product_code varchar(64) DEFAULT NULL COMMENT '产品编码快照',
  product_name varchar(255) DEFAULT NULL COMMENT '产品名称快照',
  product_specification varchar(512) DEFAULT NULL COMMENT '产品规格型号快照',
  route_id bigint NOT NULL COMMENT '工艺路线ID快照',
  route_code varchar(64) DEFAULT NULL COMMENT '工艺路线编码快照',
  route_name varchar(255) DEFAULT NULL COMMENT '工艺路线名称快照',
  planned_quantity decimal(24,6) NOT NULL COMMENT '排产数量，必须等于生产工单数量',
  promised_delivery_date datetime NOT NULL COMMENT '承诺交期',
  priority tinyint NOT NULL DEFAULT 5 COMMENT '优先级，数值越小越优先',
  status tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待排产 1已排产 2进行中 3已完成 9已取消',
  risk_status tinyint NOT NULL DEFAULT 0 COMMENT '风险状态：0正常 1有风险 2已延迟',
  diff_status tinyint NOT NULL DEFAULT 0 COMMENT 'ERP差异状态：0无差异 1待处理 2已确认',
  active_flag tinyint NOT NULL DEFAULT 1 COMMENT '有效标记：1有效 0取消/历史',
  scheduled_quantity decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '已排产数量',
  reported_quantity decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '已归属报工数量',
  remark varchar(512) DEFAULT NULL COMMENT '备注',
  creator varchar(64) DEFAULT '' COMMENT '创建者',
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater varchar(64) DEFAULT '' COMMENT '更新者',
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  tenant_id bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (id),
  UNIQUE KEY uk_mes_schedule_order_code (tenant_id, code, deleted),
  UNIQUE KEY uk_mes_schedule_order_work_order_active (tenant_id, source_work_order_id, active_flag, deleted),
  KEY idx_mes_schedule_order_work_order_code (tenant_id, source_work_order_code),
  KEY idx_mes_schedule_order_promised_delivery (tenant_id, promised_delivery_date),
  KEY idx_mes_schedule_order_status (tenant_id, status, risk_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='MES 排产工单';

CREATE TABLE IF NOT EXISTS mes_pro_schedule_order_process (
  id bigint NOT NULL AUTO_INCREMENT COMMENT '排产工单工序ID',
  schedule_order_id bigint NOT NULL COMMENT '排产工单ID',
  source_work_order_id bigint NOT NULL COMMENT '来源生产工单ID',
  route_id bigint NOT NULL COMMENT '工艺路线ID快照',
  route_process_id bigint NOT NULL COMMENT '路线工序ID快照',
  process_id bigint NOT NULL COMMENT '工序ID快照',
  process_code varchar(64) DEFAULT NULL COMMENT '工序编码快照',
  process_name varchar(255) DEFAULT NULL COMMENT '工序名称快照',
  workstation_id bigint DEFAULT NULL COMMENT '工作站ID快照',
  workstation_code varchar(64) DEFAULT NULL COMMENT '工作站编码快照',
  workstation_name varchar(255) DEFAULT NULL COMMENT '工作站名称快照',
  sort int DEFAULT NULL COMMENT '工序顺序',
  previous_next_relation varchar(64) DEFAULT NULL COMMENT '与下一道工序关系快照',
  scheduling_enabled bit(1) NOT NULL DEFAULT b'1' COMMENT '是否参与排产',
  planned_quantity decimal(24,6) NOT NULL COMMENT '计划数量',
  reported_quantity decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '已归属报工数量',
  status tinyint NOT NULL DEFAULT 0 COMMENT '工序状态：0待排产 1已排产 2进行中 3已完成',
  capacity_source varchar(32) NOT NULL DEFAULT 'UNCONFIGURED' COMMENT '产能来源：MACHINE/WORKER/UNCONFIGURED',
  standard_hourly_capacity decimal(24,6) DEFAULT NULL COMMENT '标准小时产能快照',
  standard_shift_capacity decimal(24,6) DEFAULT NULL COMMENT '标准班次产能快照',
  shift_hours decimal(10,2) DEFAULT NULL COMMENT '班次小时快照',
  resource_quantity decimal(24,6) DEFAULT NULL COMMENT '资源数量快照',
  capacity_snapshot json DEFAULT NULL COMMENT '产能快照JSON',
  creator varchar(64) DEFAULT '' COMMENT '创建者',
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater varchar(64) DEFAULT '' COMMENT '更新者',
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  tenant_id bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (id),
  UNIQUE KEY uk_mes_schedule_order_process_route_process (tenant_id, schedule_order_id, route_process_id, deleted),
  KEY idx_mes_schedule_order_process_order (tenant_id, schedule_order_id, sort),
  KEY idx_mes_schedule_order_process_process (tenant_id, process_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='MES 排产工单工序';

CREATE TABLE IF NOT EXISTS mes_pro_schedule_order_diff (
  id bigint NOT NULL AUTO_INCREMENT COMMENT '排产工单差异ID',
  schedule_order_id bigint NOT NULL COMMENT '排产工单ID',
  source_work_order_id bigint NOT NULL COMMENT '来源生产工单ID',
  field_name varchar(64) NOT NULL COMMENT '差异字段',
  old_value varchar(1024) DEFAULT NULL COMMENT '排产工单快照值',
  new_value varchar(1024) DEFAULT NULL COMMENT '生产工单最新值',
  status tinyint NOT NULL DEFAULT 0 COMMENT '状态：0待处理 1已确认 2已忽略',
  remark varchar(512) DEFAULT NULL COMMENT '备注',
  creator varchar(64) DEFAULT '' COMMENT '创建者',
  create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater varchar(64) DEFAULT '' COMMENT '更新者',
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  tenant_id bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (id),
  KEY idx_mes_schedule_order_diff_order (tenant_id, schedule_order_id, status),
  KEY idx_mes_schedule_order_diff_work_order (tenant_id, source_work_order_id, field_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='MES 排产工单差异';

-- 旧版本机排产工单工序表升级：补正式快照字段，保留 enabled / remaining_quantity 等旧字段。
SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'source_work_order_id'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN source_work_order_id bigint NULL COMMENT ''来源生产工单ID''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'route_id'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN route_id bigint NULL COMMENT ''工艺路线ID快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'process_code'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN process_code varchar(64) NULL COMMENT ''工序编码快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'process_name'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN process_name varchar(255) NULL COMMENT ''工序名称快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'workstation_id'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN workstation_id bigint NULL COMMENT ''工作站ID快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'workstation_code'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN workstation_code varchar(64) NULL COMMENT ''工作站编码快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'workstation_name'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN workstation_name varchar(255) NULL COMMENT ''工作站名称快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'previous_next_relation'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN previous_next_relation varchar(64) NULL COMMENT ''与下一道工序关系快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'scheduling_enabled'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN scheduling_enabled bit(1) NOT NULL DEFAULT b''1'' COMMENT ''是否参与排产''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'status'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN status tinyint NOT NULL DEFAULT 0 COMMENT ''工序状态''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'standard_hourly_capacity'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN standard_hourly_capacity decimal(24,6) NULL COMMENT ''标准小时产能快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'standard_shift_capacity'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN standard_shift_capacity decimal(24,6) NULL COMMENT ''标准班次产能快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'shift_hours'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN shift_hours decimal(10,2) NULL COMMENT ''班次小时快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'resource_quantity'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN resource_quantity decimal(24,6) NULL COMMENT ''资源数量快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_process_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order_process' AND column_name = 'capacity_snapshot'
  ),
  'ALTER TABLE mes_pro_schedule_order_process ADD COLUMN capacity_snapshot json NULL COMMENT ''产能快照JSON''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_process_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE mes_pro_schedule_order_process sop
JOIN mes_pro_schedule_order so ON so.id = sop.schedule_order_id AND so.deleted = b'0'
LEFT JOIN mes_pro_process process ON process.id = sop.process_id AND process.deleted = b'0'
LEFT JOIN mes_md_workstation ws ON ws.process_id = sop.process_id AND ws.deleted = b'0'
SET sop.source_work_order_id = COALESCE(sop.source_work_order_id, so.source_work_order_id, so.work_order_id),
    sop.route_id = COALESCE(sop.route_id, so.route_id),
    sop.process_code = COALESCE(sop.process_code, process.code),
    sop.process_name = COALESCE(sop.process_name, process.name),
    sop.workstation_id = COALESCE(sop.workstation_id, ws.id),
    sop.workstation_code = COALESCE(sop.workstation_code, ws.code),
    sop.workstation_name = COALESCE(sop.workstation_name, ws.name),
    sop.scheduling_enabled = COALESCE(sop.scheduling_enabled, sop.enabled),
    sop.status = COALESCE(sop.status, 0)
WHERE sop.source_work_order_id IS NULL
   OR sop.route_id IS NULL
   OR sop.process_code IS NULL
   OR sop.scheduling_enabled IS NULL;

-- 旧版本机 M1 草稿表升级：旧字段为 work_order_id / promise_date / quantity / priority_no。
-- 不删除旧字段，只补正式字段并回填，避免破坏已有测试租户样本。
SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'source_work_order_id'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN source_work_order_id bigint NULL COMMENT ''来源生产工单ID'' AFTER code',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'source_work_order_code'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN source_work_order_code varchar(64) NULL COMMENT ''来源生产工单编码快照'' AFTER source_work_order_id',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'source_order_code'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN source_order_code varchar(64) NULL COMMENT ''ERP来源单据编码快照'' AFTER source_work_order_code',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'planned_quantity'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN planned_quantity decimal(24,6) NULL COMMENT ''排产数量''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'promised_delivery_date'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN promised_delivery_date datetime NULL COMMENT ''承诺交期''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'priority'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN priority tinyint NOT NULL DEFAULT 5 COMMENT ''优先级''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'active_flag'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN active_flag tinyint NOT NULL DEFAULT 1 COMMENT ''有效标记''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'scheduled_quantity'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN scheduled_quantity decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT ''已排产数量''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'reported_quantity'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN reported_quantity decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT ''已归属报工数量''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'product_code'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN product_code varchar(64) NULL COMMENT ''产品编码快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'product_name'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN product_name varchar(255) NULL COMMENT ''产品名称快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'product_specification'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN product_specification varchar(512) NULL COMMENT ''产品规格型号快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'route_code'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN route_code varchar(64) NULL COMMENT ''工艺路线编码快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'route_name'
  ),
  'ALTER TABLE mes_pro_schedule_order ADD COLUMN route_name varchar(255) NULL COMMENT ''工艺路线名称快照''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE mes_pro_schedule_order so
LEFT JOIN mes_pro_work_order wo ON wo.id = so.work_order_id AND wo.deleted = b'0'
LEFT JOIN mes_md_item item ON item.id = so.product_id AND item.deleted = b'0'
LEFT JOIN mes_pro_route route ON route.id = so.route_id AND route.deleted = b'0'
SET so.source_work_order_id = COALESCE(so.source_work_order_id, so.work_order_id),
    so.source_work_order_code = COALESCE(so.source_work_order_code, wo.code, so.erp_work_order_code),
    so.source_order_code = COALESCE(so.source_order_code, wo.order_source_code),
    so.product_code = COALESCE(so.product_code, item.code),
    so.product_name = COALESCE(so.product_name, item.name),
    so.product_specification = COALESCE(so.product_specification, item.specification),
    so.route_code = COALESCE(so.route_code, route.code, so.route_version),
    so.route_name = COALESCE(so.route_name, route.name),
    so.planned_quantity = COALESCE(so.planned_quantity, so.quantity),
    so.promised_delivery_date = COALESCE(so.promised_delivery_date, CAST(so.promise_date AS DATETIME)),
    so.priority = COALESCE(so.priority, so.priority_no, 5),
    so.active_flag = IF(so.status = 9 OR so.deleted = b'1', 0, 1)
WHERE so.source_work_order_id IS NULL
   OR so.source_work_order_code IS NULL
   OR so.planned_quantity IS NULL
   OR so.promised_delivery_date IS NULL;

SET @mes_schedule_order_sql := IF(
  EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'work_order_id'
  ),
  'ALTER TABLE mes_pro_schedule_order MODIFY work_order_id bigint NULL COMMENT ''旧版来源生产工单ID''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'quantity'
  ),
  'ALTER TABLE mes_pro_schedule_order MODIFY quantity decimal(18,6) NULL COMMENT ''旧版排产数量''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @mes_schedule_order_sql := IF(
  EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'mes_pro_schedule_order' AND column_name = 'promise_date'
  ),
  'ALTER TABLE mes_pro_schedule_order MODIFY promise_date date NULL COMMENT ''旧版承诺交期''',
  'SELECT 1'
);
PREPARE stmt FROM @mes_schedule_order_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 菜单权限种子：放在 MES 生产相关菜单下。前端完整导航路径为 /mes/pro/schedule-order。
-- 若目标环境父菜单 ID 不同，可先只执行权限行后在菜单管理中调整展示位置。
SET @mes_schedule_order_parent_id := (
  SELECT id FROM system_menu
  WHERE deleted = b'0'
    AND name IN ('生产管理', '生产任务', 'MES系统', 'MES 系统')
  ORDER BY FIELD(name, '生产管理', '生产任务', 'MES系统', 'MES 系统'), id
  LIMIT 1
);

INSERT INTO system_menu (
  name, permission, type, sort, parent_id, path, icon, component, component_name,
  status, visible, keep_alive, always_show, creator, create_time, updater, update_time, deleted
)
SELECT CONVERT(UNHEX('E68E92E4BAA7E5B7A5E58D95E6B1A0') USING utf8mb4), 'mes:pro-schedule-order:query', 2, 62, COALESCE(@mes_schedule_order_parent_id, 0),
       'schedule-order', 'ep:calendar', 'mes/pro/schedule-order/index', 'MesProScheduleOrder',
       0, b'1', b'1', b'1', 'system', NOW(), 'system', NOW(), b'0'
WHERE NOT EXISTS (
  SELECT 1 FROM system_menu WHERE deleted = b'0' AND permission = 'mes:pro-schedule-order:query'
);

UPDATE system_menu
SET name = CONVERT(UNHEX('E68E92E4BAA7E5B7A5E58D95E6B1A0') USING utf8mb4),
    type = 2,
    path = 'schedule-order',
    icon = 'ep:calendar',
    component = 'mes/pro/schedule-order/index',
    component_name = 'MesProScheduleOrder',
    update_time = NOW()
WHERE deleted = b'0'
  AND permission = 'mes:pro-schedule-order:query';

SET @mes_schedule_order_menu_id := (
  SELECT id FROM system_menu
  WHERE deleted = b'0'
    AND permission = 'mes:pro-schedule-order:query'
  ORDER BY id DESC
  LIMIT 1
);

INSERT INTO system_menu (
  name, permission, type, sort, parent_id, path, icon, component, component_name,
  status, visible, keep_alive, always_show, creator, create_time, updater, update_time, deleted
)
SELECT CONVERT(UNHEX('E68E92E4BAA7E5B7A5E58D95E5889BE5BBBA') USING utf8mb4), 'mes:pro-schedule-order:create', 3, 1, @mes_schedule_order_menu_id,
       '', '', '', '',
       0, b'1', b'1', b'1', 'system', NOW(), 'system', NOW(), b'0'
WHERE @mes_schedule_order_menu_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM system_menu WHERE deleted = b'0' AND permission = 'mes:pro-schedule-order:create'
  );
