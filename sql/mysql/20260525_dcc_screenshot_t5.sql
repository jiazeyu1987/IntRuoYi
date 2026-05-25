ALTER TABLE dcc_controlled_file_distribution_recipient
    ADD COLUMN ack_comment varchar(1000) NULL COMMENT '电子发放签收意见' AFTER acknowledged_at;

ALTER TABLE dcc_controlled_file_distribution
    ADD COLUMN recovered_by bigint NULL COMMENT '纸质发放回收人' AFTER acknowledged_at,
    ADD COLUMN recovered_at datetime NULL COMMENT '纸质发放回收时间' AFTER recovered_by;
