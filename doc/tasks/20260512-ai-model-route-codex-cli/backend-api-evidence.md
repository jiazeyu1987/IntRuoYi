# Backend API Evidence

## Scope

- Enable `yudao-module-ai` in the reactor and in `yudao-server`.
- Route LLM-backed chat/write/mind-map behavior through the local Codex CLI.
- Preserve existing AI controller routes and frontend contracts.

## API and data contract
## Contract

- AI routes served from `/admin-api/ai/**`
- Verified user path: `/admin-api/ai/write/generate-stream`
- Persistence prerequisites: `ai_*` MySQL tables plus minimal `CodexCli` seed rows in `ai_api_key` and `ai_model`

## Auth, validation, failure behavior

- Existing token auth is preserved.
- Missing default model remains fail-fast and visible.
- Local Codex CLI execution fails fast on process start failure, non-zero exit, timeout, or blank output.

## Required config and services

- Backend jar rebuilt with `yudao-module-ai` enabled.
- Local executable present on PATH: `codex.cmd`
- MySQL database `ruoyi-vue-pro`

## BDD

- BDD: LLM-backed AI behavior uses local Codex CLI -> Given an authenticated admin triggers an AI model feature that needs text generation, When the backend executes the LLM request, Then the request is executed by the local Codex CLI and no external provider fallback is used.
- BDD: Codex CLI failures fail fast -> Given the local Codex CLI command is unavailable, exits non-zero, times out, or returns blank output, When the backend executes the LLM request, Then the API reports the exact failure and does not return mock or default-success content.
- BDD: AI backend routes are enabled -> Given AI big-model menus are visible in the frontend, When the frontend calls `/admin-api/ai/**`, Then the request reaches the AI module controller instead of the default disabled-module handler.

## RED

- RED:
- Command: `mvn -pl yudao-server -am -Dtest=AiModuleEnablementTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: FAIL before the fix
- Expected reason: root pom missing `yudao-module-ai`, server pom missing the AI dependency, and `AiChatMessageController` absent from the server classpath.

## GREEN

- GREEN:
- Command: `mvn -pl yudao-server -am -DskipTests package`
- Result: PASS after enabling `yudao-module-ai`
- Command: `mvn -pl yudao-server -am -Dtest=AiModuleEnablementTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: PASS

## Validation

- Frontend AI write user path returned HTTP 200 on `/admin-api/ai/write/generate-stream`.
- Generated content was persisted to `ai_write` with `tenant_id = 1`.

## Verification

- Route sweep passed across all 16 visible AI routes after enabling the backend module.
- The AI write page returned generated content in the preview textarea through the real frontend path.

## Observability touchpoints

- Verified through `output/runtime/backend-20260512-232119.out.log`
- Verified through Playwright network capture in the frontend session

## Blockers

- None remaining for the enabled AI backend path.
