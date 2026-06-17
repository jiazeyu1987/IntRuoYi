SET @showroom_company_honor_target_tenant_id = IFNULL(@showroom_company_honor_target_tenant_id, 0);

UPDATE `showroom_hall` h
JOIN (
    SELECT `tenant_id`
    FROM `showroom_award`
    WHERE `deleted` = b'0'
      AND `current_revision_id` IS NOT NULL
      AND (@showroom_company_honor_target_tenant_id = 0
           OR `tenant_id` = @showroom_company_honor_target_tenant_id)
    GROUP BY `tenant_id`
) t ON t.`tenant_id` = h.`tenant_id`
SET h.`name` = '公司荣誉展柜',
    h.`name_en` = 'Company Honor Showcase',
    h.`description` = '集中展示公司荣誉奖项。',
    h.`description_en` = 'Presents company honors and awards.',
    h.`status` = 'ACTIVE',
    h.`deleted` = b'0',
    h.`updater` = 'system',
    h.`update_time` = NOW()
WHERE h.`hall_code` = 'company_honor';

INSERT INTO `showroom_hall` (
    `hall_code`, `name`, `name_en`, `description`, `description_en`, `display_order`, `status`,
    `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`
)
SELECT 'company_honor',
       '公司荣誉展柜',
       'Company Honor Showcase',
       '集中展示公司荣誉奖项。',
       'Presents company honors and awards.',
       COALESCE((
           SELECT MAX(h2.`display_order`)
           FROM `showroom_hall` h2
           WHERE h2.`tenant_id` = t.`tenant_id`
             AND h2.`deleted` = b'0'
       ), 0) + 1,
       'ACTIVE',
       'system',
       NOW(),
       'system',
       NOW(),
       b'0',
       t.`tenant_id`
FROM (
    SELECT `tenant_id`
    FROM `showroom_award`
    WHERE `deleted` = b'0'
      AND `current_revision_id` IS NOT NULL
      AND (@showroom_company_honor_target_tenant_id = 0
           OR `tenant_id` = @showroom_company_honor_target_tenant_id)
    GROUP BY `tenant_id`
) t
LEFT JOIN `showroom_hall` h
       ON h.`tenant_id` = t.`tenant_id`
      AND h.`hall_code` = 'company_honor'
WHERE h.`id` IS NULL;

DELETE hp
FROM `showroom_hall_product` hp
JOIN `showroom_hall` h
  ON h.`tenant_id` = hp.`tenant_id`
 AND h.`id` = hp.`hall_id`
WHERE h.`hall_code` = 'company_honor';

DELETE hi
FROM `showroom_hall_item` hi
JOIN `showroom_hall` h
  ON h.`tenant_id` = hi.`tenant_id`
 AND h.`id` = hi.`hall_id`
WHERE h.`hall_code` = 'company_honor';

DELETE hi
FROM `showroom_hall_item` hi
JOIN `showroom_hall` h
  ON h.`tenant_id` = hi.`tenant_id`
 AND h.`id` = hi.`hall_id`
WHERE hi.`item_type` = 'AWARD'
  AND h.`hall_code` <> 'company_honor'
  AND (@showroom_company_honor_target_tenant_id = 0
       OR hi.`tenant_id` = @showroom_company_honor_target_tenant_id);

DROP TEMPORARY TABLE IF EXISTS `tmp_showroom_company_honor_awards`;
CREATE TEMPORARY TABLE `tmp_showroom_company_honor_awards` AS
SELECT h.`tenant_id`,
       h.`id` AS `hall_id`,
       a.`id` AS `award_id`,
       ROW_NUMBER() OVER (PARTITION BY h.`tenant_id` ORDER BY a.`id`) AS `display_order`,
       COUNT(*) OVER (PARTITION BY h.`tenant_id`) AS `item_count`
FROM `showroom_hall` h
JOIN `showroom_award` a
  ON a.`tenant_id` = h.`tenant_id`
WHERE h.`hall_code` = 'company_honor'
  AND h.`deleted` = b'0'
  AND a.`deleted` = b'0'
  AND a.`current_revision_id` IS NOT NULL
  AND (@showroom_company_honor_target_tenant_id = 0
       OR h.`tenant_id` = @showroom_company_honor_target_tenant_id);

DROP TEMPORARY TABLE IF EXISTS `tmp_showroom_company_honor_layout`;
CREATE TEMPORARY TABLE `tmp_showroom_company_honor_layout` AS
SELECT base.`tenant_id`,
       base.`hall_id`,
       base.`award_id`,
       base.`display_order`,
       base.`row_total`,
       FLOOR((base.`display_order` - 1) / base.`column_total`) AS `row_index`,
       MOD(base.`display_order` - 1, base.`column_total`) AS `column_index`,
       LEAST(
           base.`column_total`,
           base.`item_count` - FLOOR((base.`display_order` - 1) / base.`column_total`) * base.`column_total`
       ) AS `row_count`
FROM (
    SELECT a.`tenant_id`,
           a.`hall_id`,
           a.`award_id`,
           a.`display_order`,
           a.`item_count`,
           GREATEST(1, FLOOR(SQRT(a.`item_count`))) AS `row_total`,
           CEIL(a.`item_count` / GREATEST(1, FLOOR(SQRT(a.`item_count`)))) AS `column_total`
    FROM `tmp_showroom_company_honor_awards` a
) base;

INSERT INTO `showroom_hall_item` (
    `hall_id`, `item_type`, `item_id`, `display_order`, `layout_x`, `layout_y`, `layout_width`, `layout_height`,
    `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`
)
SELECT l.`hall_id`,
       'AWARD',
       l.`award_id`,
       l.`display_order`,
       CAST(ROUND(l.`column_index` / l.`row_count`, 6) AS DECIMAL(8,6)) AS `layout_x`,
       CAST(ROUND(l.`row_index` / l.`row_total`, 6) AS DECIMAL(8,6)) AS `layout_y`,
       CAST(ROUND(
           ROUND((l.`column_index` + 1) / l.`row_count`, 6)
           - ROUND(l.`column_index` / l.`row_count`, 6),
           6
       ) AS DECIMAL(8,6)) AS `layout_width`,
       CAST(ROUND(
           ROUND((l.`row_index` + 1) / l.`row_total`, 6)
           - ROUND(l.`row_index` / l.`row_total`, 6),
           6
       ) AS DECIMAL(8,6)) AS `layout_height`,
       'system',
       NOW(),
       'system',
       NOW(),
       b'0',
       l.`tenant_id`
FROM `tmp_showroom_company_honor_layout` l;

DROP TEMPORARY TABLE IF EXISTS `tmp_showroom_company_honor_layout`;
DROP TEMPORARY TABLE IF EXISTS `tmp_showroom_company_honor_awards`;
