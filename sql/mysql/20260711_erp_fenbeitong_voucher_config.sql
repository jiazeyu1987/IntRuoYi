-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=; type=schema; riskLevel=low
CREATE TABLE IF NOT EXISTS `erp_fenbeitong_voucher_config` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `config_key` varchar(191) NOT NULL COMMENT 'Stable configuration key',
    `config_json` longtext NOT NULL COMMENT 'Voucher mapping configuration JSON',
    `creator` varchar(64) DEFAULT '' COMMENT 'Creator',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
    `updater` varchar(64) DEFAULT '' COMMENT 'Updater',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT 'Logical delete',
    `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT 'Tenant ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_erp_fbt_voucher_config_key`
        (`tenant_id`, `config_key`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Fenbeitong to Kingdee voucher mapping configuration';
