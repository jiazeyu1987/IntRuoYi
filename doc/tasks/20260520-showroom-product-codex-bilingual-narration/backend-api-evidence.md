# Scope

- `yudao-module-showroom/src/main/java/cn/iocoder/yudao/module/showroom/narration/ShowroomProductNarrationCodexService.java`
- `yudao-module-showroom/src/main/java/cn/iocoder/yudao/module/showroom/controller/ShowroomApiRuntime.java`
- `yudao-module-showroom/src/main/java/cn/iocoder/yudao/module/showroom/controller/admin/ShowroomAdminController.java`
- `yudao-module-showroom/src/test/java/cn/iocoder/yudao/module/showroom/integration/ShowroomHttpApiIntegrationTest.java`

# Contract

- `POST /showroom/product/generate-narration-script` must use the configured Codex CLI to generate a Chinese product narration draft from the current product base data.
- `POST /showroom/product/generate-narration-audio` must translate the latest Chinese narration to English through the configured Codex CLI, then generate both Chinese and English audio.
- Missing Chinese narration must fail fast.

# Validation

- PASS: `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- PASS: `node --test scripts/showroom-admin-product-narration-editor.test.mjs scripts/showroom-admin-product-detail-entry.test.mjs scripts/showroom-admin-product-company-field-layout.test.mjs scripts/showroom-admin-product-list.test.mjs scripts/showroom-admin-frontend.test.mjs`

# BDD:

- BDD: 产品详情一键生成中文讲解稿 -> Given 产品基础资料可读，When 点击 `生成讲解稿`，Then 后端必须用当前配置的 Codex CLI 生成并保存中文讲解稿草稿。
- BDD: 生成语音时自动翻译英文稿 -> Given 当前存在中文讲解稿，When 点击 `生成语音`，Then 后端必须先用 Codex CLI 翻译英文稿，再生成中英文语音。
- BDD: 缺少中文讲解稿时显式失败 -> Given 当前没有中文讲解稿，When 点击 `生成语音`，Then 后端必须直接失败并指出缺少中文讲解稿。

# RED:

- RED: `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, `ShowroomProductNarrationCodexService` 与产品级脚本生成接口尚未实现。

# GREEN:

- GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS.

# Verification

- Backend integration tests pass on the updated product narration contract.
- Real browser verification later confirmed the backend endpoint responds with generated narration versions after the jar was rebuilt and restarted.

# Blockers

- 无后端 blocker。
