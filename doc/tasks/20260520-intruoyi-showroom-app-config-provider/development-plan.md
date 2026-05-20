# Development Plan: IntRuoyi Showroom App Config Provider

## Objective

提供一个稳定、面向前台展示的 showroom 聚合接口，供 `Website` 作为唯一运行时数据源使用。

## Existing Evidence

- 管理接口入口：
  - `yudao-module-showroom/.../controller/admin/ShowroomAdminController.java`
- 公开展示接口入口：
  - `yudao-module-showroom/.../controller/display/ShowroomDisplayController.java`
- 运行时聚合逻辑：
  - `yudao-module-showroom/.../controller/ShowroomApiRuntime.java`
- 持久化内容服务：
  - `yudao-module-showroom/.../content/service/ShowroomPersistentContentService.java`

## Recommended Endpoint

- `GET /showroom/display/app-config`

## Phase Plan

### Phase I1: Define response contract

- 新增 app-config DTO：
  - company
  - showrooms[]
  - products[]
- 字段必须覆盖：
  - 公司名称
  - 公司主页预览图
  - 公司中英文讲解文本
  - 公司中英文音频 URL
  - 展厅 id / code / name / description / preview image
  - 产品 id / code / 中英文名称 / preview image
  - 产品中英文讲解文本
  - 产品中英文音频 URL

### Phase I2: Aggregate live data

- 公司：
  - live company revision
  - company preview asset
  - company narration ZH/EN
- 展厅：
  - active hall list
  - hall product mappings ordered by `display_order`
  - hall preview asset
- 产品：
  - current or latest allowed product revision
  - product preview asset
  - product narration ZH/EN

### Phase I3: Access policy and fail-fast behavior

- 聚合接口只暴露前台展示必需字段。
- 缺关键 live 数据时明确报错：
  - company live revision missing
  - required narration missing
  - preview asset missing if contract要求必须有图
- 不返回伪默认值掩盖缺失。

### Phase I4: Contract and HTTP tests

- 集成测试覆盖：
  - 正常返回
  - hall/product 顺序
  - narration ZH/EN 映射
  - file URL 输出
  - 缺关键前置条件时报错

### Phase I5: Final cross-repo integration support

- 输出正式字段契约
- 提供给 Website 联调使用
- 在真实 runtime 配合 `Website` 做最终浏览器集成测试

## Acceptance Criteria

- `Website` 不需要再拼多个 display API 才能展示主页面。
- app-config 单次响应覆盖公司、展厅、产品、双语讲解文本和音频 URL。
- 字段来源均可追溯到现有 showroom 真实业务表或 file URL 规则。
- 聚合接口在关键数据缺失时 fail fast。
- 后端契约测试通过。

## Final Integration Test

前置条件：

- `Website` 已完成 consumer 适配
- 本接口已部署到真实或联调环境

联调检查项：

1. `GET /showroom/display/app-config` 返回 200 与稳定 JSON
2. company/hall/product 数量与后台真实数据一致
3. 图片 URL 与音频 URL 可被前台访问
4. `Website` 真实渲染与后端 live 数据一致
