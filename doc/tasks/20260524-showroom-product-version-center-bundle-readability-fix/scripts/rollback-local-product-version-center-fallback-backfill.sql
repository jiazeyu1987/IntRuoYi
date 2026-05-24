DELETE FROM `showroom_version_bundle`
WHERE `target_type` = 'PRODUCT'
  AND `target_id` = 1
  AND `creator` = 'fallback-version-center-backfill-20260524';

DELETE FROM `showroom_narration_version`
WHERE `target_type` = 'PRODUCT'
  AND `target_id` = 1
  AND `creator` = 'fallback-version-center-backfill-20260524';

DELETE FROM `showroom_preview_asset_version`
WHERE `target_type` = 'PRODUCT'
  AND `target_id` = 1
  AND `creator` = 'fallback-version-center-backfill-20260524';
