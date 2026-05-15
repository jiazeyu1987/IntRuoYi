ALTER TABLE `mes_pro_batch_record_report`
  ADD COLUMN `route_key` varchar(32) NOT NULL DEFAULT 'LEGACY' COMMENT '识别路线' AFTER `sample_key`;

UPDATE `mes_pro_batch_record_report`
SET `route_key` = 'LEGACY'
WHERE `route_key` IS NULL OR `route_key` = '';

ALTER TABLE `mes_pro_batch_record_report`
  DROP INDEX `uk_mes_batch_record_report_sample_table`,
  ADD UNIQUE KEY `uk_mes_batch_record_report_sample_route_table` (`sample_key`, `route_key`, `source_table_index`);
