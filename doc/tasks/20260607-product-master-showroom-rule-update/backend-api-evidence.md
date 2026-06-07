# Backend API Evidence：调整展厅生成产品主数据映射规则

## Scope

- 展厅产品到产品主数据映射预览与确认接口。
- 产品主数据导出接口中的更新时间格式。

## API Contract

- `GET /admin-api/showroom/product/mdm-mapping-preview`
- `POST /admin-api/showroom/product/mdm-mapping-confirm`
- `GET /admin-api/mdm/product/export-excel`
- `GET /admin-api/mdm/product/page`

## Data Contract

- 产品主数据中文名称来自展厅中文名称。
- 产品主数据英文名称来自展厅英文名称。
- 产品主数据分类来自展厅持证人。
- 产品主数据 DCC 产品编号首次从展厅生成时为空；已绑定既有主数据时保留原 DCC 产品编号。
- 产品主数据编码首次从展厅生成时按 `INT-数字` 生成；已绑定既有主数据时保留主数据当前编码。
- 产品主数据编码是可变业务字段，不作为展厅或 DCC 的长期关联依据。
- 展厅通过 `showroom_product.product_master_id` 绑定 `mdm_product.id`；重新确认映射时更新已绑定主数据，不新增重复主数据。
- DCC 通过 `dcc_controlled_file.product_master_id` 绑定 `mdm_product.id`；DCC 文件里的产品编号和产品名称只作为提交时快照。

## BDD

- BDD: 展厅产品按最新规则生成主数据 -> Given 本机 `芋道源码/admin` 展厅产品列表存在中文名称、英文名称和持证人 / When 管理员预览并确认映射 / Then 产品主数据中文名、英文名、分类分别来自展厅字段，DCC 产品编号为空，产品编码为 `INT-数字`。
- BDD: 重复执行保持可追溯绑定 -> Given 展厅产品已绑定产品主数据 / When 重新确认映射 / Then 系统更新已绑定主数据的名称、英文名和分类，保留主数据当前产品编码与 DCC 产品编号，不新增重复主数据。
- BDD: 展厅映射不覆盖已绑定主数据编码与 DCC 编号 -> Given 产品主数据已拥有正式产品编码和 DCC 产品编号 / When 展厅按 `product_master_id` 同步该产品 / Then 同步请求与主数据更新都保留既有产品编码和 DCC 产品编号。
- BDD: 产品编码变更不影响跨模块关联 -> Given 产品主数据已被展厅和 DCC 通过 `product_master_id` 引用 / When 管理员修改该产品主数据的 `product_code` / Then 产品主数据 ID 保持不变，展厅和 DCC 仍通过同一个 ID 对应该产品。
- BDD: 产品主数据导出更新时间按年月日 -> Given 产品主数据存在更新时间 / When 管理员导出 Excel / Then 更新时间列按年月日格式输出。

## Validation

- RED: `mvn -pl yudao-module-mdm -am "-Dtest=MdmProductServiceImplTest,MdmProductExportExcelVOTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，新增测试引用的导出 VO 与 `productMasterId` 同步字段不存在。
- RED: `mvn -pl yudao-module-mdm -am "-Dtest=MdmProductServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，`updateProductShouldAllowProductCodeChangeForSameMasterId` 命中 `MDM_PRODUCT_CODE_IMMUTABLE`。
- RED: `mvn -pl yudao-module-mdm -am "-Dtest=MdmProductServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，已绑定主数据经展厅同步后产品编码和 DCC 产品编号仍会被覆盖。
- RED: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomMdmProductMappingServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL，已绑定展厅产品预览仍使用生成编码而不是主数据当前编码。
- RED: `GET /admin-api/showroom/product/mdm-mapping-preview` -> FAIL，首次真实预览 `failureCount=2`，暴露旧瑛泰持证人 ID 和空持证人边界。
- GREEN: `mvn -pl yudao-module-mdm -am "-Dtest=MdmProductServiceImplTest,MdmProductExportExcelVOTest,MdmProductCodePolicyTest,MdmProductSchemaContractTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，6 tests。
- GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomMdmProductMappingServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS，3 tests。
- GREEN: `GET /admin-api/showroom/product/mdm-mapping-preview` -> PASS，`totalCount=178`，`createCount=0`，`updateCount=178`，`linkedCount=0`，`failureCount=0`。
- GREEN: `POST /admin-api/showroom/product/mdm-mapping-confirm` -> PASS，`totalCount=178`，`createCount=0`，`updateCount=178`，`linkedCount=0`，`failureCount=0`。
- GREEN: `GET /admin-api/mdm/product/page?pageNo=1&pageSize=10` -> PASS，`total=178`。
- GREEN: `GET /admin-api/mdm/product/export-excel` -> PASS，返回 Excel 内容 14264 bytes。

## Verification

- 本机后端：`http://127.0.0.1:48081/actuator/health` -> `UP`。
- 认证身份：本机 `芋道源码/admin/admin123`，`tenant-id=1`。
- 确认映射哈希：`d628c23f6c7bb56b97a0af23294c5913a6e665f34ede566a46579f5c3ea8fee5`。
- 本轮补充产品编码/DCC 编号保留规则后未再次执行真实数据确认写入；以单元测试验证防覆盖逻辑。
- 数据一致性见 `database-schema-evidence.md`。

## Blockers

- 无未解决阻塞。
