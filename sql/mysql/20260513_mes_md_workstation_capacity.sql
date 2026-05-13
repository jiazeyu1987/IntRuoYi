ALTER TABLE `mes_md_workstation`
    ADD COLUMN `single_standard_hourly_capacity` decimal(10,2) NULL COMMENT '单人标准小时产能' AFTER `area_id`;
