ALTER TABLE `mes_md_workstation`
    ADD COLUMN `shift_hours` decimal(10,2) NULL COMMENT '班次小时数' AFTER `single_standard_hourly_capacity`;
