ALTER TABLE `erp_kingdee_supplier_sync_record`
    DROP INDEX `uk_erp_kingdee_supplier_source`,
    ADD UNIQUE KEY `uk_erp_kingdee_supplier_tenant_source` (`tenant_id`, `source_supplier_number`, `deleted`);

ALTER TABLE `erp_kingdee_customer_sync_record`
    DROP INDEX `uk_erp_kingdee_customer_source`,
    ADD UNIQUE KEY `uk_erp_kingdee_customer_tenant_source` (`tenant_id`, `source_customer_number`, `deleted`);

ALTER TABLE `erp_kingdee_purchase_order_sync_record`
    DROP INDEX `uk_erp_kingdee_po_sync_source`,
    ADD UNIQUE KEY `uk_erp_kingdee_po_sync_tenant_source` (`tenant_id`, `source_form_id`, `source_fid`, `deleted`);

ALTER TABLE `erp_kingdee_sale_order_sync_record`
    DROP INDEX `uk_erp_kingdee_sale_source`,
    ADD UNIQUE KEY `uk_erp_kingdee_sale_tenant_source` (`tenant_id`, `source_form_id`, `source_fid`, `deleted`);
