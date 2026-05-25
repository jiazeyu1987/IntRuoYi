ALTER TABLE dcc_controlled_file
    ADD COLUMN drawing_pdf_file_id bigint NULL COMMENT '图纸源文件对应 PDF 文件 ID' AFTER original_file_id,
    ADD COLUMN product_code varchar(32) NULL COMMENT '14 位产品编号' AFTER file_number,
    ADD COLUMN need_training bit(1) NOT NULL DEFAULT b'0' COMMENT '是否需要申请人上传培训记录' AFTER product_code,
    ADD COLUMN process_type varchar(32) NOT NULL DEFAULT 'CONTROLLED_FILE' COMMENT 'DCC 流程类型' AFTER need_training;
