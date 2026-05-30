ALTER TABLE `dcc_file_category`
  DROP INDEX `uk_dcc_file_category_code`,
  ADD UNIQUE KEY `uk_dcc_file_category_tenant_code` (`tenant_id`, `code`);

ALTER TABLE `dcc_approval_position`
  DROP INDEX `uk_dcc_approval_position_code`,
  ADD UNIQUE KEY `uk_dcc_approval_position_tenant_code` (`tenant_id`, `code`);
