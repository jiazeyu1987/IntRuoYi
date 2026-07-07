ALTER TABLE `mes_pro_route_use_config`
  ADD COLUMN `enabled` bit(1) NOT NULL DEFAULT b'0' COMMENT '用途级启用状态' AFTER `use_type`;
