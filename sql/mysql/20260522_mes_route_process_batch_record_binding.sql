ALTER TABLE `mes_pro_route_process`
  ADD COLUMN `batch_record_report_id` varchar(64) DEFAULT NULL COMMENT '默认批记录报表 ID' AFTER `check_flag`;
