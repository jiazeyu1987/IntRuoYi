# Database Schema Evidence

## Data

- Goal: make the enabled AI module runnable in the local MySQL database without hidden fallback.
- Affected entities: `ai_api_key`, `ai_model`, `ai_chat_conversation`, `ai_chat_message`, `ai_chat_role`, `ai_tool`, `ai_image`, `ai_music`, `ai_write`, `ai_mind_map`, `ai_workflow`, `ai_knowledge`, `ai_knowledge_document`, `ai_knowledge_segment`

## Migration

- Engine: MySQL
- Delivery form: generated repeatable schema script plus repeatable seed script
- Files:
  - `sql/mysql/20260512_ai_base_schema.sql`
  - `sql/mysql/20260512_ai_codex_seed.sql`
  - `doc/tasks/20260512-ai-model-route-codex-cli/scripts/generate-ai-base-schema.cjs`

## Safety

- Only `CREATE TABLE IF NOT EXISTS`, `INSERT ... WHERE NOT EXISTS`, and targeted `UPDATE` for the seeded `CodexCli` rows were used.
- No table drops, destructive alters, or silent backfills were introduced.

## Rollback

- To remove the local AI seed only: delete the `CodexCli` rows from `ai_model`, `ai_api_key`, and the matching `system_dict_data` entry.
- Table rollback was not executed automatically because dropping tables is destructive and outside the approved scope.

## BDD

- BDD: AI backend routes are enabled -> Given AI big-model menus are visible in the frontend, When the frontend calls `/admin-api/ai/**`, Then the request reaches the AI module controller instead of the default disabled-module handler.
- BDD: Local Codex CLI seed exists -> Given the AI module needs a default chat model, When AI write or chat resolves the default model, Then a tenant-visible `CodexCli` model and API key exist without manual fallback.

## RED

- RED:
- Command: `docker exec int-ruoyi-mysql mysql -uroot -p123456 ruoyi-vue-pro -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='ruoyi-vue-pro' AND table_name LIKE 'ai_%';"`
- Result: FAIL
- Expected reason: returned `0`, so the enabled AI pages had no persistence schema.

## GREEN

- GREEN:
- Command: `node doc\tasks\20260512-ai-model-route-codex-cli\scripts\generate-ai-base-schema.cjs`
- Result: PASS, generated `sql/mysql/20260512_ai_base_schema.sql` with 14 tables
- Command: import `sql/mysql/20260512_ai_base_schema.sql` and `sql/mysql/20260512_ai_codex_seed.sql` into `ruoyi-vue-pro`
- Result: PASS
- Verification:
  - `14` AI tables present
  - `1` `CodexCli` row in `ai_api_key`
  - `1` default chat row in `ai_model`

## Verification

- Verified by local MySQL queries after import.
- Verified indirectly by Playwright route sweep and AI write generation succeeding against the real backend.

## Blockers

- None remaining for the local MySQL AI schema baseline.
