# Test Plan：Phase 1 Manifest Validator + Release Intake Report-only

## BDD Scenarios

- Manifest v1 缺失字段报告失败。
- 包内文件未声明报告失败。
- smart-release 缺 baseline 报告失败。
- 本地 schema 手工变化被报告。
- 必要数据变化进入分类报告。
- 未归类数据变化不进入发布包。
- 新增文件引用进入资源引用报告。

## 1. 测试原则

- 先 RED 后 GREEN。
- report-only 不得改变 legacy 发布结果。
- 所有失败路径必须输出结构化 JSON，不靠控制台文本判断。
- 不使用远程服务器、不修改数据库、不上传 MinIO。

## 2. 测试文件建议

```text
script/tests/test_release_manifest_validator.py
script/tests/test_release_intake_report_only.py
script/tests/fixtures/release-manifest-v1/
script/tests/fixtures/release-intake/
```

## 3. Manifest Validator 测试矩阵

| 场景 | 输入 | 期望 |
|---|---|---|
| 缺 manifest | package 无 `manifest.json` | `status=failed`, code=`MANIFEST_MISSING` |
| JSON 非法 | `manifest.json` 格式错误 | `MANIFEST_JSON_INVALID` |
| 缺必填字段 | 缺 `packageId` | `MANIFEST_REQUIRED_FIELD_MISSING` |
| packageType 非法 | `packageType=fast` | `MANIFEST_PACKAGE_TYPE_INVALID` |
| smart 缺 baseline | `packageType=smart-release` 且无 `baselineManifestId` | `MANIFEST_SMART_BASELINE_MISSING` |
| 未声明文件 | 包内有 manifest 未列出的文件 | `PACKAGE_UNDECLARED_FILE` |
| 声明文件缺失 | manifest 声明不存在 artifact | `PACKAGE_DECLARED_FILE_MISSING` |
| sha256 不匹配 | artifact 内容被改 | `PACKAGE_FILE_SHA256_MISMATCH` |
| 硬编码 IP | manifest 含 `172.30.30.57` | `FORBIDDEN_HARDCODED_TARGET_IP` |
| 密钥样式 | manifest 含 `password=abc` | `FORBIDDEN_SECRET_PATTERN` |
| legacy v0 | 旧 `release-manifest.json` | `status=warning`, code=`LEGACY_MANIFEST_V0` |
| 合法 v1 | 完整 full-release manifest | `status=passed` |

## 4. Release Intake 测试矩阵

### Schema

| 场景 | 输入 | 期望 |
|---|---|---|
| 无差异 | local fingerprint 与 baseline 一致 | `schemaDriftCount=0` |
| 新增字段 | local 多一列 | `added-column` |
| 删除字段 | local 少一列 | `removed-column` |
| 改字段类型 | `varchar(64)` -> `varchar(128)` | `changed-column` |
| 新增索引 | local 多一个 index | `added-index` |
| 视图变化 | view definition hash 不同 | `definition-drift` |

### Required-data

| 场景 | 输入 | 期望 |
|---|---|---|
| registry 合法 | system_menu registry 完整 | registry 校验通过 |
| registry 缺 tenantScope | 缺字段 | `DATA_REGISTRY_TENANT_SCOPE_MISSING` |
| owned/forbidden 重叠 | 同字段同时出现 | `DATA_REGISTRY_FIELD_OWNERSHIP_CONFLICT` |
| registry 覆盖菜单变化 | system_menu 数据变化 | `required-data` |
| 未覆盖业务表变化 | dcc 业务表变化 | `unclassified-local-change` |

### Resource Reference

| 场景 | 输入 | 期望 |
|---|---|---|
| infra_file URL 正常 | config_id/path/url 可解析 | 输出 reference |
| URL domain 无法解析 | 非标准域名 | `RESOURCE_DOMAIN_UNDECLARED` warning |
| object key 为空 | URL 缺路径 | `RESOURCE_OBJECT_KEY_MISSING` |
| config_id 缺失 | 无 file config | `RESOURCE_FILE_CONFIG_MISSING` |

## 5. BDD 到测试映射

- Manifest v1 缺失字段报告失败 -> `test_manifest_v1_missing_required_field_fails`
- 包内文件未声明报告失败 -> `test_manifest_v1_rejects_undeclared_package_file`
- smart-release 缺 baseline 报告失败 -> `test_smart_release_requires_baseline_manifest`
- 本地 schema 手工变化被报告 -> `test_release_intake_reports_added_column`
- 必要数据变化进入分类报告 -> `test_release_intake_classifies_registry_owned_data`
- 未归类数据变化不进入发布包 -> `test_release_intake_marks_unowned_data_change`
- 新增文件引用进入资源引用报告 -> `test_release_intake_outputs_resource_reference_manifest`

## 6. RED 命令

## RED

实现前这些测试应失败：

```powershell
python -X utf8 -m pytest script/tests/test_release_manifest_validator.py -q
python -X utf8 -m pytest script/tests/test_release_intake_report_only.py -q
```

预期失败原因：

- 测试文件或目标脚本不存在。
- validator 尚未实现。
- intake report-only 尚未实现。

## 7. GREEN 命令

## GREEN

实现后这些测试必须通过：

```powershell
python -X utf8 -m pytest script/tests/test_release_manifest_validator.py -q
python -X utf8 -m pytest script/tests/test_release_intake_report_only.py -q
python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -q
```

## 8. 手工验证

## E2E

Phase 1 不新增 UI E2E；后续接入 Runtime Control 时必须用 Playwright 验证真实按钮路径。

## Test Data

测试数据使用 fixture 包、fixture manifest、fixture schema fingerprint、fixture registry 和 fixture resource reference，不连接正式服或远程测试服。

## Failure Paths

失败路径必须覆盖 manifest 缺字段、未声明文件、smart-release 缺 baseline、本地 schema drift、registry 缺字段、未归类数据变化和资源引用解析失败。

Phase 1 后续实现完成后，手工执行：

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File script/release/validate-release-manifest.ps1 -PackagePath <package> -Mode report-only -OutputPath <out>\manifest-validation-result.json
powershell.exe -NoProfile -ExecutionPolicy Bypass -File script/release/run-release-intake.ps1 -RepoRoot <repo> -BaselineManifestPath <manifest> -LocalDatabaseConfigPath <db-config> -DataOwnershipRegistryPath <registry> -OutputDir <out>\intake -Mode report-only
```

验收：

- 输出 JSON 可解析。
- `status` 与测试预期一致。
- report-only 不修改数据库。
- report-only 不访问远程服务器。

## 9. 阻塞条件

- 缺少本地只读数据库连接配置。
- 无法确定 baseline manifest。
- 无法安全读取本地 schema。
- registry 首批表 ownership 无法确认。

遇到阻塞时不得用 mock 数据冒充真实 intake 结果。
