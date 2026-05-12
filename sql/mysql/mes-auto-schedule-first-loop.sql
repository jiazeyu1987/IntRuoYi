ALTER TABLE `mes_md_workstation`
    ADD COLUMN `production_line_id` bigint NULL COMMENT '产线编号' AFTER `process_id`;

CREATE TABLE IF NOT EXISTS `mes_md_production_line` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
    `code` varchar(64) DEFAULT NULL COMMENT '产线编码',
    `name` varchar(255) DEFAULT NULL COMMENT '产线名称',
    `workshop_id` bigint DEFAULT NULL COMMENT '所属车间编号',
    `calendar_plan_id` bigint DEFAULT NULL COMMENT '排班计划编号',
    `status` tinyint DEFAULT NULL COMMENT '状态',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    `creator` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_mes_md_production_line_code` (`code`),
    UNIQUE KEY `uk_mes_md_production_line_name` (`name`),
    KEY `idx_mes_md_production_line_workshop_id` (`workshop_id`)
) COMMENT='MES 产线';

CREATE TABLE IF NOT EXISTS `mes_pro_capacity_plan` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
    `line_id` bigint NOT NULL COMMENT '产线编号',
    `calendar_date` datetime NOT NULL COMMENT '日历日期',
    `shift_id` bigint NOT NULL COMMENT '班次编号',
    `capacity_minutes` int NOT NULL COMMENT '班次产能分钟数',
    `enabled` bit(1) NOT NULL DEFAULT b'1' COMMENT '是否启用',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    `creator` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_mes_pro_capacity_plan_scope` (`line_id`, `calendar_date`, `shift_id`),
    KEY `idx_mes_pro_capacity_plan_date` (`calendar_date`)
) COMMENT='MES 计划产能';

CREATE TABLE IF NOT EXISTS `mes_pro_capacity_actual` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
    `line_id` bigint NOT NULL COMMENT '产线编号',
    `calendar_date` datetime NOT NULL COMMENT '日历日期',
    `shift_id` bigint NOT NULL COMMENT '班次编号',
    `capacity_minutes` int NOT NULL COMMENT '班次产能分钟数',
    `enabled` bit(1) NOT NULL DEFAULT b'1' COMMENT '是否启用',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    `creator` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_mes_pro_capacity_actual_scope` (`line_id`, `calendar_date`, `shift_id`),
    KEY `idx_mes_pro_capacity_actual_date` (`calendar_date`)
) COMMENT='MES 实际产能';

CREATE TABLE IF NOT EXISTS `mes_pro_task_schedule_ext` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
    `task_id` bigint NOT NULL COMMENT '生产任务编号',
    `schedule_source` varchar(32) NOT NULL COMMENT '排产来源',
    `locked` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否锁定',
    `locked_reason` varchar(255) DEFAULT NULL COMMENT '锁定原因',
    `generated_request_id` varchar(128) DEFAULT NULL COMMENT '生成请求号',
    `risk_status` varchar(32) DEFAULT NULL COMMENT '风险状态',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    `creator` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_mes_pro_task_schedule_ext_task_id` (`task_id`)
) COMMENT='MES 任务排产扩展';

INSERT INTO `mes_pro_task_schedule_ext`
(`task_id`, `schedule_source`, `locked`, `risk_status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT `id`, 'MANUAL', b'0', 'NONE', 'system', NOW(), 'system', NOW(), b'0', IFNULL(`tenant_id`, 0)
FROM `mes_pro_task` t
WHERE NOT EXISTS (
    SELECT 1
    FROM `mes_pro_task_schedule_ext` ext
    WHERE ext.`task_id` = t.`id`
);

CREATE TABLE IF NOT EXISTS `mes_pro_task_dependency` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
    `source_task_id` bigint NOT NULL COMMENT '源任务编号',
    `target_task_id` bigint NOT NULL COMMENT '目标任务编号',
    `source_process_id` bigint DEFAULT NULL COMMENT '源工序编号',
    `target_process_id` bigint DEFAULT NULL COMMENT '目标工序编号',
    `dependency_type` varchar(32) DEFAULT NULL COMMENT '依赖类型',
    `enabled` bit(1) NOT NULL DEFAULT b'1' COMMENT '是否启用',
    `creator` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`),
    KEY `idx_mes_pro_task_dependency_source_task_id` (`source_task_id`),
    KEY `idx_mes_pro_task_dependency_target_task_id` (`target_task_id`)
) COMMENT='MES 任务依赖';

CREATE TABLE IF NOT EXISTS `mes_pro_schedule_issue` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
    `issue_type` varchar(64) NOT NULL COMMENT '问题类型',
    `severity` varchar(32) NOT NULL COMMENT '严重级别',
    `work_order_id` bigint DEFAULT NULL COMMENT '工单编号',
    `task_id` bigint DEFAULT NULL COMMENT '任务编号',
    `process_id` bigint DEFAULT NULL COMMENT '工序编号',
    `workstation_id` bigint DEFAULT NULL COMMENT '工作站编号',
    `material_id` bigint DEFAULT NULL COMMENT '物料编号',
    `calendar_date` datetime DEFAULT NULL COMMENT '日历日期',
    `shift_id` bigint DEFAULT NULL COMMENT '班次编号',
    `required_qty` decimal(14, 2) DEFAULT NULL COMMENT '需求数量',
    `available_qty` decimal(14, 2) DEFAULT NULL COMMENT '可用数量',
    `shortage_qty` decimal(14, 2) DEFAULT NULL COMMENT '缺口数量',
    `message` varchar(500) DEFAULT NULL COMMENT '问题说明',
    `resolved` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否已解决',
    `creator` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updater` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
    PRIMARY KEY (`id`),
    KEY `idx_mes_pro_schedule_issue_work_order_id` (`work_order_id`),
    KEY `idx_mes_pro_schedule_issue_task_id` (`task_id`),
    KEY `idx_mes_pro_schedule_issue_severity` (`severity`)
) COMMENT='MES 当前排产问题';
