-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=20260619_srm_d7_2_supplier_access_risk; type=schema; riskLevel=medium
-- SRM Phase 1 supplier portal profile: portal contact fields and qualification expiry date.

SET NAMES utf8mb4;

ALTER TABLE `srm_supplier_access`
  ADD COLUMN IF NOT EXISTS `portal_contact_name` varchar(64) DEFAULT NULL COMMENT '门户联系人' AFTER `access_remark`,
  ADD COLUMN IF NOT EXISTS `portal_contact_phone` varchar(32) DEFAULT NULL COMMENT '门户联系电话' AFTER `portal_contact_name`,
  ADD COLUMN IF NOT EXISTS `qualification_expire_date` date DEFAULT NULL COMMENT '资质到期日' AFTER `portal_contact_phone`,
  ADD COLUMN IF NOT EXISTS `sample_test_status` varchar(32) DEFAULT NULL COMMENT '样品测试状态' AFTER `qualification_expire_date`,
  ADD COLUMN IF NOT EXISTS `sample_audit_by` bigint DEFAULT NULL COMMENT '样品测试审核人编号' AFTER `sample_test_status`,
  ADD COLUMN IF NOT EXISTS `sample_audit_name` varchar(64) DEFAULT NULL COMMENT '样品测试审核人名称' AFTER `sample_audit_by`,
  ADD COLUMN IF NOT EXISTS `sample_audit_time` datetime DEFAULT NULL COMMENT '样品测试审核时间' AFTER `sample_audit_name`,
  ADD COLUMN IF NOT EXISTS `sample_audit_remark` varchar(500) DEFAULT NULL COMMENT '样品测试审核意见' AFTER `sample_audit_time`,
  ADD COLUMN IF NOT EXISTS `trial_order_status` varchar(32) DEFAULT NULL COMMENT '小批试用状态' AFTER `sample_audit_remark`,
  ADD COLUMN IF NOT EXISTS `trial_audit_by` bigint DEFAULT NULL COMMENT '小批试用审核人编号' AFTER `trial_order_status`,
  ADD COLUMN IF NOT EXISTS `trial_audit_name` varchar(64) DEFAULT NULL COMMENT '小批试用审核人名称' AFTER `trial_audit_by`,
  ADD COLUMN IF NOT EXISTS `trial_audit_time` datetime DEFAULT NULL COMMENT '小批试用审核时间' AFTER `trial_audit_name`,
  ADD COLUMN IF NOT EXISTS `trial_audit_remark` varchar(500) DEFAULT NULL COMMENT '小批试用审核意见' AFTER `trial_audit_time`;
