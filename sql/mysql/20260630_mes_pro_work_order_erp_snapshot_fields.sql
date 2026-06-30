-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=; type=schema; riskLevel=low
-- 生产工单补齐 ERP 截图字段；仅新增 ERP 快照字段，不删除本地扩展字段。

ALTER TABLE `mes_pro_work_order`
  ADD COLUMN `workshop_name` varchar(128) DEFAULT NULL COMMENT 'ERP生产车间' AFTER `batch_code`,
  ADD COLUMN `bom_version` varchar(128) DEFAULT NULL COMMENT 'ERP BOM版本' AFTER `workshop_name`,
  ADD COLUMN `pick_mode` varchar(64) DEFAULT NULL COMMENT 'ERP冲领料' AFTER `bom_version`,
  ADD COLUMN `auxiliary_code` varchar(128) DEFAULT NULL COMMENT 'ERP备注1助记码' AFTER `pick_mode`,
  ADD COLUMN `business_status` varchar(64) DEFAULT NULL COMMENT 'ERP业务状态' AFTER `auxiliary_code`,
  ADD COLUMN `drawing_number` varchar(128) DEFAULT NULL COMMENT 'ERP图号' AFTER `business_status`,
  ADD COLUMN `schedule_status` varchar(64) DEFAULT NULL COMMENT 'ERP排产状态' AFTER `drawing_number`,
  ADD COLUMN `planned_start_time` datetime DEFAULT NULL COMMENT 'ERP计划开工时间' AFTER `schedule_status`,
  ADD COLUMN `planned_end_time` datetime DEFAULT NULL COMMENT 'ERP计划完工时间' AFTER `planned_start_time`;
