INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT 6800, 'DCC审批通过通知', 'dcc_controlled_file_approved', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 已审批通过并生成受控版。',
       JSON_ARRAY('title', 'version'), 0, 'DCC finalization seed', '1', NOW(), '1', NOW(), b'0', 1
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_controlled_file_approved');

INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT 6801, 'DCC审批驳回通知', 'dcc_controlled_file_rejected', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 已被驳回，原因：{reason}。',
       JSON_ARRAY('title', 'version', 'reason'), 0, 'DCC finalization seed', '1', NOW(), '1', NOW(), b'0', 1
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_controlled_file_rejected');

INSERT INTO `system_notify_template`
(`id`, `name`, `code`, `type`, `nickname`, `content`, `params`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT 6802, 'DCC盖章失败通知', 'dcc_controlled_file_stamp_failed', 2, 'DCC系统',
       '受控文件《{title}》版本 {version} 盖章失败，原因：{reason}。',
       JSON_ARRAY('title', 'version', 'reason'), 0, 'DCC finalization seed', '1', NOW(), '1', NOW(), b'0', 1
WHERE NOT EXISTS (SELECT 1 FROM `system_notify_template` WHERE `code` = 'dcc_controlled_file_stamp_failed');
