ALTER TABLE `mes_dv_machinery`
  ADD COLUMN `process_name` varchar(255) DEFAULT NULL AFTER `workshop_id`,
  ADD COLUMN `standard_hourly_capacity` decimal(10,2) DEFAULT NULL AFTER `process_name`;
