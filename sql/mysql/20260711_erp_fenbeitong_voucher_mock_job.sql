-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=20260711_erp_fenbeitong_voucher_config,20260711_erp_fenbeitong_voucher_process; type=seed; riskLevel=medium
-- Fenbeitong fixed-JSON mock voucher job seed.
-- The job is intentionally created as paused. Enable it only after voucher mapping,
-- mock JSON, and the Kingdee external-write switch are explicitly confirmed.

INSERT INTO `infra_job` (
    `id`, `name`, `status`, `handler_name`, `handler_param`,
    `cron_expression`, `retry_count`, `retry_interval`, `monitor_timeout`,
    `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT 991210, '分贝通固定JSON凭证保存Job', 2, 'fenbeitongVoucherMockSaveJob', '',
       '0 0/30 * * * ?', 0, 0, 0,
       '', NOW(), '', NOW(), b'0'
WHERE NOT EXISTS (
    SELECT 1 FROM `infra_job`
    WHERE `id` = 991210 OR `handler_name` = 'fenbeitongVoucherMockSaveJob'
);
