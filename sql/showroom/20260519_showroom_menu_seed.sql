-- Showroom back-office menu seed.
-- This script only seeds system_menu rows so operators can manage showroom tabs
-- from 菜单管理. It intentionally does not grant any role bindings.

INSERT INTO `system_menu`
(`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES
    (980100, '展厅', '', 1, 80, 0, 'showroom', 'ep:monitor', NULL, NULL, 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0'),
    (980101, '展厅公司', '', 2, 1, 980100, 'company', 'ep:office-building', 'showroom-admin/index', 'ShowroomAdminCompany', 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0'),
    (980102, '产品管理', '', 2, 2, 980100, 'product', 'ep:goods', 'showroom-admin/index', 'ShowroomAdminProduct', 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0'),
    (980103, '展厅管理', '', 2, 3, 980100, 'hall', 'ep:grid', 'showroom-admin/index', 'ShowroomAdminHall', 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0'),
    (980104, '审批中心', '', 2, 4, 980100, 'approval', 'ep:checked', 'showroom-admin/index', 'ShowroomAdminApproval', 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0'),
    (980105, '版本历史', '', 2, 5, 980100, 'history', 'ep:clock', 'showroom-admin/index', 'ShowroomAdminHistory', 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0'),
    (980106, '补充指派', '', 2, 6, 980100, 'assignment', 'ep:message', 'showroom-admin/index', 'ShowroomAdminAssignment', 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0'),
    (980107, '产品讨论', '', 2, 7, 980100, 'discussion', 'ep:chat-line-round', 'showroom-admin/index', 'ShowroomAdminDiscussion', 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0'),
    (980108, '讲解工作台', '', 2, 8, 980100, 'narration-workbench', 'ep:headset', 'showroom-admin/index', 'ShowroomAdminNarration', 0, b'1', b'1', b'1', 'showroom-seed', '2026-05-19 00:00:00', 'showroom-seed', '2026-05-19 00:00:00', b'0')
ON DUPLICATE KEY UPDATE
    `name` = VALUES(`name`),
    `permission` = VALUES(`permission`),
    `type` = VALUES(`type`),
    `sort` = VALUES(`sort`),
    `parent_id` = VALUES(`parent_id`),
    `path` = VALUES(`path`),
    `icon` = VALUES(`icon`),
    `component` = VALUES(`component`),
    `component_name` = VALUES(`component_name`),
    `status` = VALUES(`status`),
    `visible` = VALUES(`visible`),
    `keep_alive` = VALUES(`keep_alive`),
    `always_show` = VALUES(`always_show`),
    `updater` = VALUES(`updater`),
    `update_time` = VALUES(`update_time`),
    `deleted` = VALUES(`deleted`);
