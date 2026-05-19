INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6800, 'DCC审批通过通知', 'dcc_controlled_file_approved', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 已审批通过，并已生成受控版本。',
       '["title","version"]', 0, 'DCC finalization seed', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_controlled_file_approved');

INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6801, 'DCC审批驳回通知', 'dcc_controlled_file_rejected', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 已被驳回，原因：{reason}。',
       '["title","version","reason"]', 0, 'DCC finalization seed', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_controlled_file_rejected');

INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6802, 'DCC盖章失败通知', 'dcc_controlled_file_stamp_failed', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 盖章失败，原因：{reason}。',
       '["title","version","reason"]', 0, 'DCC finalization seed', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_controlled_file_stamp_failed');

INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6803, 'DCC下发通知', 'dcc_distribution', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 已正式下发，请及时查阅。',
       '["title","version","effectiveDate"]', 0, 'DCC distribution notify seed', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_distribution');

INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6804, 'DCC培训通知', 'dcc_training', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 已发起培训，请及时完成培训确认。',
       '["title","version","effectiveDate"]', 0, 'DCC training notify seed', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_training');

INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6805, 'DCC作废通知', 'dcc_obsolete', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 已作废，原因：{reason}。',
       '["title","version","reason"]', 0, 'DCC obsolete notify seed', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_obsolete');

INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 6806, 'DCC待办通知', 'dcc_task_assigned', 2, 'DCC系统',
       '您收到一条 DCC 待办任务：{processInstanceName} - {taskName}，提交人：{startUserNickname}。请尽快处理。',
       '["processInstanceName","taskName","startUserNickname","detailUrl"]', 0, 'DCC task assigned notify seed', '1', NOW(), '1', NOW(), b'0'
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_task_assigned');
