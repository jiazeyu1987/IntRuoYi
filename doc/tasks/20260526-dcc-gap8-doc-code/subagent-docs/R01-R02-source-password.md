# D1 子文档：R01 可编辑源文件限制 / R02 密码规则提示统一

## 子 agent 范围

- 子 agent：D1
- 负责项：R01、R02
- 工作区：`D:\ProjectPackage\Int\IntRuoyi\worktrees\20260526-dcc-gap8-doc-code`
- 只产出本文档，不修改生产代码、不提交 Git。
- 文档目标：给后续开发 agent 提供可直接按 BDD + 严格 TDD 落地的方案，并供 reviewer 判断是否放行。

## 总体目标

根据截图要求补齐两处差距：

- R01：DCC 受控文件申请上传的源文件必须限制为可编辑文件类型，例如 `doc`、`docx`、`xls`、`xlsx`、`dwg`、`sldprt`、`sldasm`、`slddrw`；图纸源文件仍必须同时上传 PDF。
- R02：账户密码规则的前后端展示和校验统一为“至少 8 位且必须包含英文和数字，并按 90 天过期策略强制更新”。

核心原则：

- 复用现有 DCC 上传、预览、提交、图纸 PDF 必填、OnlyOffice 预览、受控文件流程提交能力。
- 复用现有 `AdminUserPasswordPolicy`、`AdminUserServiceImpl#validatePasswordStrength`、登录过期拒绝能力。
- 不新建独立上传模块，不新建独立账号密码模块，不引入 fallback。

## 当前证据与目标差距

### R01 当前证据

- 前端 DCC 上传页 `yudao-ui-admin-vue3/src/views/dcc/controlled-file/upload/index.vue:146-164` 使用现有 `el-upload` 上传源文件，提示文案仍是“支持上传任意类型的单个文件”。
- 前端上传选择校验在 `yudao-ui-admin-vue3/src/views/dcc/controlled-file/upload/submitter.ts:69-77` 只校验单文件数量，没有校验源文件扩展名白名单。
- 前端图纸 PDF 逻辑已存在：`submitter.ts:67` 定义 `dwg/sldprt/sldasm/slddrw` 图纸扩展名，`submitter.ts:102-112` 要求图纸源文件必须同步上传 PDF。
- 前端图纸 PDF 上传入口 `upload/index.vue:190-212` 已设置 `accept=".pdf,application/pdf"`，并在 `upload/index.vue:601-604` 校验 PDF。
- 后端提交逻辑 `DccControlledFileWorkflowServiceImpl.java:492-498` 已在图纸源文件缺少 `drawingPdfFileId` 时抛出 `CONTROLLED_FILE_DRAWING_PDF_REQUIRED`。
- 后端图纸类型判断 `DccControlledFileWorkflowServiceImpl.java:601-608` 仅识别图纸扩展名，不限制非图纸源文件扩展名。
- 后端上传预览 `DccControlledFileUploadServiceImpl.java:71-80` 只校验单文件与文件名，不校验可编辑源文件白名单。
- 后端上传请求 `DccControlledFileUploadPreviewReqVO.java:13` 仍描述为“any type”。

差距：

- 用户可以选择并上传 `.zip`、`.png`、`.txt` 等非图片要求的可编辑源文件类型。
- 后端提交可被绕过前端直接提交非白名单源文件。
- 图纸 PDF 后端目前只校验是否有 `drawingPdfFileId`，未校验该文件真实为 PDF。虽然截图差距主项是源文件白名单，后续实现应顺手把后端 PDF 实体校验补齐，避免前端校验被绕过。

### R02 当前证据

- 后端密码策略已有：`AdminUserPasswordPolicy.java:10-11` 定义 `MIN_LENGTH=8`、`MAX_AGE_DAYS=90`；`AdminUserPasswordPolicy.java:16-30` 要求英文和数字；`AdminUserPasswordPolicy.java:33-34` 判断 90 天过期。
- 后端服务已有强度校验：`AdminUserServiceImpl.java:558-560` 使用 `AdminUserPasswordPolicy.isStrong`，并抛出 `USER_PASSWORD_STRENGTH_INVALID`。
- 后端登录已有过期拒绝：`AdminAuthServiceImpl.java:100-102` 对过期密码抛出 `AUTH_LOGIN_PASSWORD_EXPIRED`。
- 后端错误码文案已有：`ErrorCodeConstants.java:59` 为“密码强度不足，至少 8 位且必须包含英文和数字”。
- 后端 Bean Validation 仍存在旧规则：`AuthLoginReqVO`、`AuthRegisterReqVO`、`AuthResetPasswordReqVO`、`UserSaveReqVO`、`UserUpdatePasswordReqVO`、`UserProfileUpdatePasswordReqVO` 等仍出现 `@Length(min = 4, max = 16, message = "密码长度为 4-16 位")`。
- 前端注册页 `RegisterForm.vue:148-151` 仍提示 `5 和 20`。
- 前端找回密码页 `ForgetPasswordForm.vue:162-169` 仍提示 `4 到 16`。
- 前端个人改密页 `ResetPwd.vue:46-51` 仍使用 `min: 4, max: 16`，且 `zh-CN.ts:439` 文案为“长度在 6 到 20 个字符”。
- 前端系统用户创建页 `UserForm.vue:133` 只校验“用户密码不能为空”。
- 前端系统用户重置密码 `system/user/index.vue:526-536` 弹窗没有密码强度校验，并直接提示新密码明文。

差距：

- 后端服务层已经按图片规则执行，但 VO 层、前端表单规则、前端文案不统一。
- 部分旧 `max=16` 可能阻挡合法强密码，例如超过 16 位但满足英文+数字的密码。
- 前端不能在提交前一致地提示“至少 8 位且必须包含英文和数字”。

## 实现方案

### R01 方案：复用 DCC 上传链路，加统一文件类型策略

后端新增一个 DCC 内部文件类型策略类，建议命名：

- `ruoyi-vue-pro/yudao-module-dcc/src/main/java/cn/iocoder/yudao/module/dcc/service/file/DccControlledFileTypePolicy.java`

职责：

- `isAllowedEditableSourceName(String fileName)`：允许 `doc/docx/xls/xlsx/dwg/sldprt/sldasm/slddrw`，大小写不敏感。
- `isDrawingSourceName(String fileName)`：复用现有图纸扩展名判断。
- `isPdfNameOrType(String fileName, String contentType)`：判断 PDF 文件名或 MIME。
- `allowedEditableSourceExtensionsText()`：返回前端/错误信息可读文案，供后端错误提示统一。

后端改造点：

- 在 `DccControlledFileUploadServiceImpl#validatePreviewFile` 中校验上传源文件扩展名，不符合白名单立即抛出新错误码，例如 `CONTROLLED_FILE_SOURCE_FILE_TYPE_INVALID`。
- 在 `DccControlledFileWorkflowServiceImpl#validateScreenshotSubmitMetadata` 中复用同一策略校验提交源文件：
  - 优先用 `sourceFileId`，为空时用 `originalFileId`。
  - 通过已有 `FileMapper` 读取 `FileDO`，使用真实 `FileDO.name/type` 校验，不能只信任前端传入的 `sourceFileName`。
  - 图纸源文件继续要求 `drawingPdfFileId`。
  - 若存在 `drawingPdfFileId`，通过 `FileMapper` 读取对应 `FileDO` 并校验真实 PDF。
- 保留现有 `upload-preview`、`submit`、`submit-without-approval`、OnlyOffice 预览、图纸 PDF 字段，不新增表字段。

前端改造点：

- 在 `yudao-ui-admin-vue3/src/views/dcc/controlled-file/upload/submitter.ts` 增加同名白名单常量或函数：
  - `EDITABLE_SOURCE_EXTENSIONS = ['doc', 'docx', 'xls', 'xlsx', 'dwg', 'sldprt', 'sldasm', 'slddrw']`
  - `validateControlledFileSelection` 先校验单文件，再校验白名单。
- 在 `upload/index.vue` 的源文件 `el-upload` 上设置 `accept=".doc,.docx,.xls,.xlsx,.dwg,.sldprt,.sldasm,.slddrw"`。
- 将源文件提示文案改为“仅支持 doc、docx、xls、xlsx、dwg、sldprt、sldasm、slddrw 等可编辑源文件；图纸源文件需同步上传 PDF。”
- 保留现有 `drawingPdfFileList`、`drawingPdfUpload`、`validateDrawingPdfUpload`，不拆成新页面。

接口与字段：

- 复用 `POST /admin-api/dcc/controlled-files/upload-preview`。
- 复用 `POST /admin-api/dcc/controlled-files/submit`。
- 复用请求字段：`originalFileId`、`sourceFileId`、`sourceFileName`、`drawingPdfFileId`。
- 新增错误码建议：
  - `CONTROLLED_FILE_SOURCE_FILE_TYPE_INVALID`：源文件类型不符合可编辑文件白名单。
  - `CONTROLLED_FILE_DRAWING_PDF_FILE_INVALID`：图纸配套文件存在但不是 PDF。

### R02 方案：复用后端密码策略，统一前端与 VO

后端改造点：

- 保留 `AdminUserPasswordPolicy`，不复制新服务。
- 保留 `AdminUserServiceImpl#validatePasswordStrength` 和 `AdminAuthServiceImpl` 的过期拒绝。
- 更新 admin/system 侧 VO 的旧 `@Length(4,16)`：
  - 新密码、注册密码、重置密码字段改为 `@Size(min = 8, message = "密码强度不足，至少 8 位且必须包含英文和数字")` 或移除长度上限并交由服务层强度校验。
  - 登录密码字段不能增加英文+数字的前端/VO强校验，因为历史弱密码用户需要先通过账号密码匹配后得到“密码已过期，请修改密码后再登录”的明确错误；但必须去掉 `max=16` 以免合法长密码被 Bean Validation 拦截。
- 若涉及 `TenantSaveReqVO` 中租户管理员初始密码，应同步去掉旧 `4-16` 文案并走现有用户创建强度校验；不扩大到 member/app 端密码规则，除非 reviewer 另行纳入。

前端改造点：

- 新增轻量共享策略文件，例如 `yudao-ui-admin-vue3/src/utils/systemPasswordPolicy.ts`：
  - `SYSTEM_PASSWORD_MIN_LENGTH = 8`
  - `SYSTEM_PASSWORD_MESSAGE = '密码至少 8 位且必须包含英文和数字'`
  - `isSystemPasswordStrong(value: string): boolean`
  - `systemPasswordRule(...)`
- 复用该策略更新以下入口：
  - 注册页 `Login/components/RegisterForm.vue`
  - 找回密码页 `Login/components/ForgetPasswordForm.vue`
  - 个人中心改密 `Profile/components/ResetPwd.vue`
  - 用户管理创建用户 `views/system/user/UserForm.vue`
  - 用户管理重置密码 `views/system/user/index.vue` 的 `message.prompt` 输入校验
  - `locales/zh-CN.ts` 中 `profile.password.pwdRules`
- 登录页只保留必填校验，不新增强度拦截，避免旧账号无法看到后端过期提示。

接口与字段：

- 复用 `POST /admin-api/system/auth/register`。
- 复用 `POST /admin-api/system/auth/reset-password`。
- 复用 `PUT /admin-api/system/user/profile/update-password`。
- 复用 `PUT /admin-api/system/user/update-password`。
- 复用 `POST /admin-api/system/auth/login`，只调整 VO 的过旧长度限制，不改变认证流程。
- 不新增数据库字段；复用 `system_users.password_update_time`。

## 无副作用边界与非目标

- 不修改全局 infra 文件上传模块，只限制 DCC 受控文件上传入口。
- 不删除或改变已有 DCC 预览能力；Office 文件仍走现有 OnlyOffice 预览，图纸源文件仍可作为受控源文件保存。
- 不改变 DCC 审批路线、状态机、发放、下载、培训、外来文件评审逻辑。
- 不将图纸 PDF 替代源文件；源文件仍是 `sourceFileId/originalFileId`，PDF 仍是 `drawingPdfFileId`。
- 不在登录页前端强行校验新密码强度；登录是认证动作，不是新密码设置动作。
- 不修改 member/app 端密码体系，除非后续单独确认其也属于本截图“账户管理”范围。
- 不吞异常、不自动降级、不把不支持的文件当作下载-only 成功提交。
- 不为 E2E 新增隐藏控件或测试专用按钮。

## BDD 场景

### R01 场景

BDD: R01 源文件类型白名单拦截 -> Given 申请人打开 DCC 受控文件上传页, When 选择 `sample.zip` 或 `preview.png` 作为源文件, Then 前端必须提示仅支持可编辑源文件类型, 且不得调用 `/dcc/controlled-files/upload-preview`。

BDD: R01 可编辑文档源文件可提交 -> Given 申请人具备 DCC 上传权限且分类、目录、审批路线已配置, When 选择 `SOP.docx` 并填写必填信息提交, Then 系统通过现有上传预览接口保存源文件并通过现有提交接口发起 DCC 流程。

BDD: R01 图纸源文件必须配套 PDF -> Given 申请人选择 `drawing.dwg` 作为源文件, When 未上传图纸 PDF 就提交, Then 前端和后端都必须拒绝并提示图纸源文件必须同步上传 PDF。

BDD: R01 图纸 PDF 必须是真实 PDF -> Given 申请人选择 `drawing.dwg` 作为源文件, When 将 `fake.txt` 作为图纸 PDF 字段提交, Then 后端必须拒绝, 不得创建 DCC 文件、流程实例或路线快照。

BDD: R01 后端防绕过 -> Given 调用方绕过前端直接向提交接口传入非白名单源文件 id, When 后端读取真实 FileDO 文件名发现扩展名不合法, Then 提交失败且不创建 DCC 文件。

### R02 场景

BDD: R02 新密码弱口令前端拦截 -> Given 用户位于注册、找回密码、个人改密、用户创建或用户重置密码入口, When 输入 `12345678` 或 `abcdefgh`, Then 前端提示“密码至少 8 位且必须包含英文和数字”且不调用保存接口。

BDD: R02 合法强密码前后端一致通过 -> Given 用户在任一新密码入口输入 `Yudao2026`, When 提交表单, Then 前端校验通过并调用现有接口, 后端继续由 `AdminUserPasswordPolicy` 校验并保存 `passwordUpdateTime`。

BDD: R02 长密码不被旧 VO 拦截 -> Given 用户输入超过 16 位且包含英文和数字的合法密码, When 调用注册、重置、个人改密或管理员重置密码接口, Then Bean Validation 不再因旧 `4-16` 规则拒绝, 最终由现有服务层策略决定通过或失败。

BDD: R02 过期密码仍由登录链路强制更新 -> Given 用户密码正确但 `password_update_time` 已超过 90 天, When 用户通过真实登录页登录, Then 后端返回 `AUTH_LOGIN_PASSWORD_EXPIRED`, 前端展示“密码已过期，请修改密码后再登录”类错误，不用假成功或绕过登录。

BDD: R02 登录页不误拦截旧账号 -> Given 历史用户密码当前不符合新强度但后端可识别账号密码, When 用户在登录页输入旧密码, Then 前端只做必填校验，允许请求进入后端，由后端返回过期或认证结果。

## 严格 TDD 计划

### R01 RED

RED: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileUploadServiceImplTest#uploadPreviewFile_rejectsUnsupportedEditableSourceExtension,DccControlledFileWorkflowServiceImplTest#submitControlledFile_rejectsUnsupportedSourceExtension,DccControlledFileWorkflowServiceImplTest#submitControlledFile_rejectsInvalidDrawingPdfFile" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, `DccControlledFileUploadServiceImplTest` 尚不存在或上传预览未拒绝 `.zip`；提交服务目前不限制非图纸源文件；图纸 PDF 目前只校验 `drawingPdfFileId` 非空。
RED: `node scripts/dcc-screenshot-t2-frontend.test.mjs` -> FAIL, 源文件提示仍包含“任意类型”；`validateControlledFileSelection` 对 `.zip` 返回 valid；源文件 `el-upload` 没有可编辑文件 `accept` 白名单。

### R01 GREEN

GREEN: `mvn -pl yudao-module-dcc -am "-Dtest=DccControlledFileUploadServiceImplTest,DccControlledFileWorkflowServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
GREEN: `node scripts/dcc-screenshot-t2-frontend.test.mjs` -> PASS

- `.doc/.docx/.xls/.xlsx/.dwg/.sldprt/.sldasm/.slddrw` 允许。
- `.zip/.png/.txt` 拒绝。
- 图纸缺 PDF 拒绝。
- 图纸 PDF 非 PDF 拒绝。
- 既有 `sourceFileId/originalFileId/drawingPdfFileId` 字段不变。

### R02 RED

RED: `mvn -pl yudao-module-system -am "-Dtest=AdminPasswordPolicyVoValidationTest,AdminUserServiceImplTest,AdminAuthServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, 超过 16 位但满足英文+数字的新密码仍被旧 VO `@Length(max=16)` 拒绝；旧 `4-16` 文案仍存在。
RED: `node scripts/system-password-policy-frontend.test.mjs` -> FAIL, `RegisterForm.vue` 仍出现 `5 和 20`；`ForgetPasswordForm.vue`、`ResetPwd.vue` 仍出现 `4 到 16` 或 `min: 4, max: 16`；`UserForm.vue` 只校验必填；`system/user/index.vue` 重置密码弹窗没有输入规则；`zh-CN.ts` 仍出现“长度在 6 到 20 个字符”。

### R02 GREEN

GREEN: `mvn -pl yudao-module-system -am "-Dtest=AdminPasswordPolicyVoValidationTest,AdminUserServiceImplTest,AdminAuthServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
GREEN: `node scripts/system-password-policy-frontend.test.mjs` -> PASS

- 后端 VO 不再有阻挡合法强长密码的旧 `4-16` 上限。
- 服务层强度规则仍由 `AdminUserPasswordPolicy` 决定。
- 前端所有新密码入口共用同一提示和校验函数。
- 登录页不新增强度拦截。

### 回归命令

REGRESSION: `mvn -pl yudao-module-dcc,yudao-module-system -am "-Dtest=DccControlledFileUploadServiceImplTest,DccControlledFileWorkflowServiceImplTest,AdminPasswordPolicyVoValidationTest,AdminUserServiceImplTest,AdminAuthServiceImplTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS
REGRESSION: `python -m pytest script/tests/test_dcc_screenshot_upload_download_e2e.py script/tests/test_system_password_policy_sql.py -q` -> PASS
REGRESSION: `node scripts/dcc-screenshot-t2-frontend.test.mjs` -> PASS
REGRESSION: `node scripts/system-password-policy-frontend.test.mjs` -> PASS
REGRESSION: `pnpm lint:eslint` -> PASS

若 `pnpm lint:eslint` 因历史文件产生无关自动修复，开发 agent 必须只保留本任务相关文件改动，不能顺手提交无关格式化。

## Playwright 真实路径 E2E 计划

前置：

- 使用测试租户真实账号，不使用 mock。
- 前端入口使用项目基线 `http://localhost:8081`。
- 登录账号和测试租户按 `D:\ProjectPackage\Int\IntRuoyi\docs\login-access.md`。
- 服务状态和启动方式按 `D:\ProjectPackage\Int\IntRuoyi\docs\server-access.md`。
- 不修改芋道源码租户数据，只使用测试租户数据。

### R01 E2E

建议扩展 `ruoyi-vue-pro/script/e2e/dcc_screenshot_upload_download_e2e.py` 与 `ruoyi-vue-pro/script/tests/test_dcc_screenshot_upload_download_e2e.py`：

1. 登录测试租户。
2. 打开 `/dcc/controlled-file/upload`。
3. 选择 `sample.zip`：
   - 断言页面出现可编辑文件白名单提示。
   - 断言没有发起 `/admin-api/dcc/controlled-files/upload-preview`。
4. 选择 `sample.docx`：
   - 断言 `/upload-preview` 返回成功。
   - 填写分类、目录、文件编号、版本、生效日期等现有字段。
   - 提交后断言仍走现有 `/submit`。
5. 选择 `drawing.dwg` 不上传 PDF：
   - 断言页面阻止提交并提示必须同步上传 PDF。
6. 选择 `drawing.dwg` 并上传真实 `drawing.pdf`：
   - 断言提交成功或至少进入现有后端路线前置校验，不因文件类型策略失败。

### R02 E2E

建议新增 Playwright 覆盖脚本，或扩展现有账号相关 E2E：

1. 打开注册页，输入 `12345678`：
   - 断言前端显示“密码至少 8 位且必须包含英文和数字”。
   - 断言未调用注册接口。
2. 打开找回密码页，输入 `abcdefgh`：
   - 断言同一规则提示。
3. 登录测试租户后打开个人中心改密：
   - 新密码输入弱口令，断言前端阻止。
   - 新密码输入 `Yudao2026`，断言前端规则通过；若旧密码错误，失败原因必须来自旧密码，不是新密码规则。
4. 管理员打开系统用户创建或重置密码：
   - 弱口令被前端拦截。
   - 强口令可发起现有接口。
5. 准备测试用户 `password_update_time` 超过 90 天：
   - 通过真实登录页登录。
   - 断言页面展示后端过期错误，不自动登录、不静默跳过。

## 子任务拆分

### D1-R01-BE

- 新增 `DccControlledFileTypePolicy`。
- 新增/更新错误码。
- `DccControlledFileUploadServiceImpl` 上传预览校验源文件白名单。
- `DccControlledFileWorkflowServiceImpl` 提交时读取真实 FileDO 校验源文件和图纸 PDF。
- 补 `DccControlledFileUploadServiceImplTest` 与 `DccControlledFileWorkflowServiceImplTest`。

### D1-R01-FE

- `submitter.ts` 增加可编辑源文件白名单校验。
- `upload/index.vue` 更新 `accept` 和提示。
- 扩展 `dcc-screenshot-t2-frontend.test.mjs`。

### D1-R02-BE

- 清理 admin/system 侧 VO 的旧 `4-16` 密码长度文案和上限。
- 新增 `AdminPasswordPolicyVoValidationTest`。
- 保持 `AdminUserPasswordPolicy`、`AdminUserServiceImpl`、`AdminAuthServiceImpl` 行为不变。

### D1-R02-FE

- 新增前端共享密码策略工具。
- 更新注册、找回密码、个人改密、用户创建、用户重置密码入口。
- 更新 `zh-CN.ts` 对应文案。
- 新增 `system-password-policy-frontend.test.mjs`。

### D1-R01-R02-E2E

- 扩展 DCC 上传真实路径 E2E。
- 增加账号新密码入口真实路径 E2E。
- 过期密码场景只使用测试租户数据。

## 依赖

- 测试租户必须已有 DCC 上传、分类、目录、审批路线、菜单权限。
- 本地或测试环境必须能访问前端 `http://localhost:8081` 和后端 `/admin-api`。
- DCC 上传预览依赖现有 infra file service 可写。
- R02 过期密码 E2E 需要可控测试用户，并能安全设置测试租户 `password_update_time` 为超过 90 天。

缺少以上前置时必须 fail fast，记录缺失项和影响，不得 mock 成功。

## 验收标准

- R01：
  - 前端源文件选择只接受白名单扩展名。
  - 后端上传预览和提交接口都能拒绝非白名单源文件。
  - 图纸源文件仍必须同步上传真实 PDF。
  - 现有 DCC 提交字段和流程不变。
- R02：
  - 后端服务层继续以 `AdminUserPasswordPolicy` 为唯一强度与过期策略来源。
  - admin/system 侧旧 `4-16`、`5-20`、`6-20` 密码提示被移除或替换。
  - 新密码入口统一提示并校验“至少 8 位且必须包含英文和数字”。
  - 登录页不因为前端强度规则阻挡旧账号进入后端过期判断。
- 验证：
  - RED/GREEN/REGRESSION 命令均记录在主任务 `execution-log.md`。
  - Playwright 真实路径覆盖上传白名单、图纸 PDF、密码设置入口、过期登录。
  - 无无关生产代码改动，无独立新模块，无 fallback。
