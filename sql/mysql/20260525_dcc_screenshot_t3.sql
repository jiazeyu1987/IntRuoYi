ALTER TABLE dcc_controlled_file
    ADD COLUMN training_record_file_id bigint NULL COMMENT '申请人培训记录文件 ID' AFTER drawing_pdf_file_id;
