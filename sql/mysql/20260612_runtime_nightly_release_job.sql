INSERT INTO `infra_job` (
  `id`, `name`, `status`, `handler_name`, `handler_param`, `cron_expression`,
  `retry_count`, `retry_interval`, `monitor_timeout`,
  `creator`, `create_time`, `updater`, `update_time`, `deleted`
)
SELECT
  (SELECT COALESCE(MAX(`id`), 0) + 1 FROM (SELECT `id` FROM `infra_job`) AS current_jobs),
  '运行控制台夜间定时 Release 发布',
  1, 'runtimeNightlyReleaseJob', '', '0 0 2 * * ?',
  0, 0, 0,
  '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (
  SELECT 1 FROM `infra_job`
  WHERE `handler_name` = 'runtimeNightlyReleaseJob'
);
