ALTER TABLE `system_users`
    ADD COLUMN `password_update_time` datetime NULL DEFAULT NULL COMMENT '密码最后更新时间' AFTER `password`;

UPDATE `system_users`
SET `password_update_time` = COALESCE(`update_time`, `create_time`, NOW())
WHERE `password_update_time` IS NULL;
