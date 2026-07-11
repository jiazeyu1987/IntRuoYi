-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=; type=schema; riskLevel=medium
CREATE TABLE IF NOT EXISTS `erp_fenbeitong_voucher_process` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `source_system` varchar(32) NOT NULL COMMENT 'Source system',
    `source_type` varchar(32) NOT NULL COMMENT 'Source document type',
    `source_id` varchar(128) NOT NULL COMMENT 'Source document ID',
    `source_code` varchar(128) NOT NULL COMMENT 'Source business code',
    `idempotency_key` varchar(191) NOT NULL COMMENT 'Stable idempotency key',
    `content_hash` varchar(64) NOT NULL COMMENT 'Normalized voucher SHA-256',
    `process_status` tinyint NOT NULL COMMENT '10 processing, 20 saved, 30 failed, 40 result unknown',
    `process_stage` varchar(32) NOT NULL COMMENT 'Current processing stage',
    `marker` varchar(96) DEFAULT NULL COMMENT 'ERP trace marker',
    `erp_fid` varchar(64) DEFAULT NULL COMMENT 'Kingdee voucher FID',
    `erp_number` varchar(64) DEFAULT NULL COMMENT 'Kingdee voucher number',
    `erp_document_status` varchar(8) DEFAULT NULL COMMENT 'Kingdee document status',
    `error_code` int DEFAULT NULL COMMENT 'Last error code',
    `error_message` varchar(512) DEFAULT NULL COMMENT 'Redacted last error',
    `voucher_payload` longtext NOT NULL COMMENT 'Generated voucher payload snapshot',
    `creator` varchar(64) DEFAULT '' COMMENT 'Creator',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
    `updater` varchar(64) DEFAULT '' COMMENT 'Updater',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT 'Logical delete',
    `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT 'Tenant ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_erp_fbt_voucher_process_idem`
        (`tenant_id`, `idempotency_key`, `deleted`),
    KEY `idx_erp_fbt_voucher_process_source`
        (`tenant_id`, `source_system`, `source_type`, `source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Fenbeitong voucher processing and idempotency record';
