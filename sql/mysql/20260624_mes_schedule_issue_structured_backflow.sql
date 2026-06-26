-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=mes-auto-schedule-first-loop.sql; type=schema; riskLevel=medium
-- MES 智能排产：生产异常结构化回流字段。

ALTER TABLE `mes_pro_schedule_issue`
    ADD COLUMN `status` varchar(32) NOT NULL DEFAULT 'OPEN' COMMENT 'issue status' AFTER `resolved`,
    ADD COLUMN `source_type` varchar(64) DEFAULT NULL COMMENT 'source document type' AFTER `status`,
    ADD COLUMN `source_id` bigint DEFAULT NULL COMMENT 'source document id' AFTER `source_type`,
    ADD COLUMN `resolution_reason` varchar(500) DEFAULT NULL COMMENT 'resolution reason' AFTER `source_id`,
    ADD COLUMN `resolved_by` bigint DEFAULT NULL COMMENT 'resolved user id' AFTER `resolution_reason`,
    ADD COLUMN `resolved_at` datetime DEFAULT NULL COMMENT 'resolved time' AFTER `resolved_by`;

UPDATE `mes_pro_schedule_issue`
SET `status` = CASE WHEN `resolved` = b'1' THEN 'RESOLVED' ELSE 'OPEN' END
WHERE `status` IS NULL OR `status` = '';

ALTER TABLE `mes_pro_schedule_issue`
    ADD KEY `idx_mes_pro_schedule_issue_status` (`status`),
    ADD KEY `idx_mes_pro_schedule_issue_source` (`source_type`, `source_id`);
