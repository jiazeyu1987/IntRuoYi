ALTER TABLE `mes_dv_machinery_process`
    ADD COLUMN `process_id` bigint NULL COMMENT '工序编号' AFTER `machinery_id`;

UPDATE `mes_dv_machinery_process` mp
JOIN `mes_pro_process` p
    ON p.`name` = mp.`process_name`
   AND p.`deleted` = 0
   AND p.`status` = 0
SET mp.`process_id` = p.`id`
WHERE mp.`process_id` IS NULL;
