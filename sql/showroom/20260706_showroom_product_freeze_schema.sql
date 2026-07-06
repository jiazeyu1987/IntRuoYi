-- release-migration: allowedEnvironments=test,backup,prod; dependsOn=20260613_showroom_award_and_hall_item_schema; type=schema; riskLevel=medium
-- ALTER TABLE `showroom_product` ADD COLUMN `frozen_flag` bit(1) NOT NULL DEFAULT b'0'
-- ALTER TABLE `showroom_product` ADD COLUMN `frozen_hall_count` int NOT NULL DEFAULT 0

SET @showroom_product_frozen_flag_missing := (
    SELECT COUNT(1) = 0
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'showroom_product'
      AND COLUMN_NAME = 'frozen_flag'
);
SET @showroom_product_frozen_flag_sql := IF(
    @showroom_product_frozen_flag_missing,
    'ALTER TABLE `showroom_product` ADD COLUMN `frozen_flag` bit(1) NOT NULL DEFAULT b''0'' AFTER `incomplete_flag`',
    'SELECT 1'
);
PREPARE showroom_product_frozen_flag_stmt FROM @showroom_product_frozen_flag_sql;
EXECUTE showroom_product_frozen_flag_stmt;
DEALLOCATE PREPARE showroom_product_frozen_flag_stmt;

SET @showroom_product_frozen_hall_count_missing := (
    SELECT COUNT(1) = 0
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'showroom_product'
      AND COLUMN_NAME = 'frozen_hall_count'
);
SET @showroom_product_frozen_hall_count_sql := IF(
    @showroom_product_frozen_hall_count_missing,
    'ALTER TABLE `showroom_product` ADD COLUMN `frozen_hall_count` int NOT NULL DEFAULT 0 AFTER `frozen_flag`',
    'SELECT 1'
);
PREPARE showroom_product_frozen_hall_count_stmt FROM @showroom_product_frozen_hall_count_sql;
EXECUTE showroom_product_frozen_hall_count_stmt;
DEALLOCATE PREPARE showroom_product_frozen_hall_count_stmt;

CREATE TABLE IF NOT EXISTS `showroom_product_frozen_hall_mapping` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `product_id` bigint NOT NULL,
    `hall_id` bigint NOT NULL,
    `display_order` int NOT NULL,
    `layout_x` decimal(8,6) DEFAULT NULL COMMENT 'Frozen normalized canvas rectangle x',
    `layout_y` decimal(8,6) DEFAULT NULL COMMENT 'Frozen normalized canvas rectangle y',
    `layout_width` decimal(8,6) DEFAULT NULL COMMENT 'Frozen normalized canvas rectangle width',
    `layout_height` decimal(8,6) DEFAULT NULL COMMENT 'Frozen normalized canvas rectangle height',
    `creator` varchar(64) DEFAULT '',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updater` varchar(64) DEFAULT '',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` bit(1) NOT NULL DEFAULT b'0',
    `tenant_id` bigint NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_showroom_product_frozen_hall_mapping` (`tenant_id`, `product_id`, `hall_id`),
    KEY `idx_showroom_product_frozen_hall_mapping_hall` (`tenant_id`, `hall_id`),
    KEY `idx_showroom_product_frozen_hall_mapping_product` (`tenant_id`, `product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Showroom product frozen hall mapping snapshot';
