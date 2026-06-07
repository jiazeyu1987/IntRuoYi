# Database Schema Evidence：调整展厅生成产品主数据映射规则

## Data Change Goal

使用正式映射接口重写租户 1 的产品主数据首版映射结果，使其符合最新字段来源；后续关联以 `product_master_id -> mdm_product.id` 为准，产品编码可统一变更。

## Migration

- 本任务不新增 DDL migration。
- 本任务通过 `POST /admin-api/showroom/product/mdm-mapping-confirm` 执行已实现的正式业务写入路径。
- 写入范围限定为本机 `芋道源码/admin` 租户 1 的 178 条有效展厅产品对应产品主数据和展厅绑定关系。

## Database Engine

- MySQL：本机 Docker 容器 `int-ruoyi-mysql`。

## Data Safety

- 不物理删除展厅产品。
- 不物理删除产品主数据。
- 保持 `showroom_product.product_master_id` 绑定关系。
- 已绑定主数据重新同步时保留 `mdm_product.product_code` 与 `mdm_product.dcc_product_code`，不把展厅临时编码写回正式主数据。
- 变更前后用计数和样例一致性查询验证。
- 不修改受保护的展厅媒体配置、文件 bucket、文件 URL 或 `infra_file_config.id=28`。

## Rollback

- 如需回滚，必须基于本执行日志记录的时间点与数据库审计字段恢复产品主数据旧值；不得清空 `mdm_product` 或 `showroom_product.product_master_id`。
- 本任务没有生成一次性回滚 SQL，因为产品主数据已成为展厅和 DCC 的正式关联对象，回滚必须按业务确认的目标状态执行。

## BDD

- BDD: 展厅产品按最新规则生成主数据 -> Given 本机 `芋道源码/admin` 展厅产品列表存在中文名称、英文名称和持证人 / When 管理员预览并确认映射 / Then 产品主数据中文名、英文名、分类分别来自展厅字段，DCC 产品编号为空，产品编码为 `INT-数字`。
- BDD: 重复执行保持可追溯绑定 -> Given 展厅产品已绑定产品主数据 / When 重新确认映射 / Then 系统更新已绑定主数据的名称、英文名和分类，保留主数据当前产品编码与 DCC 产品编号，不新增重复主数据。
- BDD: 展厅映射不覆盖已绑定主数据编码与 DCC 编号 -> Given 产品主数据已拥有正式产品编码和 DCC 产品编号 / When 展厅按 `product_master_id` 同步该产品 / Then 同步请求与主数据更新都保留既有产品编码和 DCC 产品编号。

## RED

- RED: `GET /admin-api/showroom/product/mdm-mapping-preview` -> FAIL，首次真实预览 `totalCount=178`、`updateCount=176`、`failureCount=2`；失败行是展厅产品 1 的旧瑛泰持证人 ID `124` 与展厅产品 50 的空持证人。

## GREEN

- GREEN: 修正规则后 `GET /admin-api/showroom/product/mdm-mapping-preview` -> PASS，`totalCount=178`，`createCount=0`，`updateCount=178`，`linkedCount=0`，`failureCount=0`。
- GREEN: `POST /admin-api/showroom/product/mdm-mapping-confirm` -> PASS，`totalCount=178`，`createCount=0`，`updateCount=178`，`linkedCount=0`，`failureCount=0`。
- GREEN: 数据库一致性查询 -> PASS。

## Verification

- `mdm_total=178`
- `showroom_active=178`
- `showroom_bound=178`
- `missing_bound_master=0`
- `invalid_code=0`
- `code_mismatch=0`
- `non_null_dcc=0`，该结果仅表示本次首版展厅生成数据没有 DCC 产品编号；后续既有主数据如已有 DCC 产品编号会被保留。
- `name_mismatch=0`
- `blank_owner_category_not_null=0`
- `company_category_mismatch=0`
- 样例：展厅产品 1 -> 产品主数据 ID 绑定成功，当前首版编码为 `INT-1`，中文名/英文名与展厅当前版本一致，分类为当前瑛泰公司；展厅产品 50 -> 产品主数据 ID 绑定成功，当前首版编码为 `INT-50`，分类为空，DCC 产品编号为空。

## Blockers

- 无未解决阻塞。
