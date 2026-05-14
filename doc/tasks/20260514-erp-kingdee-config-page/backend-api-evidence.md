# Backend API Evidence: ERP Kingdee config management

## Scope

- Add dedicated ERP Kingdee config get/save endpoints.
- Persist editable config in `infra_config`.
- Make ERP and MES Kingdee sync services read the effective saved config.
- Seed a local ERP menu entry for the config page.

## Contract

- `GET /admin-api/erp/kingdee-config/get`
- `PUT /admin-api/erp/kingdee-config/save`
- Backing config key: `yudao.erp.kingdee.config`

## Validation

- Targeted backend and affected-sync tests:
  `mvn -pl yudao-module-erp,yudao-module-mes -am "-Dtest=ErpKingdeeConfigServiceImplTest,ErpKingdeeProductSyncServiceImplTest,ErpKingdeePurchaseOrderSyncServiceImplTest,ErpKingdeeSaleOrderSyncServiceImplTest,ErpKingdeeStockSyncServiceImplTest,MesKingdeeProductionOrderSyncServiceImplTest,MesKingdeeItemSyncServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- Local backend package:
  `mvn -pl yudao-server -am "-Dmaven.test.skip=true" package`
- Local menu seed:
  `sql/mysql/20260514_erp_kingdee_config_page.sql`

BDD: ERP config page shows current effective settings -> Given the local runtime already has Kingdee settings from `.env` and/or saved config rows, When the ERP config page backend is queried, Then it returns the effective settings with current runtime values as defaults.

BDD: ERP config save updates future sync reads -> Given an operator saves new Kingdee settings in the ERP config page, When ERP or MES sync actions run afterward, Then they use the saved effective settings instead of only the boot-time defaults.

BDD: ERP config save persists a dedicated config payload -> Given no prior ERP config row exists, When the operator saves the ERP config page, Then the backend creates a dedicated persisted config entry that can be read back later.

RED: repo search before implementation -> FAIL, there was no ERP Kingdee config endpoint or effective-config provider.

GREEN: targeted ERP/MES tests -> PASS.

GREEN: backend package -> PASS.

## Verification

- Real browser request `GET /admin-api/erp/kingdee-config/get` returned:
  `{"code":0,"data":{"baseUrl":"http://172.30.30.8","acctId":"6977227150362f","username":"贾泽宇","password":"Showgood1987!","lcid":2052,"product":{"queryLimit":5000},"productionOrder":{"queryLimit":1000},"purchaseOrder":{"purchaseOrgNumber":"881","queryDays":365,"queryLimit":1000},"saleOrder":{"queryDays":365,"queryLimit":1000}}}`
- Real browser request `PUT /admin-api/erp/kingdee-config/save` returned HTTP `200`
- `infra_config` contains `config_key = yudao.erp.kingdee.config`
- Local menu seed inserted:
  - `6010 配置管理`
  - `6011 配置查询`
  - `6012 配置保存`

## Blockers

- None.
