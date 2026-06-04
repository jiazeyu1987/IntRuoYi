ALTER TABLE `dcc_controlled_file`
  ADD COLUMN `product_name` varchar(255) DEFAULT NULL AFTER `product_code`;
